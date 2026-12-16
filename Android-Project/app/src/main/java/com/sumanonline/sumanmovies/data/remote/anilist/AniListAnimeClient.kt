package com.sumanonline.sumanmovies.data.remote.anilist

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AnimeHomeBundle(
    val latestReleased: List<MediaItem> = emptyList(),
    val top10Trending: List<MediaItem> = emptyList(),
    val hallOfFame: List<MediaItem> = emptyList(),
    val actionPulse: List<MediaItem> = emptyList(),
    val fantasyRealm: List<MediaItem> = emptyList(),
    val pureRomance: List<MediaItem> = emptyList(),
    val darkThrills: List<MediaItem> = emptyList(),
    val comedyZone: List<MediaItem> = emptyList(),
    val actionMovies: List<MediaItem> = emptyList(),
    val fantasyMovies: List<MediaItem> = emptyList(),
    val studioPosters: Map<String, List<String>> = emptyMap(),
    val seasonPosters: Map<String, List<String>> = emptyMap()
)

class AniListAnimeClient {

    private val endpoint = "https://graphql.anilist.co"
    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedBundle: AnimeHomeBundle? = null
    @Volatile
    private var cachedBundleAt: Long = 0L
    private val bundleTtlMs = 15L * 60L * 1000L

    suspend fun fetchAnimeHomeBundle(): AnimeHomeBundle = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = cachedBundle
        if (existing != null && (now - cachedBundleAt) < bundleTtlMs && existing.top10Trending.isNotEmpty()) {
            return@withContext existing
        }

        val query = """
            query {
              releasing: Page(page: 1, perPage: 25) {
                airingSchedules(notYetAired: false, sort: TIME_DESC) {
                  episode
                  media {
                    id isAdult type status format seasonYear averageScore
                    title { english romaji }
                    coverImage { extraLarge large }
                    bannerImage
                    genres
                    description(asHtml: false)
                  }
                }
              }
              trending: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], sort: [TRENDING_DESC, POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              hallOfFame: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], sort: [SCORE_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              actionPulse: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], genre_in: ["Action"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              fantasyRealm: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], genre_in: ["Fantasy"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              pureRomance: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], genre_in: ["Romance"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              darkThrills: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], genre_in: ["Mystery", "Psychological", "Thriller"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              comedyZone: Page(page: 1, perPage: 12) {
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], genre_in: ["Comedy"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              actionMovies: Page(page: 1, perPage: 10) {
                media(type: ANIME, isAdult: false, format: MOVIE, status: FINISHED, genre_in: ["Action"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              fantasyMovies: Page(page: 1, perPage: 10) {
                media(type: ANIME, isAdult: false, format: MOVIE, status: FINISHED, genre_in: ["Fantasy"], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
              mappa: Studio(id: 569) {
                media(isMain: true, sort: POPULARITY_DESC, perPage: 5) {
                  nodes { isAdult coverImage { large } }
                }
              }
              ufotable: Studio(id: 43) {
                media(isMain: true, sort: POPULARITY_DESC, perPage: 5) {
                  nodes { isAdult coverImage { large } }
                }
              }
              kyoto: Studio(id: 2) {
                media(isMain: true, sort: POPULARITY_DESC, perPage: 5) {
                  nodes { isAdult coverImage { large } }
                }
              }
              madhouse: Studio(id: 11) {
                media(isMain: true, sort: POPULARITY_DESC, perPage: 5) {
                  nodes { isAdult coverImage { large } }
                }
              }
              winter2025: Page(page: 1, perPage: 4) {
                media(type: ANIME, isAdult: false, season: WINTER, seasonYear: 2025, sort: POPULARITY_DESC) {
                  coverImage { large }
                }
              }
              fall2024: Page(page: 1, perPage: 4) {
                media(type: ANIME, isAdult: false, season: FALL, seasonYear: 2024, sort: POPULARITY_DESC) {
                  coverImage { large }
                }
              }
              summer2024: Page(page: 1, perPage: 4) {
                media(type: ANIME, isAdult: false, season: SUMMER, seasonYear: 2024, sort: POPULARITY_DESC) {
                  coverImage { large }
                }
              }
              spring2024: Page(page: 1, perPage: 4) {
                media(type: ANIME, isAdult: false, season: SPRING, seasonYear: 2024, sort: POPULARITY_DESC) {
                  coverImage { large }
                }
              }
            }
        """.trimIndent()

