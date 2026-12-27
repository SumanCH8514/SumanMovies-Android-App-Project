package com.sumanonline.sumanmovies.data.remote.histream

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.util.MediaMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HiStreamPlatform(
    val key: String,
    val name: String,
    val logoUrl: String?,
    val badgeText: String? = null,
    val bgHex: Long = 0xFF1F2937,
    val fgHex: Long = 0xFFFFFFFF
)

class HiStreamMobileClient {

    private val configuredBaseUrl: String
        get() = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("HiStream").trimEnd('/')

    @Volatile
    private var resolvedAppOrigin: String = ""

    private val baseUrl: String
        get() = resolvedAppOrigin.ifBlank { configuredBaseUrl }

    private val gateReferer: String
        get() = "${configuredBaseUrl}/"
    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()
    private val sessionMutex = Mutex()

    @Volatile
    private var lastSessionAt: Long = 0L

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host
            val list = cookieStore.getOrPut(host) { mutableListOf() }
            synchronized(list) {
                for (c in cookies) {
                    list.removeAll { it.name == c.name }
                    list.add(c)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            val result = mutableListOf<Cookie>()
            for ((domain, list) in cookieStore) {
                if (url.host == domain || url.host.endsWith(".$domain")) {
                    synchronized(list) {
                        list.removeAll { it.expiresAt < now }
                        result.addAll(list)
                    }
                }
            }
            return result
        }
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val redirectClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun getPlatforms(): List<HiStreamPlatform> = listOf(
        HiStreamPlatform("netflix", "Netflix", "$baseUrl/providers/netflix.jpeg"),
        HiStreamPlatform("prime", "Prime Video", "$baseUrl/providers/prime.jpeg"),
        HiStreamPlatform("hotstar", "JioHotstar", "$baseUrl/providers/hotstar.jpeg"),
        HiStreamPlatform("zee5", "ZEE5", "$baseUrl/providers/zee5.jpeg"),
        HiStreamPlatform("sonyliv", "SonyLIV", "$baseUrl/providers/sonyliv.jpeg"),
        HiStreamPlatform("appletv", "Apple TV+", "$baseUrl/providers/appletv.jpeg"),
        HiStreamPlatform("mxplayer", "MX Player", "$baseUrl/providers/mxplayer.jpeg"),
        HiStreamPlatform("hoichoi", "Hoichoi", "$baseUrl/providers/hoichoi.jpeg"),
        HiStreamPlatform("ullu", "ULLU", null, badgeText = "ULLU", bgHex = 0xFFC8102E, fgHex = 0xFFFFFFFF),
        HiStreamPlatform("voot", "Voot", null, badgeText = "voot", bgHex = 0xFF7D3CFF, fgHex = 0xFFFFFFFF),
        HiStreamPlatform("altbalaji", "ALTBalaji", null, badgeText = "ALT", bgHex = 0xFFED1C24, fgHex = 0xFFFFFFFF),
        HiStreamPlatform("kooku", "Kooku", null, badgeText = "kooku", bgHex = 0xFF111827, fgHex = 0xFFFF2D55),
        HiStreamPlatform("lionsgate", "Lionsgate Play", "$baseUrl/providers/lionsgate.jpeg")
    )

    fun getLanguages(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("Hindi", "hindi"),
        ProviderCatalogGenre("English", "english"),
        ProviderCatalogGenre("Dual Audio", "dual-audio"),
        ProviderCatalogGenre("Punjabi", "punjabi"),
        ProviderCatalogGenre("Tamil", "tamil"),
        ProviderCatalogGenre("Telugu", "telugu"),
        ProviderCatalogGenre("Korean", "korean"),
        ProviderCatalogGenre("Bengali", "bengali"),
        ProviderCatalogGenre("Malayalam", "malayalam"),
        ProviderCatalogGenre("Marathi", "marathi"),
        ProviderCatalogGenre("Kannada", "kannada"),
        ProviderCatalogGenre("Gujarati", "gujarati"),
        ProviderCatalogGenre("Chinese", "chinese")
    )

    fun getGenres(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("Action", "action"),
        ProviderCatalogGenre("Adventure", "adventure"),
        ProviderCatalogGenre("Comedy", "comedy"),
        ProviderCatalogGenre("Drama", "drama"),
        ProviderCatalogGenre("Thriller", "thriller"),
        ProviderCatalogGenre("Horror", "horror"),
        ProviderCatalogGenre("Romance", "romance"),
        ProviderCatalogGenre("Sci-Fi", "sci-fi"),
        ProviderCatalogGenre("Fantasy", "fantasy"),
        ProviderCatalogGenre("Crime", "crime"),
        ProviderCatalogGenre("Mystery", "mystery"),
        ProviderCatalogGenre("Animation", "animation"),
        ProviderCatalogGenre("Family", "family"),
        ProviderCatalogGenre("Documentary", "documentary"),
        ProviderCatalogGenre("Biography", "biography"),
        ProviderCatalogGenre("History", "history"),
        ProviderCatalogGenre("War", "war"),
        ProviderCatalogGenre("Western", "western"),
        ProviderCatalogGenre("Musical", "musical"),
        ProviderCatalogGenre("Music", "music"),
        ProviderCatalogGenre("Sport", "sport"),
        ProviderCatalogGenre("Suspense", "suspense"),
        ProviderCatalogGenre("Short", "short"),
        ProviderCatalogGenre("Reality-TV", "reality-tv"),
        ProviderCatalogGenre("18+ Adult", "erotic")
    )

    private suspend fun ensureSession(forceRefresh: Boolean = false) {
        val now = System.currentTimeMillis()
        val hasPassCookie = cookieStore.values.any { list ->
            synchronized(list) { list.any { it.name == "hs_pass" && it.expiresAt > now } }
        }
        if (!forceRefresh && hasPassCookie && (now - lastSessionAt) < 25 * 60 * 1000L) {
            return
        }
        sessionMutex.withLock {
            val innerNow = System.currentTimeMillis()
            val innerHasCookie = cookieStore.values.any { list ->
                synchronized(list) { list.any { it.name == "hs_pass" && it.expiresAt > innerNow } }
            }
            if (!forceRefresh && innerHasCookie && (innerNow - lastSessionAt) < 25 * 60 * 1000L) {
                return
            }
            withContext(Dispatchers.IO) {
                try {
                    val configured = configuredBaseUrl
                    if (configured.isBlank()) return@withContext
                    var targetOrigin = resolvedAppOrigin.ifBlank { configured }

                    val tryEnter: (String) -> Int = { origin ->
                        val req = Request.Builder()
                            .url("$origin/enter")
                            .header("User-Agent", mobileUserAgent)
                            .header("Referer", gateReferer)
                            .build()
                        client.newCall(req).execute().use { resp ->
                            resp.body?.close()
                            resp.code
                        }
                    }

                    var code = tryEnter(targetOrigin)
                    if (code !in 200..299) {
                        val landingReq = Request.Builder()
                            .url("$configured/")
                            .header("User-Agent", mobileUserAgent)
                            .build()
                        val discoveredOrigin = client.newCall(landingReq).execute().use { resp ->
                            val html = resp.body?.string().orEmpty()
                            Regex("href=\"(https?://[^\"']+)/enter\"", RegexOption.IGNORE_CASE)
                                .find(html)?.groupValues?.getOrNull(1)?.trimEnd('/')
                        }
                        if (!discoveredOrigin.isNullOrBlank()) {
                            targetOrigin = discoveredOrigin
                            code = tryEnter(targetOrigin)
                        }
                    }

                    if (code in 200..299) {
                        resolvedAppOrigin = targetOrigin
                        lastSessionAt = System.currentTimeMillis()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private suspend fun fetchJsonObject(
        pathAndQuery: String,
        referer: String = "$baseUrl/",
        probeTracker: ProviderProbeTracker? = null,
        isSearch: Boolean = false,
        timeoutMs: Long? = null
    ): JsonObject? = withContext(Dispatchers.IO) {
        ensureSession(false)
        val activeClient = if (timeoutMs != null) {
            client.newBuilder().readTimeout(timeoutMs, TimeUnit.MILLISECONDS).build()
        } else {
            client
        }
        for (attempt in 0..2) {
            try {
                val req = Request.Builder()
                    .url("$baseUrl$pathAndQuery")
                    .header("User-Agent", mobileUserAgent)
                    .header("Referer", referer)
                    .build()
                val result = activeClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string()
                    if (isSearch) {
                        probeTracker?.recordSearchResponse(resp.code, body, "histream.lol")
                    }
                    if ((resp.code == 401 || resp.code == 403) && attempt < 2) {
                        return@use Pair<JsonObject?, Int>(null, 1)
                    }
                    if ((resp.code == 429 || resp.code in 500..504) && attempt < 2) {
                        return@use Pair<JsonObject?, Int>(null, 2)
                    }
                    if (!resp.isSuccessful || body.isNullOrBlank()) {
                        return@use Pair<JsonObject?, Int>(null, 0)
                    }
                    val obj = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                    Pair(obj, 0)
                }
                if (result.second == 1) {
                    ensureSession(forceRefresh = true)
                    kotlinx.coroutines.delay(250L * (attempt + 1))
                    continue
                }
                if (result.second == 2) {
                    kotlinx.coroutines.delay(350L * (attempt + 1))
                    continue
                }
                return@withContext result.first
            } catch (e: Exception) {
                if (isSearch) probeTracker?.recordSearchException(e)
                if (attempt >= 2) return@withContext null
                kotlinx.coroutines.delay(300L * (attempt + 1))
            }
        }
        null
    }

    suspend fun getCatalog(
        tabId: String = "all",
        genre: ProviderCatalogGenre? = null,
        platformKey: String? = null,
        languageKey: String? = null,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val path = if (tabId.startsWith("list:") && genre == null && platformKey.isNullOrBlank() && languageKey.isNullOrBlank()) {
            val parts = tabId.split(":")
            val src = parts.getOrNull(1) ?: "v"
            val cat = parts.getOrNull(2) ?: "latest"
            "/sapi/list?src=${URLEncoder.encode(src, "UTF-8")}&cat=${URLEncoder.encode(cat, "UTF-8")}&page=$page"
        } else {
            val params = mutableListOf<String>()
            if (tabId == "movie" || tabId == "series" || tabId == "anime") {
                params.add("type=${URLEncoder.encode(tabId, "UTF-8")}")
            }
            if (!platformKey.isNullOrBlank()) {
                params.add("prov=${URLEncoder.encode(platformKey, "UTF-8")}")
            }
            if (!languageKey.isNullOrBlank()) {
                params.add("lang=${URLEncoder.encode(languageKey, "UTF-8")}")
            }
            if (genre != null && genre.filterValue.isNotBlank()) {
                params.add("genre=${URLEncoder.encode(genre.filterValue, "UTF-8")}")
            }
            params.add("page=$page")
            "/sapi/browse?${params.joinToString("&")}"
        }

        val root = fetchJsonObject(path, probeTracker = probeTracker) ?: return@withContext Pair(emptyList(), false)
        val arr = root.getAsJsonArray("items") ?: return@withContext Pair(emptyList(), false)
        val list = mutableListOf<MediaItem>()
        for (elem in arr) {
            val obj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            parseCatalogItem(obj)?.let { list.add(it) }
        }
        val hasMore = root.get("hasMore")?.takeIf { !it.isJsonNull && it.asJsonPrimitive.isBoolean }?.asBoolean
            ?: (list.size >= 15)
        Pair(list, hasMore)
    }

    suspend fun search(
        query: String,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val root = fetchJsonObject("/sapi/search?q=$encoded&page=$page", probeTracker = probeTracker, isSearch = true)
            ?: return@withContext emptyList()
        val arr = root.getAsJsonArray("items") ?: return@withContext emptyList()
        val list = mutableListOf<MediaItem>()
        for (elem in arr) {
            val obj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            parseCatalogItem(obj)?.let { list.add(it) }
        }
        list
    }

    private fun parseCatalogItem(obj: JsonObject): MediaItem? {
        val rawId = obj.get("id")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: return null
        val title = obj.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: return null
        val full = obj.get("full")?.takeIf { !it.isJsonNull }?.asString?.trim()
        val yearInt = obj.get("year")?.takeIf { !it.isJsonNull && it.asJsonPrimitive.isNumber }?.asInt
        val kind = obj.get("kind")?.takeIf { !it.isJsonNull }?.asString?.lowercase() ?: "movie"
        val poster = normalizeImageUrl(obj.get("poster")?.takeIf { !it.isJsonNull }?.asString)
        val latest = obj.get("latest")?.takeIf { !it.isJsonNull }?.asString?.trim()

        val mediaType = if (kind == "series") MediaType.SERIES else MediaType.MOVIE
        return MediaItem(
            id = "histream:$rawId",
            title = title,
            overview = full ?: latest ?: "",
            posterUrl = poster,
            backdropUrl = poster,
            year = yearInt?.toString(),
            mediaType = mediaType,
            provider = "histream"
        )
    }

    suspend fun getDetails(idOrCode: String): MediaDetails? = withContext(Dispatchers.IO) {
        val code = idOrCode.removePrefix("histream:").trim()
        if (code.isBlank()) return@withContext null

        val root = fetchJsonObject("/sapi/t?c=${URLEncoder.encode(code, "UTF-8")}", referer = "$baseUrl/title/$code")
            ?: return@withContext null

        val title = root.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: "HiStream Title"
        val full = root.get("full")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: ""
        val kind = root.get("kind")?.takeIf { !it.isJsonNull }?.asString?.lowercase() ?: "movie"
        val yearStr = root.get("year")?.takeIf { !it.isJsonNull && it.asJsonPrimitive.isNumber }?.asInt?.toString()
        val metaObj = root.get("meta")?.takeIf { it.isJsonObject }?.asJsonObject

        val firstShot = root.getAsJsonArray("shots")
            ?.firstOrNull { it.isJsonPrimitive }
            ?.asString
            ?.let { normalizeImageUrl(it) }
        val poster = normalizeImageUrl(metaObj?.get("poster")?.takeIf { !it.isJsonNull }?.asString)
            ?: normalizeImageUrl(root.get("poster")?.takeIf { !it.isJsonNull }?.asString)
            ?: firstShot
        val backdrop = normalizeImageUrl(metaObj?.get("background")?.takeIf { !it.isJsonNull }?.asString)
            ?: firstShot
            ?: poster
        val description = metaObj?.get("description")?.takeIf { !it.isJsonNull }?.asString ?: full
        val rating = metaObj?.get("rating")?.takeIf { !it.isJsonNull }?.asString?.toFloatOrNull()
        val runtime = metaObj?.get("runtime")?.takeIf { !it.isJsonNull }?.asString
            ?.replace(Regex("[^0-9]"), "")?.toIntOrNull()

        val genres = mutableListOf<String>()
        metaObj?.getAsJsonArray("genres")?.forEach { g ->
            g.takeIf { it.isJsonPrimitive }?.asString?.let { genres.add(it) }
        }

        val seasonsList = mutableListOf<Season>()
        if (kind == "series") {
            val groups = root.getAsJsonArray("groups")
            val seasonMap = LinkedHashMap<Int, MutableList<Episode>>()
            if (groups != null) {
                for (gElem in groups) {
                    val gObj = gElem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val gKey = gObj.get("k")?.takeIf { !it.isJsonNull }?.asString ?: continue
                    val seasonNum = gObj.get("season")?.takeIf { !it.isJsonNull }?.asString
                        ?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 1
                    val gRoot = fetchJsonObject("/sapi/g?k=${URLEncoder.encode(gKey, "UTF-8")}", referer = "$baseUrl/title/$code")
                    val items = gRoot?.getAsJsonArray("items")
                    if (items != null) {
                        val epList = seasonMap.getOrPut(seasonNum) { mutableListOf() }
                        for (itemElem in items) {
                            val iObj = itemElem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                            val epNum = iObj.get("ep")?.takeIf { !it.isJsonNull && it.asJsonPrimitive.isNumber }?.asInt ?: continue
                            if (epList.none { it.episodeNumber == epNum }) {
                                epList.add(
                                    Episode(
                                        id = "histream:$code-S${seasonNum}E$epNum",
                                        seasonNumber = seasonNum,
                                        episodeNumber = epNum,
                                        title = "Episode $epNum",
                                        overview = full,
                                        stillUrl = backdrop
                                    )
                                )
                            }
                        }
                    }
                    if (seasonMap[seasonNum]?.isNotEmpty() == true) break
                }
            }
            if (seasonMap.isEmpty()) {
                seasonsList.add(
                    Season(
                        seasonNumber = 1,
                        name = "Season 1",
                        episodeCount = 1,
                        episodes = listOf(Episode("histream:$code-S1E1", 1, 1, "Episode 1", full, backdrop))
                    )
                )
            } else {
                for ((sNum, eps) in seasonMap) {
                    val sortedEps = eps.sortedBy { it.episodeNumber }
                    seasonsList.add(
                        Season(
                            seasonNumber = sNum,
                            name = "Season $sNum",
                            episodeCount = sortedEps.size,
                            episodes = sortedEps
                        )
                    )
                }
            }
        }

        MediaDetails(
            id = "histream:$code",
            title = title,
            overview = description,
            posterUrl = poster,
            backdropUrl = backdrop,
            year = yearStr,
            rating = rating,
            mediaType = if (kind == "series") MediaType.SERIES else MediaType.MOVIE,
            provider = "histream",
            genres = genres,
            runtimeMinutes = runtime,
            seasons = seasonsList
        )
    }

    suspend fun resolveStreams(
        idOrSlug: String,
        season: Int = 1,
        episode: Int = 1,
        title: String? = null,
        releaseYear: String? = null,
        isMovie: Boolean = false,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val cleanId = idOrSlug.removePrefix("histream:").trim()
        val isDirectHiStreamCode = idOrSlug.startsWith("histream:", ignoreCase = true) ||
            cleanId.matches(Regex("^[0-9a-f]{12,24}$"))

        val resolvedCode = if (isDirectHiStreamCode && cleanId.isNotBlank()) {
            cleanId
        } else {
            val cleanTitle = (title ?: "").trim()
            if (cleanTitle.isBlank()) return@withContext emptyList()
            val queries = MediaMatcher.buildSearchQueries(cleanTitle)
            val candidates = mutableListOf<MediaItem>()
            for (q in queries) {
                val res = search(q, 1, probeTracker)
                if (res.isNotEmpty()) {
                    candidates.addAll(res)
                    break
                }
            }
            val filtered = if (isMovie) {
                candidates.filter { it.mediaType == MediaType.MOVIE }
            } else {
                candidates.filter { it.mediaType != MediaType.MOVIE }
            }.ifEmpty { candidates }
            val match = MediaMatcher.findBestMatch(
                filtered,
                targetTitle = cleanTitle,
                targetYear = releaseYear,
                season = season,
                isSeries = !isMovie
            ) ?: return@withContext emptyList()
            match.id.removePrefix("histream:").trim()
        }

        if (resolvedCode.isBlank()) return@withContext emptyList()
        probeTracker?.markContentMatched()

        val titleReferer = "$baseUrl/title/$resolvedCode"
        val titleJson = fetchJsonObject("/sapi/t?c=${URLEncoder.encode(resolvedCode, "UTF-8")}", referer = titleReferer)
            ?: return@withContext emptyList()

        val groupsArr = titleJson.getAsJsonArray("groups") ?: return@withContext emptyList()
        val candidateGroups = mutableListOf<JsonObject>()
        for (elem in groupsArr) {
            val gObj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            if (!isMovie && season > 0) {
                val sStr = gObj.get("season")?.takeIf { !it.isJsonNull }?.asString?.trim()
                if (!sStr.isNullOrBlank()) {
                    val sInt = sStr.toIntOrNull()
                    if (sInt != null && sInt != season) continue
                }
            }
            candidateGroups.add(gObj)
        }
        val baseGroups = if (candidateGroups.isNotEmpty()) candidateGroups else groupsArr.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject }
        val sortedBaseGroups = baseGroups.sortedBy { g ->
            val q = g.get("quality")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val h = g.get("head")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            hiStreamQualityRank("$q $h")
        }
        val groupsToResolve = selectPreferredQualityGroups(sortedBaseGroups)

        val resolvedList = coroutineScope {
            groupsToResolve.map { gObj ->
                async {
                    resolveGroupStreams(gObj, isMovie, episode, titleReferer, probeTracker)
                }
            }.awaitAll().flatten()
        }.toMutableList()

        val has1080 = resolvedList.any { it.quality.contains("1080") }
        if (!has1080) {
            val selectedKeys = groupsToResolve.mapNotNull { it.get("k")?.takeIf { k -> !k.isJsonNull }?.asString }.toSet()
            val fallback1080Groups = sortedBaseGroups.filter { g ->
                val k = g.get("k")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val label = "${g.get("quality")?.takeIf { !it.isJsonNull }?.asString.orEmpty()} ${g.get("head")?.takeIf { !it.isJsonNull }?.asString.orEmpty()}"
                k.isNotBlank() && k !in selectedKeys && label.contains("1080", ignoreCase = true)
            }
            for (gObj in fallback1080Groups) {
                val extra = resolveGroupStreams(gObj, isMovie, episode, titleReferer, probeTracker)
                if (extra.isNotEmpty()) {
                    resolvedList.addAll(extra)
                    break
                }
            }
        }

        val allStreams = resolvedList

        if (allStreams.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(allStreams.size)
        }
        allStreams.sortedWith(
            compareBy<StreamSource>({ hiStreamServerPriority(it) }, { hiStreamQualityRank(it.quality) })
        )
    }

    private fun selectPreferredQualityGroups(groups: List<JsonObject>): List<JsonObject> {
        if (groups.size <= 4) return groups
        val selected = mutableListOf<JsonObject>()
        val usedKeys = mutableSetOf<String>()

        fun labelOf(g: JsonObject): String {
            val head = g.get("head")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val q = g.get("quality")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            return "$q $head".lowercase()
        }

        fun pickFirst(vararg predicates: (String) -> Boolean): JsonObject? {
            for (predicate in predicates) {
                val found = groups.firstOrNull { g ->
                    val key = g.get("k")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    !usedKeys.contains(key) && predicate(labelOf(g))
                }
                if (found != null) return found
            }
            return null
        }

        fun addIfFound(g: JsonObject?) {
            if (g == null) return
            val key = g.get("k")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            if (key.isNotBlank() && usedKeys.add(key)) {
                selected.add(g)
            } else if (key.isBlank()) {
                selected.add(g)
            }
        }

        addIfFound(
            pickFirst(
                { (it.contains("4k") || it.contains("2160")) && (it.contains("web-dl") || it.contains("webdl")) },
                { it.contains("4k") || it.contains("2160") }
            )
        )
        addIfFound(
            pickFirst(
                { it.contains("1080") && (it.contains("hevc") || it.contains("x265")) && !it.contains("10-bit") && !it.contains("10bit") },
                { it.contains("1080") && (it.contains("hevc") || it.contains("x265")) },
                { it.contains("1080") && (it.contains("web-dl") || it.contains("webdl")) },
                { it.contains("1080") }
            )
        )
        addIfFound(
            pickFirst(
                { it.contains("720") && (it.contains("hevc") || it.contains("x265")) && !it.contains("10-bit") && !it.contains("10bit") },
                { it.contains("720") && (it.contains("hevc") || it.contains("x265")) },
                { it.contains("720") && (it.contains("web-dl") || it.contains("webdl")) },
                { it.contains("720") }
            )
        )
        addIfFound(
            pickFirst(
                { it.contains("480") && (it.contains("web-dl") || it.contains("webdl")) },
                { it.contains("480") }
            )
        )

        return if (selected.isNotEmpty()) selected else groups
    }

    private fun hiStreamServerPriority(stream: StreamSource): Int {
        val lowerUrl = stream.url.lowercase()
        val lowerMirror = stream.mirrorName.orEmpty().lowercase()
        val lowerLabel = stream.label.lowercase()
        return when {
            lowerUrl.contains(".r2.dev") ||
                lowerUrl.contains(".r2.cloudflarestorage.com") ||
                lowerMirror.contains("r2") ||
                lowerLabel.contains("r2") -> 0
            lowerMirror.contains("fsl v2") || lowerMirror.contains("fslv2") || lowerLabel.contains("fsl v2") || lowerLabel.contains("fsl2") -> 1
            lowerMirror.contains("fsl") || lowerLabel.contains("fsl") -> 2
            lowerMirror.contains("server 1") || lowerLabel.contains("server 1") || lowerMirror.contains("server1") -> 3
            lowerMirror.contains("10gbps") || lowerMirror.contains("10gb") || lowerLabel.contains("10gb") || lowerUrl.contains("googleusercontent") -> 4
            lowerMirror.contains("pixeldrain") || lowerLabel.contains("pixeldrain") || lowerUrl.contains("pixeldrain") -> 5
            lowerMirror.contains("g-direct") || lowerLabel.contains("gdirect") || lowerUrl.contains("fastdl") -> 6
            else -> 7
        }
    }

    private fun hiStreamQualityRank(quality: String): Int {
        val q = quality.lowercase()
        return when {
            q.contains("4k") || q.contains("2160") -> 0
            q.contains("1080") -> 1
            q.contains("720") -> 2
            q.contains("480") -> 3
            else -> 4
        }
    }

    private suspend fun resolveGroupStreams(
        gObj: JsonObject,
        isMovie: Boolean,
        episode: Int,
        titleReferer: String,
        probeTracker: ProviderProbeTracker?
    ): List<StreamSource> {
        val gKey = gObj.get("k")?.takeIf { !it.isJsonNull }?.asString ?: return emptyList()
        val groupHead = gObj.get("head")?.takeIf { !it.isJsonNull }?.asString ?: ""
        val rawQuality = gObj.get("quality")?.takeIf { !it.isJsonNull }?.asString ?: "1080p"
        val rawSize = gObj.get("size")?.takeIf { !it.isJsonNull }?.asString

        val gJson = fetchJsonObject("/sapi/g?k=${URLEncoder.encode(gKey, "UTF-8")}", referer = titleReferer)
            ?: return emptyList()
        val items = gJson.getAsJsonArray("items") ?: return emptyList()
        var targetItem: JsonObject? = null
        for (elem in items) {
            val iObj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val epVal = iObj.get("ep")?.takeIf { !it.isJsonNull && it.asJsonPrimitive.isNumber }?.asInt
            if (isMovie) {
                if (epVal == null) {
                    targetItem = iObj
                    break
                }
            } else if (epVal == episode) {
                targetItem = iObj
                break
            }
        }
        if (targetItem == null && isMovie && items.size() > 0) {
            targetItem = items[0].takeIf { it.isJsonObject }?.asJsonObject
        }
        val hostsArr = targetItem?.getAsJsonArray("hosts") ?: return emptyList()
        val preferredHosts = hostsArr.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject }
            .filter {
                val hid = it.get("id")?.takeIf { !it.isJsonNull }?.asString?.lowercase()
                hid == "vcloud" || hid == "gdirect"
            }

        return coroutineScope {
            preferredHosts.map { hostObj ->
                async {
                    resolveHostStreams(hostObj, rawQuality, rawSize, groupHead, titleReferer, probeTracker)
                }
            }.awaitAll().flatten()
        }
    }

    private suspend fun resolveHostStreams(
        hostObj: JsonObject,
        fallbackQuality: String,
        fallbackSize: String?,
        groupHead: String,
        titleReferer: String,
        probeTracker: ProviderProbeTracker?
    ): List<StreamSource> {
        val hostId = hostObj.get("id")?.takeIf { !it.isJsonNull }?.asString ?: "vcloud"
        val hostName = hostObj.get("name")?.takeIf { !it.isJsonNull }?.asString ?: hostId
        val hostKey = hostObj.get("k")?.takeIf { !it.isJsonNull }?.asString ?: return emptyList()

        val dlJson = fetchJsonObject(
            "/sapi/dl?k=${URLEncoder.encode(hostKey, "UTF-8")}",
            referer = titleReferer,
            probeTracker = probeTracker,
            timeoutMs = 22000L
        ) ?: return emptyList()

        val file = dlJson.get("file")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }
        val size = dlJson.get("size")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() } ?: fallbackSize
        val optionsArr = dlJson.getAsJsonArray("options") ?: return emptyList()

        val directOptions = optionsArr.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject }
            .filter { opt ->
                val kind = opt.get("kind")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
                val oid = opt.get("id")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
                val oname = opt.get("name")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
                kind == "direct" ||
                    oid.contains("r2") || oname.contains("r2") ||
                    oid.contains("fsl") || oname.contains("fsl") ||
                    oid.contains("server1") || oname.contains("server 1") ||
                    oid == "ten" || oid.contains("10gb") || oname.contains("10gb") ||
                    oid.contains("pixel") || oname.contains("pixeldrain")
            }
            .sortedBy { opt ->
                val oid = opt.get("id")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
                val oname = opt.get("name")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
                when {
                    oid.contains("r2") || oname.contains("r2") -> 0
                    oid == "fsl2" || oid.contains("fslv2") || oname.contains("fsl v2") || oname.contains("fslv2") -> 1
                    oid == "fsl" || oname.contains("fsl") -> 2
                    oid == "server1" || oname.contains("server 1") -> 3
                    oid == "ten" || oid.contains("10gb") || oname.contains("10gb") -> 4
                    oid.contains("pixel") || oname.contains("pixeldrain") -> 5
                    oid == "gdirect" || oname.contains("g-direct") -> 6
                    else -> 7
                }
            }

        val qualityLabel = normalizeQuality(fallbackQuality, file ?: groupHead)
        val isMp4 = (file ?: "").endsWith(".mp4", ignoreCase = true)
        val format = if (isMp4) "MP4" else "MKV"

        val results = coroutineScope {
            directOptions.take(6).map { opt ->
                async {
                    val optId = opt.get("id")?.takeIf { !it.isJsonNull }?.asString ?: "direct"
                    val optName = opt.get("name")?.takeIf { !it.isJsonNull }?.asString ?: optId
                    val goKey = opt.get("k")?.takeIf { !it.isJsonNull }?.asString
                    val streamKey = opt.get("ks")?.takeIf { !it.isJsonNull }?.asString

                    val directUrl = if (!goKey.isNullOrBlank()) {
                        resolveGoRedirect(goKey, titleReferer)
                    } else null

                    val rawFinalUrl = directUrl ?: if (!streamKey.isNullOrBlank()) {
                        resolveRelayStreamUrl(streamKey, titleReferer)
                    } else null

                    val finalUrl = rawFinalUrl?.let { normalizeDirectDownloadUrl(it) }

                    if (finalUrl.isNullOrBlank()) return@async null

                    val sizeTag = if (!size.isNullOrBlank()) " [$size]" else ""
                    StreamSource(
                        quality = qualityLabel,
                        format = format,
                        url = finalUrl,
                        headers = mapOf("User-Agent" to mobileUserAgent),
                        directFile = true,
                        label = "[$qualityLabel] $optName$sizeTag",
                        provider = "histream",
                        title = file ?: groupHead.ifBlank { null },
                        sizeFormatted = size,
                        mirrorName = "$hostName • $optName"
                    )
                }
            }.awaitAll().filterNotNull()
        }

        return results
    }

