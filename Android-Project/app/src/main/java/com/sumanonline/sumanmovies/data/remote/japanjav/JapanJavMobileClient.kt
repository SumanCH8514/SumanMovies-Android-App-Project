package com.sumanonline.sumanmovies.data.remote.japanjav

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.models.CastMember
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class JapanJavHomeSection(
    val id: String,
    val title: String,
    val seeAllPath: String,
    val items: List<MediaItem>
)

data class JapanJavFilterGroup(
    val id: String,
    val label: String,
    val directPath: String? = null,
    val subItems: List<ProviderCatalogGenre> = emptyList()
)

data class JapanJavDirectoryItem(
    val name: String,
    val countText: String?,
    val path: String
)

class JapanJavMobileClient {

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("JapanJAV", "https://123av.com")

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var cachedFilterGroups: List<JapanJavFilterGroup>? = null

    fun getDefaultFilterGroups(): List<JapanJavFilterGroup> {
        return cachedFilterGroups ?: buildBaseFilterGroups()
    }

    private fun buildBaseFilterGroups(): List<JapanJavFilterGroup> = listOf(
        JapanJavFilterGroup(
            id = "new",
            label = "New",
            directPath = "/en/new"
        ),
        JapanJavFilterGroup(
            id = "hot",
            label = "Hot",
            directPath = "/en/hot"
        ),
        JapanJavFilterGroup(
            id = "recent",
            label = "Recent",
            directPath = "/en/recent"
        ),
        JapanJavFilterGroup(
            id = "trending",
            label = "Trending",
            subItems = listOf(
                ProviderCatalogGenre("Today", "/en/all?sort=today"),
                ProviderCatalogGenre("This week", "/en/all?sort=week"),
                ProviderCatalogGenre("This month", "/en/all?sort=month")
            )
        ),
        JapanJavFilterGroup(
            id = "types",
            label = "Types",
            subItems = listOf(
                ProviderCatalogGenre("Censored", "/en/censored"),
                ProviderCatalogGenre("Uncensored", "/en/uncensored"),
                ProviderCatalogGenre("Uncensored Leaked", "/en/uncensored-leaked")
            )
        ),
        JapanJavFilterGroup(
            id = "collections",
            label = "Collections",
            subItems = listOf(
                ProviderCatalogGenre("All Genres", "/en/genres"),
                ProviderCatalogGenre("Actresses", "/en/actresses"),
                ProviderCatalogGenre("Makers", "/en/makers"),
                ProviderCatalogGenre("Series", "/en/series"),
                ProviderCatalogGenre("Solowork", "/en/genres/solowork"),
                ProviderCatalogGenre("Creampie", "/en/genres/creampie"),
                ProviderCatalogGenre("Big Boobs", "/en/genres/big-tits"),
                ProviderCatalogGenre("Drama", "/en/genres/drama"),
                ProviderCatalogGenre("Married Woman", "/en/genres/married-woman"),
                ProviderCatalogGenre("Beautiful Girl", "/en/genres/beautiful-girl"),
                ProviderCatalogGenre("POV", "/en/genres/pov"),
                ProviderCatalogGenre("Gonzo", "/en/genres/gonzo")
            )
        ),
        JapanJavFilterGroup(
            id = "amateur",
            label = "Amateur",
            subItems = listOf(
                ProviderCatalogGenre("All Amateur", "/en/genres/amateur"),
                ProviderCatalogGenre("SIRO", "/en/tags/siro"),
                ProviderCatalogGenre("LUXU", "/en/tags/259luxu"),
                ProviderCatalogGenre("200GANA", "/en/tags/200gana"),
                ProviderCatalogGenre("PRESTIGE", "/en/tags/prestige-premium"),
                ProviderCatalogGenre("ORECO", "/en/tags/230oreco"),
                ProviderCatalogGenre("S-CUTE", "/en/makers/s-cute"),
                ProviderCatalogGenre("ARA", "/en/tags/261ara"),
                ProviderCatalogGenre("390JAC", "/en/tags/390jac")
            )
        ),
        JapanJavFilterGroup(
            id = "uncensored",
            label = "Uncensored",
            subItems = listOf(
                ProviderCatalogGenre("All Uncensored", "/en/uncensored"),
                ProviderCatalogGenre("Uncensored Leaked", "/en/uncensored-leaked"),
                ProviderCatalogGenre("FC2", "/en/makers/fc2"),
                ProviderCatalogGenre("HEYZO", "/en/makers/heyzo"),
                ProviderCatalogGenre("1pondo", "/en/makers/1pondo"),
                ProviderCatalogGenre("Caribbeancom", "/en/makers/caribbeancom"),
                ProviderCatalogGenre("10musume", "/en/makers/10musume"),
                ProviderCatalogGenre("Pacopacomama", "/en/makers/pacopacomama"),
                ProviderCatalogGenre("Tokyo Hot", "/en/makers/tokyo-hot"),
                ProviderCatalogGenre("XXX-AV", "/en/makers/xxx-av")
            )
        )
    )

