package com.sumanonline.sumanmovies.data.remote.play4u

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class Play4UPlatform(
    val key: String,
    val name: String,
    val logoUrl: String? = null,
    val badgeText: String? = null,
    val bgHex: Long = 0xFF1F2937,
    val fgHex: Long = 0xFFFFFFFF
)

class Play4UMobileClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val gson = Gson()
    private val mobileUserAgent = "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    private val primaryBaseUrl: String
        get() = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("Play4U")
    private val searchApiBase: String
        get() = "$primaryBaseUrl/api/search.php"
    private val defaultSealKey = "pa4u-stream-seal-v1"
    private val sealV2Secret = "f7329be5140bfa12d1865b74cb5b39a310bf83344e86a977dce89065d549f926"

    suspend fun search(
        query: String,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        val apiItems = searchViaApi(trimmed, page, probeTracker)
        if (apiItems.isNotEmpty()) {
            return@withContext apiItems
        }

        searchViaWebScrape(trimmed, probeTracker)
    }

    private fun parseMediaItemFromJson(obj: JsonObject): MediaItem? {
        val title = obj.get("title")?.takeIf { !it.isJsonNull }?.asString ?: return null
        val imdbId = obj.get("imdb_id")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("imdb")?.takeIf { !it.isJsonNull }?.asString
        val tmdbId = obj.get("tmdb_id")?.takeIf { !it.isJsonNull }?.asInt
        val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asString
        val yearRegex = Regex("""\b(19\d{2}|20\d{2})\b""")
        val year = obj.get("year")?.takeIf { !it.isJsonNull }?.asString ?: yearRegex.find(title)?.value
        val posterUrl = obj.get("poster")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("poster_url")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("poster_sm")?.takeIf { !it.isJsonNull }?.asString
        val backdropUrl = obj.get("backdrop")?.takeIf { !it.isJsonNull }?.asString
        val overview = obj.get("overview")?.takeIf { !it.isJsonNull }?.asString

        val mediaTypeStr = obj.get("media_type")?.takeIf { !it.isJsonNull }?.asString?.lowercase()
            ?: obj.get("type")?.takeIf { !it.isJsonNull }?.asString?.lowercase() ?: ""
        val isSeries = mediaTypeStr.contains("series") || mediaTypeStr.contains("tv") ||
            title.contains("Season", ignoreCase = true) || title.contains("S0", ignoreCase = true)
        val mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE

        val genresList = mutableListOf<String>()
        obj.getAsJsonArray("genre_names")?.forEach { g ->
            if (!g.isJsonNull && g.isJsonPrimitive) genresList.add(g.asString)
        }

        val effectiveId = if (!imdbId.isNullOrBlank()) {
            "play4u:$imdbId"
        } else if (!id.isNullOrBlank()) {
            "play4u:$id"
        } else if (tmdbId != null && tmdbId > 0) {
            "play4u:$tmdbId"
        } else {
            "play4u:"
        }

        return MediaItem(
            id = effectiveId,
            tmdbId = tmdbId,
            title = title,
            mediaType = mediaType,
            year = year,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            overview = overview,
            genres = genresList,
            provider = "play4u"
        )
    }

    private fun searchViaApi(
        query: String,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> {
        return try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val targetUrl = "$searchApiBase?q=$encodedQuery&per_page=24&page=$page"

            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "application/json")
                .header("Referer", "$primaryBaseUrl/")
                .build()

            client.newCall(request).execute().use { response ->
                val text = response.body?.string()
                probeTracker?.recordSearchResponse(response.code, text, "play4u.org")
                if (!response.isSuccessful || text == null) return emptyList()

                val json = gson.fromJson(text, JsonObject::class.java)
                val itemsArr = json.getAsJsonArray("items") ?: return emptyList()

                val items = mutableListOf<MediaItem>()
                for (element in itemsArr) {
                    if (element.isJsonObject) {
                        parseMediaItemFromJson(element.asJsonObject)?.let { items.add(it) }
                    }
                }
                items
            }
        } catch (e: Exception) {
            probeTracker?.recordSearchException(e)
            emptyList()
        }
    }

    fun getPlatforms(): List<Play4UPlatform> {
        val hiStreamBase = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("HiStream")
        return listOf(
            Play4UPlatform("netflix", "Netflix", "$hiStreamBase/providers/netflix.jpeg"),
            Play4UPlatform("prime-video", "Prime Video", "$hiStreamBase/providers/prime.jpeg"),
            Play4UPlatform("jiohotstar", "JioHotstar", "$hiStreamBase/providers/hotstar.jpeg"),
            Play4UPlatform("apple-tv", "Apple TV+", "$hiStreamBase/providers/appletv.jpeg"),
            Play4UPlatform("zee5", "ZEE5", "$hiStreamBase/providers/zee5.jpeg"),
            Play4UPlatform("sonyliv", "SonyLIV", "$hiStreamBase/providers/sonyliv.jpeg"),
            Play4UPlatform("aha", "Aha", null, badgeText = "aha", bgHex = 0xFFFF6D00, fgHex = 0xFFFFFFFF),
            Play4UPlatform("sun-nxt", "Sun NXT", null, badgeText = "SUN", bgHex = 0xFF1D4ED8, fgHex = 0xFFFFFFFF),
            Play4UPlatform("south", "South Indian", null, badgeText = "SOUTH", bgHex = 0xFF0F766E, fgHex = 0xFFFFFFFF)
        )
    }

    fun getLanguages(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("Hindi", "hi"),
        ProviderCatalogGenre("English", "en"),
        ProviderCatalogGenre("Tamil", "ta"),
        ProviderCatalogGenre("Telugu", "te"),
        ProviderCatalogGenre("Malayalam", "ml"),
        ProviderCatalogGenre("Kannada", "kn"),
        ProviderCatalogGenre("Korean", "ko"),
        ProviderCatalogGenre("Japanese", "ja"),
        ProviderCatalogGenre("Bengali", "bn"),
        ProviderCatalogGenre("Marathi", "mr"),
        ProviderCatalogGenre("Punjabi", "pa"),
        ProviderCatalogGenre("Gujarati", "gu"),
        ProviderCatalogGenre("Spanish", "es"),
        ProviderCatalogGenre("French", "fr"),
        ProviderCatalogGenre("German", "de"),
        ProviderCatalogGenre("Chinese", "zh"),
        ProviderCatalogGenre("Thai", "th"),
        ProviderCatalogGenre("Turkish", "tr"),
        ProviderCatalogGenre("Indonesian", "id")
    )

    fun getGenres(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("Action", "action"),
        ProviderCatalogGenre("Adventure", "adventure"),
        ProviderCatalogGenre("Action & Adventure", "action-adventure"),
        ProviderCatalogGenre("Animation", "animation"),
        ProviderCatalogGenre("Comedy", "comedy"),
        ProviderCatalogGenre("Crime", "crime"),
        ProviderCatalogGenre("Drama", "drama"),
        ProviderCatalogGenre("Family", "family"),
        ProviderCatalogGenre("Fantasy", "fantasy"),
        ProviderCatalogGenre("History", "history"),
        ProviderCatalogGenre("Horror", "horror"),
        ProviderCatalogGenre("Kids", "kids"),
        ProviderCatalogGenre("Music", "music"),
        ProviderCatalogGenre("Mystery", "mystery"),
        ProviderCatalogGenre("Reality", "reality"),
        ProviderCatalogGenre("Romance", "romance"),
        ProviderCatalogGenre("Sci-Fi", "science-fiction"),
        ProviderCatalogGenre("Sci-Fi & Fantasy", "sci-fi-fantasy"),
        ProviderCatalogGenre("Thriller", "thriller"),
        ProviderCatalogGenre("War", "war"),
        ProviderCatalogGenre("War & Politics", "war-politics"),
        ProviderCatalogGenre("Western", "western")
    )

    suspend fun getCatalog(
        type: String? = null,
        industry: String? = null,
        lang: String? = null,
        genre: String? = null,
        tag: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> = withContext(Dispatchers.IO) {
        val apiResult = getCatalogViaApi(type, industry, lang, genre, tag, page)
        if (apiResult.first.isNotEmpty()) {
            return@withContext apiResult
        }
        getCatalogViaWebScrape(type, industry, lang, genre, tag, page)
    }

    private fun getCatalogViaApi(
        type: String? = null,
        industry: String? = null,
        lang: String? = null,
        genre: String? = null,
        tag: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> {
        return try {
            val urlBuilder = StringBuilder("$searchApiBase?q=*&per_page=24&page=$page")
            if (!type.isNullOrBlank()) {
                urlBuilder.append("&type=").append(URLEncoder.encode(type, "UTF-8"))
            }
            if (!industry.isNullOrBlank()) {
                urlBuilder.append("&industry=").append(URLEncoder.encode(industry, "UTF-8"))
            }
            if (!lang.isNullOrBlank()) {
                urlBuilder.append("&lang=").append(URLEncoder.encode(lang, "UTF-8"))
            }
            if (!genre.isNullOrBlank()) {
                urlBuilder.append("&genre=").append(URLEncoder.encode(genre, "UTF-8"))
            }
            if (!tag.isNullOrBlank()) {
                urlBuilder.append("&tag=").append(URLEncoder.encode(tag, "UTF-8"))
            }

            val request = Request.Builder()
                .url(urlBuilder.toString())
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "application/json")
                .header("Referer", "$primaryBaseUrl/")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return Pair(emptyList(), 0)

            val text = response.body?.string() ?: return Pair(emptyList(), 0)
            val json = gson.fromJson(text, JsonObject::class.java)
            val itemsArr = json.getAsJsonArray("items") ?: return Pair(emptyList(), 0)
            val foundCount = json.get("found")?.takeIf { !it.isJsonNull }?.asInt ?: itemsArr.size()

            val items = mutableListOf<MediaItem>()
            for (element in itemsArr) {
                if (element.isJsonObject) {
                    parseMediaItemFromJson(element.asJsonObject)?.let { items.add(it) }
                }
            }
            Pair(items, foundCount)
        } catch (_: Exception) {
            Pair(emptyList(), 0)
        }
    }

    private fun getCatalogViaWebScrape(
        type: String? = null,
        industry: String? = null,
        lang: String? = null,
        genre: String? = null,
        tag: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> {
        return try {
            val urlBuilder = StringBuilder("$primaryBaseUrl/?page=$page")
            if (!type.isNullOrBlank()) {
                urlBuilder.append("&type=").append(URLEncoder.encode(type, "UTF-8"))
            }
            if (!industry.isNullOrBlank()) {
                urlBuilder.append("&industry=").append(URLEncoder.encode(industry, "UTF-8"))
            }
            if (!lang.isNullOrBlank()) {
                urlBuilder.append("&lang=").append(URLEncoder.encode(lang, "UTF-8"))
            }
            if (!genre.isNullOrBlank()) {
                urlBuilder.append("&genre=").append(URLEncoder.encode(genre, "UTF-8"))
            }
            if (!tag.isNullOrBlank()) {
                urlBuilder.append("&tag=").append(URLEncoder.encode(tag, "UTF-8"))
            }

            val request = Request.Builder()
                .url(urlBuilder.toString())
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$primaryBaseUrl/")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return Pair(emptyList(), 0)

            val html = response.body?.string() ?: return Pair(emptyList(), 0)
            val items = parseCatalogHtml(html)
            Pair(items, if (items.isNotEmpty()) 240 else 0)
        } catch (_: Exception) {
            Pair(emptyList(), 0)
        }
    }

    private fun searchViaWebScrape(
        query: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> {
        return try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val targetUrl = "$primaryBaseUrl/?s=$encodedQuery"

            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$primaryBaseUrl/")
                .build()

            client.newCall(request).execute().use { response ->
                val html = response.body?.string()
                probeTracker?.recordSearchResponse(response.code, html, "play4u.org")
                if (!response.isSuccessful || html == null) return emptyList()

                parseCatalogHtml(html)
            }
        } catch (e: Exception) {
            probeTracker?.recordSearchException(e)
            emptyList()
        }
    }

    private fun parseCatalogHtml(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val articlePattern = Pattern.compile(
            """<article[^>]*data-title="([^"]+)"[^>]*>.*?<a[^>]+href="([^"]+)"[^>]*>.*?<img\s+[^>]*src="([^"]+)"""",
            Pattern.DOTALL
        )
        val matcher = articlePattern.matcher(html)
        val yearRegex = Regex("""\b(19\d{2}|20\d{2})\b""")

        while (matcher.find()) {
            val title = matcher.group(1)?.trim() ?: continue
            val link = matcher.group(2)?.trim() ?: ""
            val poster = matcher.group(3)?.trim()

            val isSeries = link.contains("/series/") || title.contains("Season", ignoreCase = true)
            val mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE
            val year = yearRegex.find(title)?.value

            val cleanId = link.removePrefix("/watch/").removePrefix("/series/").trim('/')
            val effectiveId = if (cleanId.isNotBlank()) cleanId else link

            items.add(
                MediaItem(
                    id = "play4u:$effectiveId",
                    title = title,
                    mediaType = mediaType,
                    year = year,
                    posterUrl = poster,
                    provider = "play4u"
                )
            )
        }

        return items
    }

    fun extractSeriesId(raw: String): String {
        var s = raw.removePrefix("play4u:").trim()
        if (s.startsWith("http://") || s.startsWith("https://")) {
            s = s.substringAfter("://").substringAfter("/")
        }
        s = s.removePrefix("series/").removePrefix("watch/").trim('/')
        s = s.removePrefix("series-")
        s = s.replace(Regex("""/s-\d+/ep-\d+.*""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""/s\d+e\d+.*""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""-s\d+e\d+.*""", RegexOption.IGNORE_CASE), "")
        return s.trim('/')
    }

    suspend fun resolveStreams(
        identifier: String,
        season: Int = 0,
        episode: Int = 0,
        title: String? = null,
        year: String? = null,
        probeTracker: ProviderProbeTracker? = null,
        targetTmdbId: Int? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        val sPad = if (season > 0) String.format(java.util.Locale.US, "%02d", season) else "01"
        val ePad = if (episode > 0) String.format(java.util.Locale.US, "%02d", episode) else "01"

        val isSeries = if (season == 0 && episode == 0) {
            identifier.contains("/series/") || identifier.contains("series-")
        } else {
            identifier.contains("/series/") || identifier.contains("series-") || (season > 0 && episode > 0)
        }

        val targetUrlList = mutableListOf<String>()

        if (isSeries) {
            val seriesId = extractSeriesId(identifier)
            if (seriesId.isNotBlank()) {
                targetUrlList.add("$primaryBaseUrl/series/$seriesId/s-$sPad/ep-$ePad")
            }
        } else {
            val cleanId = identifier.removePrefix("play4u:").trim()
            if (cleanId.startsWith("http://") || cleanId.startsWith("https://")) {
                targetUrlList.add(cleanId)
            } else if (cleanId.startsWith("watch/")) {
                targetUrlList.add("$primaryBaseUrl/$cleanId")
            } else {
                targetUrlList.add("$primaryBaseUrl/watch/$cleanId")
                targetUrlList.add("$primaryBaseUrl/movie/$cleanId")
            }
        }

        for (targetUrl in targetUrlList) {
            val res = fetchAndParsePlayback(targetUrl, probeTracker)
            if (res.first.isNotEmpty()) {
                probeTracker?.recordRawStreamsFound(res.first.size)
                return@withContext res
            }
        }

        if (!title.isNullOrBlank()) {
            val queries = com.sumanonline.sumanmovies.util.MediaMatcher.buildSearchQueries(title)
            val searchResults = mutableListOf<MediaItem>()
            for (q in queries) {
                val results = search(q, probeTracker = probeTracker)
                if (results.isNotEmpty()) {
                    searchResults.addAll(results)
                    break
                }
            }

            val matched = com.sumanonline.sumanmovies.util.MediaMatcher.findBestMatch(
                searchResults,
                targetTitle = title,
                targetYear = year,
                season = season,
                isSeries = isSeries,
                targetTmdbId = targetTmdbId
            )

            if (matched != null) {
                probeTracker?.markContentMatched()
                if (isSeries) {
                    val matchedSeriesId = extractSeriesId(matched.id)
                    if (matchedSeriesId.isNotBlank()) {
                        val fallbackUrl = "$primaryBaseUrl/series/$matchedSeriesId/s-$sPad/ep-$ePad"
                        val res = fetchAndParsePlayback(fallbackUrl, probeTracker)
                        if (res.first.isNotEmpty()) {
                            probeTracker?.recordRawStreamsFound(res.first.size)
                            return@withContext res
                        }
                    }
                } else {
                    val matchedMovieId = matched.id.removePrefix("play4u:").trim()
                    if (matchedMovieId.isNotBlank()) {
                        val fallbackUrl = "$primaryBaseUrl/watch/$matchedMovieId"
                        val res = fetchAndParsePlayback(fallbackUrl, probeTracker)
                        if (res.first.isNotEmpty()) {
                            probeTracker?.recordRawStreamsFound(res.first.size)
                            return@withContext res
                        }
                    }
                }
            }
        }

        Pair(emptyList(), emptyList())
    }

    suspend fun getSeriesEpisodeLinks(seriesIdentifier: String): List<String> = withContext(Dispatchers.IO) {
        val seriesId = extractSeriesId(seriesIdentifier)
        if (seriesId.isBlank()) return@withContext emptyList()
        val url = "$primaryBaseUrl/series/$seriesId"
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", mobileUserAgent)
                .header("Referer", "$primaryBaseUrl/")
                .build()
            val res = client.newCall(req).execute()
            if (!res.isSuccessful) return@withContext emptyList()
            val html = res.body?.string() ?: return@withContext emptyList()
            val regex = Regex("""href=["'](/series/[^"']+/s-\d+/ep-\d+)["']""")
            regex.findAll(html).map { it.groupValues[1] }.distinct().toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchAndParsePlayback(
        targetUrl: String,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        return try {
            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$primaryBaseUrl/")
                .build()

            client.newCall(request).execute().use { response ->
                val html = response.body?.string()
                probeTracker?.recordStreamResponse(response.code, html, "play4u.org")
                if (!response.isSuccessful || html == null) return Pair(emptyList(), emptyList())

                parsePlaybackPayload(html, targetUrl)
            }
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            Pair(emptyList(), emptyList())
        }
    }

    private fun parsePlaybackPayload(html: String, pageUrl: String): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val playJsonMatch = Regex("""window\.__PA_PLAY__\s*=\s*(\{.+?\});\s*(?:window\.|</script>)""", RegexOption.DOT_MATCHES_ALL).find(html)
            ?: Regex("""window\.__PA_PLAY__\s*=\s*(\{.+?\});""", RegexOption.DOT_MATCHES_ALL).find(html)
        val sealKeyMatch = Regex("""window\.__PA_SEAL_KEY__\s*=\s*["']([^"']+)["']""").find(html)
        val sealKey = sealKeyMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: defaultSealKey

        val streams = mutableListOf<StreamSource>()
        val subtitles = mutableListOf<SubtitleTrack>()

        val headers = mapOf(
            "User-Agent" to mobileUserAgent,
            "Referer" to "$primaryBaseUrl/",
            "Origin" to primaryBaseUrl
        )

        if (playJsonMatch != null) {
            try {
                val jsonStr = playJsonMatch.groupValues[1]
                val root = gson.fromJson(jsonStr, JsonObject::class.java)
                val kObj = root.get("k")?.takeIf { it.isJsonObject }?.asJsonObject
                if (kObj != null) {
                    applySealV2Patches(kObj, root)
                }

                val streamsArr = root.getAsJsonArray("streams")
                if (streamsArr != null) {
                    for (element in streamsArr) {
                        val sObj = element.asJsonObject
                        val rawM3u8 = sObj.get("m3u8_url")?.takeIf { !it.isJsonNull }?.asString ?: continue
                        val unsealedM3u8 = unseal(rawM3u8, sealKey)
                        if (unsealedM3u8.isBlank()) continue

                        val finalUrl = when {
                            unsealedM3u8.startsWith("http://") || unsealedM3u8.startsWith("https://") -> unsealedM3u8
                            unsealedM3u8.startsWith("/") -> "$primaryBaseUrl$unsealedM3u8"
                            else -> "$primaryBaseUrl/$unsealedM3u8"
                        }

                        val languages = sObj.getAsJsonArray("languages")
                        val langList = if (languages != null) {
                            languages.mapNotNull { it.asJsonObject.get("name")?.asString }
                        } else emptyList()
                        val langLabel = if (langList.isNotEmpty()) {
                            langList.take(3).joinToString(", ")
                        } else {
                            "Hindi, Tamil, Telugu"
                        }

                        val rawVtt = sObj.get("thumbs_vtt_url")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                        val rawSprite = sObj.get("thumbs_sprite_url")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                        val streamHeaders = headers.toMutableMap()
                        if (rawVtt.isNotBlank()) {
                            val unsealedVtt = unseal(rawVtt, sealKey).ifBlank { rawVtt }
                            val finalVtt = when {
                                unsealedVtt.startsWith("http://") || unsealedVtt.startsWith("https://") -> unsealedVtt
                                unsealedVtt.startsWith("/") -> "$primaryBaseUrl$unsealedVtt"
                                else -> "$primaryBaseUrl/$unsealedVtt"
                            }
                            streamHeaders["__thumbs_vtt_url"] = finalVtt
                        }
                        if (rawSprite.isNotBlank()) {
                            val unsealedSprite = unseal(rawSprite, sealKey).ifBlank { rawSprite }
                            val finalSprite = when {
                                unsealedSprite.startsWith("http://") || unsealedSprite.startsWith("https://") -> unsealedSprite
                                unsealedSprite.startsWith("/") -> "$primaryBaseUrl$unsealedSprite"
                                else -> "$primaryBaseUrl/$unsealedSprite"
                            }
                            streamHeaders["__thumbs_sprite_url"] = finalSprite
                        }

                        val baseStreamHeaders = streamHeaders.toMap()
                        val expanded = expandHlsMasterVariants(
                            masterUrl = finalUrl,
                            baseHeaders = baseStreamHeaders,
                            langLabel = langLabel
                        )
                        if (expanded.isNotEmpty()) {
                            streams.addAll(expanded)
                        } else {
                            streams.add(
                                StreamSource(
                                    quality = "1080p",
                                    format = "HLS",
                                    url = finalUrl,
                                    codec = "H264",
                                    label = "Play4U - 1080p ($langLabel) HLS H264",
                                    provider = "play4u",
                                    audioLangs = langLabel,
                                    directFile = false,
                                    headers = baseStreamHeaders
                                )
                            )
                        }
                    }
                }

                if (streams.isEmpty()) {
                    val movieObj = root.getAsJsonObject("movie")
                    val itemObj = root.getAsJsonObject("item")
                    val rawUrl = movieObj?.get("video_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString
                        ?: movieObj?.get("m3u8_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString
                        ?: itemObj?.get("video_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString
                        ?: itemObj?.get("m3u8_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString
                        ?: root.get("video_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString
                        ?: root.get("m3u8_url")?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString

                    if (rawUrl != null && rawUrl.isNotBlank()) {
                        val unsealed = unseal(rawUrl, sealKey)
                        if (unsealed.isNotBlank()) {
                            val finalUrl = when {
                                unsealed.startsWith("http://") || unsealed.startsWith("https://") -> unsealed
                                unsealed.startsWith("/") -> "$primaryBaseUrl$unsealed"
                                else -> "$primaryBaseUrl/$unsealed"
                            }
                            val expanded = expandHlsMasterVariants(
                                masterUrl = finalUrl,
                                baseHeaders = headers,
                                langLabel = "Multi-Audio"
                            )
                            if (expanded.isNotEmpty()) {
                                streams.addAll(expanded)
                            } else {
                                streams.add(
                                    StreamSource(
                                        quality = "1080p",
                                        format = "HLS",
                                        url = finalUrl,
                                        codec = "H264",
                                        label = "Play4U - 1080p (Multi-Audio) HLS H264",
                                        provider = "play4u",
                                        audioLangs = "Multi-Audio",
                                        directFile = false,
                                        headers = headers
                                    )
                                )
                            }
                        }
                    }
                }

                val subsArr = root.getAsJsonArray("subtitles")
                if (subsArr != null) {
                    for (subEl in subsArr) {
                        val subObj = subEl.asJsonObject
                        val sId = subObj.get("id")?.asString ?: "play4u-sub-${subtitles.size}"
                        val sUrl = subObj.get("url")?.takeIf { !it.isJsonNull }?.asString ?: continue
                        val sLang = subObj.get("lang")?.asString ?: "English"
                        subtitles.add(SubtitleTrack(id = sId, url = sUrl, language = sLang, label = sLang))
                    }
                }
            } catch (_: Exception) {}
        }

        if (streams.isEmpty()) {
            val directM3u8Match = Regex("""["'](https?://[^"'\s]+\.m3u8[^"'\s]*)["']""").find(html)
            if (directM3u8Match != null) {
                streams.add(
                    StreamSource(
                        quality = "1080p",
                        format = "HLS",
                        url = directM3u8Match.groupValues[1],
                        codec = "H264",
                        label = "Play4U - 1080p (Hindi, Tamil, Telugu) HLS H264",
                        provider = "play4u",
                        audioLangs = "Hindi, Tamil, Telugu",
                        directFile = false,
                        headers = headers
                    )
                )
            }
        }

        if (streams.isEmpty()) {
            val sealedMatch = Regex("""pa!~[A-Za-z0-9_\-]+""").find(html)
            if (sealedMatch != null) {
                val unsealed = unseal(sealedMatch.value, sealKey)
                if (unsealed.isNotBlank() && (unsealed.contains(".m3u8") || unsealed.startsWith("http"))) {
                    val finalUrl = when {
                        unsealed.startsWith("http://") || unsealed.startsWith("https://") -> unsealed
                        unsealed.startsWith("/") -> "$primaryBaseUrl$unsealed"
                        else -> "$primaryBaseUrl/$unsealed"
                    }
                    streams.add(
                        StreamSource(
                            quality = "1080p",
                            format = "HLS",
                            url = finalUrl,
                            codec = "H264",
                            label = "Play4U - 1080p (Hindi, Tamil, Telugu) HLS H264",
                            provider = "play4u",
                            audioLangs = "Hindi, Tamil, Telugu",
                            directFile = false,
                            headers = headers
                        )
                    )
                }
            }
        }

        if (streams.isEmpty()) {
            val iframeMatch = Regex("""<iframe[^>]+src=["']([^"']+)["']""").find(html)
            if (iframeMatch != null) {
                val iframeUrl = iframeMatch.groupValues[1]
                val hlsUrl = extractHlsFromIframe(iframeUrl, sealKey)
                if (!hlsUrl.isNullOrBlank()) {
                    streams.add(
                        StreamSource(
                            quality = "1080p",
                            format = "HLS",
                            url = hlsUrl,
                            codec = "H264",
                            label = "Play4U - 1080p (Hindi, Tamil, Telugu) HLS H264",
                            provider = "play4u",
                            audioLangs = "Hindi, Tamil, Telugu",
                            directFile = false,
                            headers = headers
                        )
                    )
                }
            }
        }

        return Pair(streams.distinctBy { "${it.url}#${it.quality}#${it.codec}#${it.label}" }, subtitles)
    }

    private fun expandHlsMasterVariants(
        masterUrl: String,
        baseHeaders: Map<String, String>,
        langLabel: String
    ): List<StreamSource> {
        return try {
            val req = Request.Builder()
                .url(masterUrl)
                .apply {
                    baseHeaders.forEach { (k, v) ->
                        if (!k.startsWith("__") && v.isNotBlank()) {
                            header(k, v)
                        }
                    }
                }
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                resp.body?.string().orEmpty()
            }
            if (!body.contains("#EXT-X-STREAM-INF")) return emptyList()

            data class ParsedVariant(
                val width: Int,
                val height: Int,
                val tierHeight: Int,
                val bandwidth: Long,
                val codec: String
            )

            val parsed = mutableListOf<ParsedVariant>()
            val lines = body.lines()
            for (line in lines) {
                val trimmed = line.trim()
                if (!trimmed.startsWith("#EXT-X-STREAM-INF:")) continue
                val resMatch = Regex("""RESOLUTION=(\d+)x(\d+)""", RegexOption.IGNORE_CASE).find(trimmed)
                val w = resMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val h = resMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val bw = Regex("""BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val codecsRaw = Regex("""CODECS="([^"]+)"""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1).orEmpty().lowercase()
                val codec = when {
                    codecsRaw.contains("hvc1") || codecsRaw.contains("hev1") || codecsRaw.contains("h265") -> "HEVC"
                    codecsRaw.contains("av01") -> "AV1"
                    else -> "H264"
                }
                val tierH = when {
                    w >= 3600 || h >= 2000 -> 2160
                    w >= 2400 || h >= 1350 -> 1440
                    w >= 1800 || h >= 980 -> 1080
                    w >= 1200 || h >= 660 -> 720
                    w >= 800 || h >= 430 -> 480
                    w >= 580 || h >= 320 -> 360
                    h > 0 -> h
                    else -> 0
                }
                val rawH = if (h > 0) h else tierH
                if (tierH > 0) {
                    parsed.add(ParsedVariant(w, rawH, tierH, bw, codec))
                }
            }
            if (parsed.isEmpty()) return emptyList()

            val deduped = parsed
                .sortedWith(compareByDescending<ParsedVariant> { it.tierHeight }.thenByDescending { it.bandwidth })
                .distinctBy { "${it.tierHeight}:${it.bandwidth / 100_000L}:${it.codec}" }

            val countsByTier = deduped.groupingBy { it.tierHeight }.eachCount()
            val seenTier = mutableMapOf<Int, Int>()

            deduped.map { v ->
                val ord = (seenTier[v.tierHeight] ?: 0) + 1
                seenTier[v.tierHeight] = ord
                val hasMultipleSameTier = (countsByTier[v.tierHeight] ?: 0) > 1
                val baseQuality = when {
                    v.tierHeight >= 2160 -> "4K"
                    v.tierHeight >= 1440 -> "1440p"
                    else -> "${v.tierHeight}p"
                }
                val qualityText = if (hasMultipleSameTier && ord == 1) "$baseQuality HQ" else baseQuality
                val mbpsText = if (v.bandwidth > 0L) {
                    String.format(java.util.Locale.US, "%.1f Mbps", v.bandwidth / 1_000_000.0)
                } else {
                    ""
                }
                val detail = listOfNotNull(
                    mbpsText.ifBlank { null },
                    langLabel.ifBlank { null }
                ).joinToString(" • ")

                val variantHeaders = baseHeaders.toMutableMap().apply {
                    put("__hls_variant_height", v.height.toString())
                    if (v.width > 0) put("__hls_variant_width", v.width.toString())
                    if (v.bandwidth > 0L) put("__hls_variant_bitrate", v.bandwidth.toString())
                    put("__hls_variant_codec", v.codec)
                }

                StreamSource(
                    quality = qualityText,
                    format = "HLS",
                    url = masterUrl,
                    codec = v.codec,
                    label = "Play4U - $qualityText ($detail) HLS ${v.codec}",
                    provider = "play4u",
                    audioLangs = langLabel,
                    directFile = false,
                    category = baseQuality,
                    headers = variantHeaders
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractHlsFromIframe(iframeUrl: String, sealKey: String): String? {
        return try {
            val target = when {
                iframeUrl.startsWith("http://") || iframeUrl.startsWith("https://") -> iframeUrl
                iframeUrl.startsWith("/") -> "$primaryBaseUrl$iframeUrl"
                else -> "$primaryBaseUrl/$iframeUrl"
            }
            val req = Request.Builder()
                .url(target)
                .header("User-Agent", mobileUserAgent)
                .header("Referer", "$primaryBaseUrl/")
                .build()
            val res = client.newCall(req).execute()
            if (!res.isSuccessful) return null
            val body = res.body?.string() ?: return null

            val directM3u8Match = Regex("""["'](https?://[^"'\s]+\.m3u8[^"'\s]*)["']""").find(body)
            if (directM3u8Match != null) {
                return directM3u8Match.groupValues[1]
            }

            val sealedMatch = Regex("""pa!~[A-Za-z0-9_\-]+""").find(body)
            if (sealedMatch != null) {
                val unsealed = unseal(sealedMatch.value, sealKey)
                if (unsealed.contains(".m3u8")) {
                    return unsealed
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun unseal(sealed: String, key: String = defaultSealKey): String {
        if (!sealed.startsWith("pa!~")) return sealed
        return try {
            val raw = sealed.substring(4)
            val b64 = raw.replace('-', '+').replace('_', '/')
            val pad = (4 - (b64.length % 4)) % 4
            val padded = if (pad > 0) b64 + "=".repeat(pad) else b64

            val decodedBytes = Base64.getDecoder().decode(padded)
            val keyBytes = key.toByteArray(StandardCharsets.UTF_8)

            val chars = CharArray(decodedBytes.size) { i ->
                val b = decodedBytes[i].toInt() and 0xFF
                val k = keyBytes[i % keyBytes.size].toInt() and 0xFF
                (b xor k).toChar()
            }
            String(chars)
        } catch (_: Exception) {
            ""
        }
    }

    private fun applySealV2Patches(kObj: JsonObject, root: JsonObject) {
        try {
            val salt = kObj.get("s")?.takeIf { it.isJsonPrimitive }?.asString ?: return
            val challengeHex = kObj.get("c")?.takeIf { it.isJsonPrimitive }?.asString ?: return
            val maxIter = kObj.get("m")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt ?: 150000
            val cipherB64 = kObj.get("b")?.takeIf { it.isJsonPrimitive }?.asString ?: return
            if (challengeHex.length != 64) return

            val challengeBytes = ByteArray(32) { idx ->
                challengeHex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
            val saltBytes = salt.toByteArray(StandardCharsets.UTF_8)
            val md = MessageDigest.getInstance("SHA-256")
            var powN = -1
            for (i in 0..maxIter) {
                md.reset()
                md.update(saltBytes)
                md.update(i.toString().toByteArray(StandardCharsets.US_ASCII))
                val digest = md.digest()
                if (digest.contentEquals(challengeBytes)) {
                    powN = i
                    break
                }
            }
            if (powN < 0) return

            md.reset()
            val masterKey = md.digest("$salt:$powN:$sealV2Secret".toByteArray(StandardCharsets.UTF_8))
            val cipher = Base64.getDecoder().decode(cipherB64)
            val plain = ByteArray(cipher.size)
            val ctr = ByteArray(4)
            var blk = 0
            var pos = 0
            while (pos < cipher.size) {
                ctr[0] = ((blk ushr 24) and 0xFF).toByte()
                ctr[1] = ((blk ushr 16) and 0xFF).toByte()
                ctr[2] = ((blk ushr 8) and 0xFF).toByte()
                ctr[3] = (blk and 0xFF).toByte()
                md.reset()
                md.update(masterKey)
                md.update(ctr)
                val ks = md.digest()
                val chunk = minOf(32, cipher.size - pos)
                for (j in 0 until chunk) {
                    plain[pos + j] = (cipher[pos + j].toInt() xor ks[j].toInt()).toByte()
                }
                pos += 32
                blk++
            }

            val patchesJson = String(plain, StandardCharsets.UTF_8)
            val patches = JsonParser.parseString(patchesJson).takeIf { it.isJsonArray }?.asJsonArray ?: return
            for (entry in patches) {
                val pair = entry.takeIf { it.isJsonArray }?.asJsonArray ?: continue
                if (pair.size() < 2) continue
                val pathArr = pair[0].takeIf { it.isJsonArray }?.asJsonArray ?: continue
                val valueEl = pair[1]
                applyPatchAtPath(root, pathArr, valueEl)
            }
        } catch (_: Exception) {}
    }

    private fun applyPatchAtPath(root: JsonObject, pathArr: JsonArray, valueEl: JsonElement) {
        if (pathArr.size() < 2) return
        val startIdx = if (pathArr[0].isJsonPrimitive && pathArr[0].asString == "p") 1 else 0
        if (startIdx >= pathArr.size()) return
        var current: JsonElement = root
        for (idx in startIdx until pathArr.size() - 1) {
            val step = pathArr[idx]
            current = when {
                current.isJsonObject && step.isJsonPrimitive -> {
                    current.asJsonObject.get(step.asString) ?: return
                }
                current.isJsonArray && step.isJsonPrimitive && step.asJsonPrimitive.isNumber -> {
                    val arr = current.asJsonArray
                    val arrIdx = step.asInt
                    if (arrIdx in 0 until arr.size()) arr[arrIdx] else return
                }
                else -> return
            }
        }
        val lastStep = pathArr[pathArr.size() - 1]
        if (current.isJsonObject && lastStep.isJsonPrimitive) {
            current.asJsonObject.add(lastStep.asString, valueEl)
        } else if (current.isJsonArray && lastStep.isJsonPrimitive && lastStep.asJsonPrimitive.isNumber) {
            val arr = current.asJsonArray
            val arrIdx = lastStep.asInt
            if (arrIdx in 0 until arr.size()) {
                arr.set(arrIdx, valueEl)
            }
        }
    }
}