        val data = executeGraphQl(query) ?: return@withContext existing ?: AnimeHomeBundle()

        val latestList = mutableListOf<MediaItem>()
        val seenLatest = mutableSetOf<Int>()
        val schedules = data.getAsJsonObject("releasing")?.getAsJsonArray("airingSchedules")
        if (schedules != null) {
            for (el in schedules) {
                val obj = el.asJsonObject
                val media = obj.getAsJsonObject("media") ?: continue
                val isAdult = media.get("isAdult")?.takeIf { !it.isJsonNull }?.asBoolean == true
                val status = media.get("status")?.takeIf { !it.isJsonNull }?.asString ?: ""
                val id = media.get("id")?.takeIf { !it.isJsonNull }?.asInt ?: 0
                if (isAdult || status != "RELEASING" || id <= 0 || !seenLatest.add(id)) continue
                val ep = obj.get("episode")?.takeIf { !it.isJsonNull }?.asInt
                parseMediaObject(media, episodeTag = ep)?.let { latestList.add(it) }
            }
        }

        val studioPosters = mapOf(
            "MAPPA" to extractStudioPosters(data.getAsJsonObject("mappa")),
            "Ufotable" to extractStudioPosters(data.getAsJsonObject("ufotable")),
            "Kyoto Animation" to extractStudioPosters(data.getAsJsonObject("kyoto")),
            "Madhouse" to extractStudioPosters(data.getAsJsonObject("madhouse"))
        )

        val seasonPosters = mapOf(
            "Winter 2025" to extractPagePosters(data.getAsJsonObject("winter2025")),
            "Fall 2024" to extractPagePosters(data.getAsJsonObject("fall2024")),
            "Summer 2024" to extractPagePosters(data.getAsJsonObject("summer2024")),
            "Spring 2024" to extractPagePosters(data.getAsJsonObject("spring2024"))
        )

        val bundle = AnimeHomeBundle(
            latestReleased = latestList.take(15),
            top10Trending = parsePageMedia(data.getAsJsonObject("trending")),
            hallOfFame = parsePageMedia(data.getAsJsonObject("hallOfFame")),
            actionPulse = parsePageMedia(data.getAsJsonObject("actionPulse")),
            fantasyRealm = parsePageMedia(data.getAsJsonObject("fantasyRealm")),
            pureRomance = parsePageMedia(data.getAsJsonObject("pureRomance")),
            darkThrills = parsePageMedia(data.getAsJsonObject("darkThrills")),
            comedyZone = parsePageMedia(data.getAsJsonObject("comedyZone")),
            actionMovies = parsePageMedia(data.getAsJsonObject("actionMovies")),
            fantasyMovies = parsePageMedia(data.getAsJsonObject("fantasyMovies")),
            studioPosters = studioPosters,
            seasonPosters = seasonPosters
        )