    suspend fun getFilterGroups(): List<JapanJavFilterGroup> = withContext(Dispatchers.IO) {
        cachedFilterGroups?.let { return@withContext it }
        val baseGroups = buildBaseFilterGroups()
        val genresHtml = fetchHtml("$baseUrl/en/genres")
        if (genresHtml.isNullOrBlank()) {
            return@withContext baseGroups
        }
        val scrapedGenres = parseGenreDirectory(genresHtml).take(40)
        if (scrapedGenres.isEmpty()) {
            return@withContext baseGroups
        }
        val enriched = baseGroups.map { grp ->
            if (grp.id == "collections") {
                val fixed = grp.subItems.take(4)
                val dynamic = scrapedGenres.map { dir ->
                    val label = if (!dir.countText.isNullOrBlank()) "${dir.name} (${dir.countText})" else dir.name
                    ProviderCatalogGenre(label, dir.path)
                }
                grp.copy(subItems = (fixed + dynamic).distinctBy { it.filterValue })
            } else {
                grp
            }
        }
        cachedFilterGroups = enriched
        enriched
    }

    suspend fun getHomeSections(): List<JapanJavHomeSection> = withContext(Dispatchers.IO) {
        coroutineScope {
            val homeDef = async { fetchHtml("$baseUrl/en") }
            val recDef = async { fetchRecommendedHomeItems() }
            val amateurDef = async { browsePaged("/en/genres/amateur", 1).first }
            val creampieDef = async { browsePaged("/en/genres/creampie", 1).first }
            val gonzoDef = async { browsePaged("/en/genres/gonzo", 1).first }

            val homeHtml = homeDef.await().orEmpty()
            val newReleases = extractSectionCards(homeHtml, "New Releases").ifEmpty {
                browsePaged("/en/new", 1).first
            }
            val recentlyAdded = extractSectionCards(homeHtml, "Recently Added").ifEmpty {
                browsePaged("/en/recent", 1).first
            }
            val recommended = recDef.await().ifEmpty {
                browsePaged("/en/hot", 1).first
            }
            val amateur = amateurDef.await()
            val creampie = creampieDef.await()
            val gonzo = gonzoDef.await()

            listOf(
                JapanJavHomeSection("recommended", "Recommended for you", "/en/hot", recommended),
                JapanJavHomeSection("amateur", "Amateur", "/en/genres/amateur", amateur),
                JapanJavHomeSection("creampie", "Creampie", "/en/genres/creampie", creampie),
                JapanJavHomeSection("gonzo", "Gonzo", "/en/genres/gonzo", gonzo),
                JapanJavHomeSection("new_releases", "New Releases", "/en/new", newReleases),
                JapanJavHomeSection("recently_added", "Recently Added", "/en/recent", recentlyAdded)
            ).filter { it.items.isNotEmpty() }
        }
    }

    suspend fun browsePaged(
        pathOrUrl: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val normalizedPath = pathOrUrl.trim().let {
            if (it.startsWith("http")) it else "$baseUrl/${it.trimStart('/')}"
        }
        val sep = if (normalizedPath.contains("?")) "&" else "?"
        val targetUrl = if (page > 1) "$normalizedPath${sep}page=$page" else normalizedPath
        val html = fetchHtml(targetUrl) ?: return@withContext Pair(emptyList(), false)
        val items = parseCards(html)
        val hasMore = html.contains("page=${page + 1}", ignoreCase = true) ||
            html.contains("rel=\"next\"", ignoreCase = true) ||
            items.size >= 12
        Pair(items, hasMore)
    }