    private fun normalizeDirectDownloadUrl(url: String): String? {
        val pdMatch = Regex("""https?://pixeldrain\.(?:com|dev)/u/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(url)
        if (pdMatch != null) {
            return "https://pixeldrain.com/api/file/${pdMatch.groupValues[1]}?download"
        }
        val lower = url.lowercase()
        val hasPath = try {
            val uri = android.net.Uri.parse(url)
            !uri.path.isNullOrBlank() && uri.path != "/"
        } catch (_: Exception) {
            false
        }
        if (!hasPath && !lower.contains("pixeldrain")) {
            return null
        }
        return url
    }

    private suspend fun resolveGoRedirect(goKey: String, titleReferer: String): String? = withContext(Dispatchers.IO) {
        val url = "$baseUrl/sapi/go?k=${URLEncoder.encode(goKey, "UTF-8")}&m=d"
        for (attempt in 0..2) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", mobileUserAgent)
                    .header("Referer", titleReferer)
                    .build()
                val outcome = redirectClient.newCall(req).execute().use { resp ->
                    if (resp.code in 300..399) {
                        val loc = resp.header("Location")?.trim()?.takeIf { it.isNotBlank() }
                        val resolved = loc?.let { resp.request.url.resolve(it)?.toString() ?: it }
                        Pair(resolved?.let { normalizeDirectDownloadUrl(it) }, 0)
                    } else if ((resp.code == 401 || resp.code == 403) && attempt < 2) {
                        Pair(null, 1)
                    } else if ((resp.code == 429 || resp.code in 500..504) && attempt < 2) {
                        Pair(null, 2)
                    } else {
                        val body = resp.body?.string().orEmpty()
                        val directMatch = Regex("""https?://(?:video-downloads\.googleusercontent\.com/[^\s"'<>]+|[^\s"'<>]*\.r2\.(?:cloudflarestorage\.com|dev)/[^\s"'<>]+|pixeldrain\.(?:com|dev)/u/[a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(body)
                        Pair(directMatch?.value?.let { normalizeDirectDownloadUrl(it) }, 0)
                    }
                }
                if (outcome.second == 1) {
                    ensureSession(forceRefresh = true)
                    kotlinx.coroutines.delay(200L * (attempt + 1))
                    continue
                }
                if (outcome.second == 2) {
                    kotlinx.coroutines.delay(300L * (attempt + 1))
                    continue
                }
                return@withContext outcome.first
            } catch (_: Exception) {
                if (attempt >= 2) return@withContext null
                kotlinx.coroutines.delay(250L * (attempt + 1))
            }
        }
        null
    }

    private suspend fun resolveRelayStreamUrl(streamKey: String, titleReferer: String): String? {
        val json = fetchJsonObject("/sapi/stream?k=${URLEncoder.encode(streamKey, "UTF-8")}", referer = titleReferer)
            ?: return null
        val gw = json.get("gw")?.takeIf { !it.isJsonNull }?.asString?.trimEnd('/') ?: return null
        val t = json.get("t")?.takeIf { !it.isJsonNull }?.asString ?: return null
        return "$gw/?t=${URLEncoder.encode(t, "UTF-8")}"
    }

    private fun normalizeImageUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$baseUrl$trimmed"
            else -> "$baseUrl/$trimmed"
        }
    }

    private fun normalizeQuality(rawQuality: String, textHint: String): String {
        val combined = "$rawQuality $textHint".lowercase()
        return when {
            combined.contains("2160") || combined.contains("4k") -> "4K"
            combined.contains("1080") -> "1080p"
            combined.contains("720") -> "720p"
            combined.contains("480") -> "480p"
            combined.contains("360") -> "360p"
            else -> rawQuality.ifBlank { "1080p" }
        }
    }
}