        if (bundle.top10Trending.isNotEmpty()) {
            cachedBundle = bundle
            cachedBundleAt = System.currentTimeMillis()
        }
        bundle
    }

    suspend fun fetchCategoryPage(categoryKey: String, page: Int = 1): List<MediaItem> = withContext(Dispatchers.IO) {
        val key = categoryKey.lowercase().trim()
        val studioId = when (key) {
            "studio_mappa" -> 569
            "studio_ufotable" -> 43
            "studio_kyoto" -> 2
            "studio_madhouse" -> 11
            else -> null
        }

        if (studioId != null) {
            val query = """
                query {
                  Studio(id: $studioId) {
                    media(isMain: true, sort: POPULARITY_DESC, page: $page, perPage: 24) {
                      nodes {
                        id isAdult format seasonYear averageScore
                        title { english romaji }
                        coverImage { extraLarge large }
                        bannerImage genres description(asHtml: false)
                      }
                    }
                  }
                }
            """.trimIndent()
            val data = executeGraphQl(query) ?: return@withContext emptyList()
            val nodes = data.getAsJsonObject("Studio")?.getAsJsonObject("media")?.getAsJsonArray("nodes")
                ?: return@withContext emptyList()
            return@withContext parseMediaArray(nodes)
        }

        val seasonSpec = when (key) {
            "season_winter_2025" -> "WINTER" to 2025
            "season_fall_2024" -> "FALL" to 2024
            "season_summer_2024" -> "SUMMER" to 2024
            "season_spring_2024" -> "SPRING" to 2024
            else -> null
        }

        if (seasonSpec != null) {
            val query = """
                query {
                  Page(page: $page, perPage: 24) {
                    media(type: ANIME, isAdult: false, season: ${seasonSpec.first}, seasonYear: ${seasonSpec.second}, sort: POPULARITY_DESC) {
                      id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                    }
                  }
                }
            """.trimIndent()
            val data = executeGraphQl(query) ?: return@withContext emptyList()
            return@withContext parsePageMedia(data.getAsJsonObject("Page"))
        }

        val args = when (key) {
            "latest_released_anime", "new_season_anime", "new season anime" ->
                "status: RELEASING, sort: [TRENDING_DESC, UPDATED_AT_DESC]"
            "trending_anime", "trending anime" ->
                "status_in: [RELEASING, FINISHED], sort: [TRENDING_DESC, POPULARITY_DESC]"
            "hall_of_fame_anime", "top_rated_anime" ->
                "status_in: [RELEASING, FINISHED], sort: [SCORE_DESC]"
            "action_anime", "shonen_anime" ->
                "status_in: [RELEASING, FINISHED], genre_in: [\"Action\"], sort: [POPULARITY_DESC]"
            "fantasy_anime", "isekai_anime" ->
                "status_in: [RELEASING, FINISHED], genre_in: [\"Fantasy\"], sort: [POPULARITY_DESC]"
            "romance_anime", "harem_anime" ->
                "status_in: [RELEASING, FINISHED], genre_in: [\"Romance\"], sort: [POPULARITY_DESC]"
            "dark_thrills_anime", "mystery_anime" ->
                "status_in: [RELEASING, FINISHED], genre_in: [\"Mystery\", \"Psychological\", \"Thriller\"], sort: [POPULARITY_DESC]"
            "comedy_anime" ->
                "status_in: [RELEASING, FINISHED], genre_in: [\"Comedy\"], sort: [POPULARITY_DESC]"
            "action_anime_movies" ->
                "format: MOVIE, status: FINISHED, genre_in: [\"Action\"], sort: [POPULARITY_DESC]"
            "fantasy_anime_movies" ->
                "format: MOVIE, status: FINISHED, genre_in: [\"Fantasy\"], sort: [POPULARITY_DESC]"
            else ->
                "status_in: [RELEASING, FINISHED], sort: [POPULARITY_DESC]"
        }

        val query = """
            query {
              Page(page: $page, perPage: 24) {
                media(type: ANIME, isAdult: false, $args) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
            }
        """.trimIndent()
        val data = executeGraphQl(query) ?: return@withContext emptyList()
        parsePageMedia(data.getAsJsonObject("Page"))
    }

    suspend fun fetchExploreAnimePage(page: Int, perPage: Int = 24): Triple<List<MediaItem>, Boolean, Int> = withContext(Dispatchers.IO) {
        val query = """
            query {
              Page(page: $page, perPage: $perPage) {
                pageInfo { hasNextPage total }
                media(type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED], sort: [POPULARITY_DESC]) {
                  id format seasonYear averageScore title { english romaji } coverImage { extraLarge large } bannerImage genres description(asHtml: false)
                }
              }
            }
        """.trimIndent()
        val data = executeGraphQl(query) ?: return@withContext Triple(emptyList(), false, 0)
        val pageObj = data.getAsJsonObject("Page") ?: return@withContext Triple(emptyList(), false, 0)
        val pageInfo = pageObj.getAsJsonObject("pageInfo")
        val hasNext = pageInfo?.get("hasNextPage")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
        val total = pageInfo?.get("total")?.takeIf { !it.isJsonNull }?.asInt ?: 0
        val items = parsePageMedia(pageObj)
        Triple(items, hasNext && items.isNotEmpty(), total)
    }

    private fun executeGraphQl(query: String): JsonObject? {
        return try {
            val payload = gson.toJson(mapOf("query" to query))
            val req = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("User-Agent", "SumanMovies/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val root = gson.fromJson(body, JsonObject::class.java)
                root.getAsJsonObject("data")
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractStudioPosters(studioObj: JsonObject?): List<String> {
        val nodes = studioObj?.getAsJsonObject("media")?.getAsJsonArray("nodes") ?: return emptyList()
        return nodes.mapNotNull { el ->
            val obj = el.asJsonObject
            if (obj.get("isAdult")?.takeIf { !it.isJsonNull }?.asBoolean == true) return@mapNotNull null
            obj.getAsJsonObject("coverImage")?.get("large")?.takeIf { !it.isJsonNull }?.asString
        }.take(3)
    }

    private fun extractPagePosters(pageObj: JsonObject?): List<String> {
        val media = pageObj?.getAsJsonArray("media") ?: return emptyList()
        return media.mapNotNull { el ->
            el.asJsonObject.getAsJsonObject("coverImage")?.get("large")?.takeIf { !it.isJsonNull }?.asString
        }.take(3)
    }

    private fun parsePageMedia(pageObj: JsonObject?): List<MediaItem> {
        val arr = pageObj?.getAsJsonArray("media") ?: return emptyList()
        return parseMediaArray(arr)
    }

    private fun parseMediaArray(arr: JsonArray): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        for (el in arr) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            if (obj.get("isAdult")?.takeIf { !it.isJsonNull }?.asBoolean == true) continue
            parseMediaObject(obj)?.let { items.add(it) }
        }
        return items
    }

    private fun parseMediaObject(obj: JsonObject, episodeTag: Int? = null): MediaItem? {
        val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asInt ?: return null
        val titleObj = obj.getAsJsonObject("title")
        val english = titleObj?.get("english")?.takeIf { !it.isJsonNull }?.asString?.trim()
        val romaji = titleObj?.get("romaji")?.takeIf { !it.isJsonNull }?.asString?.trim()
        val title = english?.takeIf { it.isNotBlank() } ?: romaji?.takeIf { it.isNotBlank() } ?: return null

        val coverObj = obj.getAsJsonObject("coverImage")
        val poster = coverObj?.get("extraLarge")?.takeIf { !it.isJsonNull }?.asString
            ?: coverObj?.get("large")?.takeIf { !it.isJsonNull }?.asString
        val banner = obj.get("bannerImage")?.takeIf { !it.isJsonNull }?.asString ?: poster
        val year = obj.get("seasonYear")?.takeIf { !it.isJsonNull }?.asInt?.toString()
        val avgScore = obj.get("averageScore")?.takeIf { !it.isJsonNull }?.asInt
        val rating = if (avgScore != null && avgScore > 0) avgScore / 10f else null
        val format = obj.get("format")?.takeIf { !it.isJsonNull }?.asString ?: "TV"
        val genres = obj.getAsJsonArray("genres")?.mapNotNull {
            it.takeIf { g -> !g.isJsonNull }?.asString
        }.orEmpty()
        val overview = obj.get("description")?.takeIf { !it.isJsonNull }?.asString
            ?.replace(Regex("<[^>]+>"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?: ""

        return MediaItem(
            id = "anilist:$id",
            title = title,
            overview = overview,
            posterUrl = poster,
            backdropUrl = banner,
            year = year,
            rating = rating,
            genres = genres,
            mediaType = if (format.equals("MOVIE", ignoreCase = true)) MediaType.MOVIE else MediaType.ANIME,
            provider = if (episodeTag != null && episodeTag > 0) "EP $episodeTag" else "anilist"
        )
    }
}