    suspend fun searchPaged(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Pair(emptyList(), false)
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val targetUrl = if (page > 1) {
            "$baseUrl/en/search?keyword=$encoded&page=$page"
        } else {
            "$baseUrl/en/search?keyword=$encoded"
        }
        val html = fetchHtml(targetUrl) ?: return@withContext Pair(emptyList(), false)
        val items = parseCards(html)
        val hasMore = html.contains("page=${page + 1}", ignoreCase = true) ||
            html.contains("rel=\"next\"", ignoreCase = true) ||
            items.size >= 12
        Pair(items, hasMore)
    }

    suspend fun getDirectoryList(path: String): List<JapanJavDirectoryItem> = withContext(Dispatchers.IO) {
        val targetUrl = "$baseUrl/${path.trimStart('/')}"
        val html = fetchHtml(targetUrl) ?: return@withContext emptyList()
        parseGenreDirectory(html)
    }

    suspend fun getDetails(idOrSlug: String): MediaDetails? = withContext(Dispatchers.IO) {
        val slug = idOrSlug.removePrefix("japanjav:").trim().trim('/')
        if (slug.isBlank()) return@withContext null
        val pageUrl = "$baseUrl/en/v/$slug"
        val html = fetchHtml(pageUrl) ?: return@withContext null

        val rawH1 = Regex("""<h1[^>]*class="[^"]*watch__title[^"]*"[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?: Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            ?: slug.uppercase()
        val title = decodeHtml(rawH1.replace(Regex("<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()

        val posterFromPlayer = Regex("""poster=([^&"'\\]+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let {
                try {
                    java.net.URLDecoder.decode(it, "UTF-8")
                } catch (_: Exception) {
                    it
                }
            }
        val ogImage = Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?.takeIf { !it.contains("logo", ignoreCase = true) }
        val posterUrl = posterFromPlayer?.takeIf { it.startsWith("http") } ?: ogImage

        val descRaw = Regex("""<p[^>]*class="[^"]*watch__desc-text[^"]*"[^>]*>([\s\S]*?)</p>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?: Regex("""<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            ?: ""
        val overview = decodeHtml(descRaw.replace(Regex("<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()

        val genres = mutableListOf<String>()
        val cast = mutableListOf<CastMember>()
        var releaseDate: String? = null
        var codeText: String? = null
        var makerText: String? = null
        var typeText: String? = null
        var durationMin: Int? = null

        val rowRegex = Regex("""<div[^>]*class="[^"]*watch__info-row[^"]*"[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
        for (rm in rowRegex.findAll(html)) {
            val rowHtml = rm.groupValues[1]
            val dt = Regex("""<dt[^>]*>([\s\S]*?)</dt>""", RegexOption.IGNORE_CASE)
                .find(rowHtml)?.groupValues?.get(1)
                ?.let { decodeHtml(it.replace(Regex("<[^>]+>"), "")).trim() }
                ?: continue
            val ddHtml = Regex("""<dd[^>]*>([\s\S]*?)</dd>""", RegexOption.IGNORE_CASE)
                .find(rowHtml)?.groupValues?.get(1)
                ?: continue
            val anchorTexts = Regex("""<a[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
                .findAll(ddHtml)
                .map { decodeHtml(it.groupValues[1].replace(Regex("<[^>]+>"), "")).trim() }
                .filter { it.isNotBlank() }
                .toList()
            val plainDd = decodeHtml(ddHtml.replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()

            when {
                dt.equals("Code", ignoreCase = true) -> codeText = plainDd
                dt.equals("Type", ignoreCase = true) -> typeText = plainDd
                dt.contains("Release", ignoreCase = true) -> releaseDate = plainDd
                dt.equals("Duration", ignoreCase = true) -> {
                    durationMin = parseDurationMinutes(plainDd)
                }
                dt.contains("Maker", ignoreCase = true) || dt.contains("Studio", ignoreCase = true) -> {
                    makerText = anchorTexts.firstOrNull() ?: plainDd
                }
                dt.contains("Actress", ignoreCase = true) -> {
                    anchorTexts.forEach { name ->
                        cast.add(CastMember(id = name.hashCode(), name = name, character = "Actress", profileUrl = null))
                    }
                }
                dt.contains("Genre", ignoreCase = true) || dt.contains("Tag", ignoreCase = true) -> {
                    genres.addAll(anchorTexts.ifEmpty { listOf(plainDd) })
                }
            }
        }

        if (!typeText.isNullOrBlank() && !genres.contains(typeText)) {
            genres.add(0, typeText)
        }
        if (!makerText.isNullOrBlank() && !genres.contains(makerText)) {
            genres.add(makerText)
        }

        val infoSummary = buildList {
            if (!codeText.isNullOrBlank()) add("Code: $codeText")
            if (!typeText.isNullOrBlank()) add("Type: $typeText")
            if (!makerText.isNullOrBlank()) add("Maker: $makerText")
            if (!releaseDate.isNullOrBlank()) add("Released: $releaseDate")
        }.joinToString(" • ")

        val fullOverview = listOf(infoSummary, overview)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .ifBlank { title }

        val firstGenreSlug = Regex("""href=["'](/en/genres/[^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        val similarItems = fetchWatchSimilarItems(slug, html).ifEmpty {
            if (!firstGenreSlug.isNullOrBlank()) {
                browsePaged(firstGenreSlug, 1).first.filter { it.id != "japanjav:$slug" }.take(12)
            } else {
                emptyList()
            }
        }

        MediaDetails(
            id = "japanjav:$slug",
            title = title,
            overview = fullOverview,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            releaseDate = releaseDate,
            year = releaseDate?.take(4)?.takeIf { it.all(Char::isDigit) },
            rating = null,
            runtimeMinutes = durationMin,
            genres = genres.distinct(),
            mediaType = MediaType.MOVIE,
            cast = cast.distinctBy { it.name },
            similar = similarItems
        )
    }

    suspend fun resolveStreams(
        idOrSlug: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val slug = idOrSlug.removePrefix("japanjav:").trim().trim('/')
        if (slug.isBlank()) return@withContext emptyList()
        val pageUrl = "$baseUrl/en/v/$slug"
        val html = fetchHtml(pageUrl, probeTracker = probeTracker) ?: return@withContext emptyList()
        probeTracker?.markContentMatched()

        val embedItems = parsePlayerEpisodesJson(html)
        if (embedItems.isEmpty()) return@withContext emptyList()

        val streams = coroutineScope {
            embedItems.mapIndexed { idx, (epName, embedUrl) ->
                async {
                    resolveEmbedToStream(epName, embedUrl, idx)
                }
            }.awaitAll().filterNotNull()
        }

        val deduped = streams.distinctBy { it.url }
        if (deduped.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(deduped.size)
        }
        deduped
    }

    private fun parsePlayerEpisodesJson(html: String): List<Pair<String, String>> {
        val m = Regex("""x-data=["']player\(JSON\.parse\('([^']+)'\)""", RegexOption.IGNORE_CASE).find(html)
            ?: return emptyList()
        val rawEscaped = m.groupValues[1]
        val jsonStr = rawEscaped
            .replace("\\u0022", "\"")
            .replace("\\\\/", "/")
            .replace("\\/", "/")
            .replace("\\'", "'")
        return try {
            val arr = JsonParser.parseString(jsonStr).asJsonArray
            arr.mapNotNull { el ->
                val obj = el.asJsonObject
                val rawUrl = obj.get("url")?.asString?.trim() ?: return@mapNotNull null
                val url = rawUrl.replace("\\/", "/").trim()
                val name = obj.get("name")?.asString?.trim().orEmpty().ifBlank { "Server" }
                if (url.startsWith("http")) name to url else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun resolveEmbedToStream(name: String, embedUrl: String, index: Int): StreamSource? {
        return try {
            val origin = Regex("""(https?://[^/]+)""").find(embedUrl)?.groupValues?.get(1) ?: return null
            val hashId = Regex("""/e/([A-Za-z0-9_-]+)""").find(embedUrl)?.groupValues?.get(1) ?: return null
            val streamApiUrl = "$origin/stream?id=$hashId"
            val req = Request.Builder()
                .url(streamApiUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Referer", embedUrl)
                .header("Accept", "application/json")
                .build()
            val jsonStr = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string() ?: return null
            }
            val root = JsonParser.parseString(jsonStr).asJsonObject
            val media = root.getAsJsonObject("media") ?: return null
            val streamUrl = media.get("stream")?.asString?.trim()?.takeIf { it.startsWith("http") } ?: return null
            StreamHealthValidator.markHealth(streamUrl, true)
            val serverLabel = if (index == 0) "Japan JAV • HD" else "Japan JAV • Server ${index + 1}"
            StreamSource(
                quality = "1080p",
                format = if (streamUrl.contains(".mp4", ignoreCase = true)) "MP4" else "HLS",
                url = streamUrl,
                headers = mapOf(
                    "Referer" to embedUrl,
                    "Origin" to origin,
                    "User-Agent" to mobileUserAgent
                ),
                directFile = true,
                label = serverLabel,
                provider = "japanjav",
                title = name,
                isOnline = true,
                mirrorName = "JapanJAV HLS"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSectionCards(html: String, heading: String): List<MediaItem> {
        val idx = html.indexOf(heading, ignoreCase = true)
        if (idx == -1) return emptyList()
        val endIdx = html.indexOf("<section", idx + heading.length, ignoreCase = true)
            .takeIf { it > idx } ?: minOf(html.length, idx + 28000)
        return parseCards(html.substring(idx, endIdx))
    }

    private fun parseCards(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()
        val cardChunks = html.split(Regex("""<div\s+class="card"""", RegexOption.IGNORE_CASE))
        for (i in 1 until cardChunks.size) {
            val chunk = cardChunks[i].take(2200)
            val hrefMatch = Regex("""href=["'](/en/v/([^"'?#]+)|https?://[^/]+/en/v/([^"'?#]+))["']""", RegexOption.IGNORE_CASE)
                .find(chunk) ?: continue
            val slug = (hrefMatch.groupValues[2].ifBlank { hrefMatch.groupValues[3] }).trim().trim('/')
            if (slug.isBlank() || !seen.add(slug)) continue

            val cover = Regex("""<img[^>]+(?:data-src|src)=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(chunk)?.groupValues?.get(1)
            val duration = Regex("""<span[^>]*class="[^"]*card__dur[^"]*"[^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE)
                .find(chunk)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim()
            val rawTitle = Regex("""<a[^>]*class="[^"]*card__link[^"]*"[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
                .find(chunk)?.groupValues?.get(1)
                ?: slug.uppercase()
            val cleanTitle = decodeHtml(rawTitle.replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { slug.uppercase() }

            items.add(
                MediaItem(
                    id = "japanjav:$slug",
                    title = cleanTitle,
                    overview = if (!duration.isNullOrBlank()) "Duration: $duration" else cleanTitle,
                    posterUrl = cover,
                    backdropUrl = cover,
                    year = duration,
                    mediaType = MediaType.MOVIE,
                    provider = "japanjav"
                )
            )
        }
        return items
    }

    private fun parseGenreDirectory(html: String): List<JapanJavDirectoryItem> {
        val list = mutableListOf<JapanJavDirectoryItem>()
        val seen = mutableSetOf<String>()
        val linkRegex = Regex("""<a[^>]+href=["'](/en/(?:genres|makers|actresses|series|tags)/[^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
        for (m in linkRegex.findAll(html)) {
            val path = m.groupValues[1].trim()
            if (!seen.add(path)) continue
            val inner = decodeHtml(m.groupValues[2].replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            if (inner.isBlank() || inner.length > 60) continue
            val countMatch = Regex("""^(.*?)\s+([\d,]+)$""").find(inner)
            val name = countMatch?.groupValues?.get(1)?.trim()?.ifBlank { inner } ?: inner
            val countText = countMatch?.groupValues?.get(2)?.trim()
            list.add(JapanJavDirectoryItem(name = name, countText = countText, path = path))
        }
        return list
    }

    private fun fetchRecommendedHomeItems(): List<MediaItem> {
        return try {
            val homeHtml = fetchHtml("$baseUrl/en") ?: return emptyList()
            val recMatch = Regex("""recSections\(\{([^}]+)\}\)""").find(homeHtml)?.groupValues?.get(1) ?: return emptyList()
            val recBase = Regex("""base:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: return emptyList()
            val recKey = Regex("""key:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: return emptyList()
            val cdn = Regex("""cdn:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: "https://icdn.123av.me"
            fetchRec2Items(recBase, recKey, cdn, "/sections", """{"locale":"en","count":1,"itemsCount":12}""")
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchWatchSimilarItems(code: String, html: String): List<MediaItem> {
        return try {
            val recMatch = Regex("""recommendation\(\{([^}]+)\}\)""").find(html)?.groupValues?.get(1) ?: return emptyList()
            val recBase = Regex("""base:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: return emptyList()
            val recKey = Regex("""key:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: return emptyList()
            val cdn = Regex("""cdn:\s*'([^']+)'""").find(recMatch)?.groupValues?.get(1) ?: "https://icdn.123av.me"
            fetchRec2Items(
                recBase,
                recKey,
                cdn,
                "/recommend",
                """{"scenario":"watch-similar","code":"$code","count":12,"locale":"en"}"""
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchRec2Items(
        recBase: String,
        recKey: String,
        cdn: String,
        path: String,
        jsonBody: String
    ): List<MediaItem> {
        val ts = (System.currentTimeMillis() / 1000L).toString()
        val sig = simpleHash(recKey + ts + mobileUserAgent)
        val url = "${recBase.trimEnd('/')}$path?timestamp=$ts&signature=$sig"
        val req = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .header("User-Agent", mobileUserAgent)
            .header("Origin", baseUrl)
            .header("Referer", "$baseUrl/")
            .build()
        val body = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string() ?: return emptyList()
        }
        val root = JsonParser.parseString(body).asJsonObject
        val arr: JsonArray = when {
            root.has("items") && root.get("items").isJsonArray -> root.getAsJsonArray("items")
            root.has("sections") && root.get("sections").isJsonArray -> {
                val secs = root.getAsJsonArray("sections")
                if (secs.size() > 0) secs[0].asJsonObject.getAsJsonArray("items") ?: JsonArray() else JsonArray()
            }
            else -> JsonArray()
        }
        return arr.mapNotNull { el ->
            val obj = el.asJsonObject
            val code = obj.get("code")?.asString?.trim()?.lowercase() ?: return@mapNotNull null
            val titleEn = obj.get("title_en")?.asString?.trim()
                ?: obj.get("title")?.asString?.trim()
                ?: code.uppercase()
            val cover = obj.get("cover")?.asString?.trim()?.let {
                if (it.startsWith("http")) it else "$cdn/${it.trimStart('/')}"
            }
            val dur = obj.get("duration")?.asString?.trim()
            MediaItem(
                id = "japanjav:$code",
                title = "${code.uppercase()} — $titleEn",
                overview = if (!dur.isNullOrBlank()) "Duration: $dur" else titleEn,
                posterUrl = cover,
                backdropUrl = cover,
                year = dur,
                mediaType = MediaType.MOVIE,
                provider = "japanjav"
            )
        }
    }

    private fun simpleHash(input: String): String {
        var hash = 0
        for (ch in input) {
            hash = (hash shl 5) - hash + ch.code
        }
        return java.lang.Long.toHexString(hash.toLong() and 0xffffffffL)
    }

    private fun parseDurationMinutes(text: String): Int? {
        val hms = Regex("""(\d+):(\d{2}):(\d{2})""").find(text)
        if (hms != null) {
            val h = hms.groupValues[1].toIntOrNull() ?: 0
            val m = hms.groupValues[2].toIntOrNull() ?: 0
            return h * 60 + m
        }
        val ms = Regex("""(\d+):(\d{2})""").find(text)
        if (ms != null) {
            return ms.groupValues[1].toIntOrNull()
        }
        return Regex("""(\d+)\s*min""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun fetchHtml(url: String, probeTracker: ProviderProbeTracker? = null): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$baseUrl/")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                val host = ProviderDomainManager.getHost("JapanJAV", "123av.com")
                probeTracker?.recordStreamResponse(resp.code, body, host)
                if (resp.isSuccessful) body else null
            }
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            null
        }
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
