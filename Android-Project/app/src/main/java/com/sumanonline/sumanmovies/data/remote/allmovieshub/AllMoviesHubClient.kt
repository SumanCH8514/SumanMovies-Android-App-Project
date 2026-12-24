package com.sumanonline.sumanmovies.data.remote.allmovieshub

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.sumanonline.sumanmovies.data.models.*
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.concurrent.TimeUnit

internal object AllMoviesHubClient {
    private const val providerKey = "AllMoviesHub"
    private val domainLock = Mutex()
    private var missingDomainAttempt: Long? = null

    private suspend fun ensureBaseUrl(): String = domainLock.withLock {
        val missing = ProviderDomainManager.getBaseUrl(providerKey).isBlank()
        val previous = missingDomainAttempt
        if (missing && previous != null && System.nanoTime() - previous < TimeUnit.SECONDS.toNanos(30)) {
            throw IOException("AllMoviesHub domain unavailable. Please retry shortly.")
        }
        if (missing) missingDomainAttempt = System.nanoTime()
        ProviderDomainManager.syncIfNeeded(force = missing)
        currentCoroutineContext().ensureActive()
        val url = ProviderDomainManager.getBaseUrl(providerKey, keepTrailingSlash = true).toHttpUrlOrNull()
        if (url == null || !url.isHttps || url.username.isNotEmpty() || url.password.isNotEmpty() ||
            url.query != null || url.fragment != null) {
            throw IOException("AllMoviesHub domain unavailable. Please retry shortly.")
        }
        missingDomainAttempt = null
        url.toString()
    }
    private const val defaultDrive = "https://bollydrive.hair"
    private val driveHostRegex = Regex("""^(?:www\.)?bollydrive\.[a-z0-9-]+$""", RegexOption.IGNORE_CASE)
    private fun isDriveHost(host: String): Boolean = driveHostRegex.matches(host)
    @Volatile
    private var activeDrive: String = defaultDrive
    private const val prefix = "allmovieshub:"
    private val client = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()
    private val slots = Semaphore(5)
    private val yearPattern = Regex("""\b(?:19|20)\d{2}\b""")
    private val releaseDate = Regex("""\(((?:19|20)\d{2})\)""")
    private fun releaseYearOf(raw: String) = releaseDate.find(raw)?.groupValues?.get(1) ?: yearPattern.find(raw)?.value
    private val seasonPattern = Regex("""(?i)\b(?:season\s*|s)(\d{1,2})""")
    private val qualityPattern = Regex("""(?i)\b(360|480|540|720|1080|1440|2160)p""")
    private val episodePattern = Regex("""(?i)S(\d+)E(\d+)""")
    private val slugPattern = Regex("""[0-9]+-[a-zA-Z0-9_.-]+\.html""")
    private val gson = Gson()

    private suspend fun read(url: String): String = slots.withPermit {
        currentCoroutineContext().ensureActive()
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (response.code == 429) throw IOException("Too many requests. Please try again later.")
            if (!response.isSuccessful) throw IOException("AllMoviesHub HTTP " + response.code)
            response.body?.string() ?: throw IOException("Empty provider response")
        }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        null
    } catch (_: com.google.gson.JsonParseException) {
        null
    }

    private fun title(raw: String) = raw.removePrefix("Download ")
        .substringBefore(" (20").substringBefore(" (19")
        .replace(Regex("""(?i)\s+(?:season\s*\d+|S\d+E\d+|480p|720p|1080p)\b.*"""), "")
        .trim().ifEmpty { raw }

    private val _menu = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    val menu: kotlinx.coroutines.flow.StateFlow<Set<String>> = _menu

    internal fun menuPaths(doc: Document): Set<String> {
        val host = doc.location().toHttpUrlOrNull()?.host ?: return emptySet()
        return doc.select("a[href]").mapNotNull { link ->
            val url = link.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            if (url.host != host) return@mapNotNull null
            url.encodedPath.trim('/').takeIf { it.matches(Regex("[a-z0-9-]+")) }
        }.toSet()
    }

    suspend fun catalog(category: String = "all", page: Int = 1, query: String = "") =
        withContext(Dispatchers.IO) {
            val base = ensureBaseUrl()
            val path = if (category == "all") "" else "$category/"
            val url = if (query.isNotBlank()) {
                (base + "index.php").toHttpUrl().newBuilder()
                    .addQueryParameter("do", "search").addQueryParameter("subaction", "search")
                    .addQueryParameter("story", query.trim()).build().toString()
            } else base + path + if (page > 1) "page/$page/" else ""
            val doc = Jsoup.parse(read(url), url)
            if (url == base || _menu.value.isEmpty()) {
                val paths = menuPaths(doc)
                if (paths.isNotEmpty()) _menu.value = paths
            }
            parseCatalog(doc, page)
        }

    internal fun parseCatalog(doc: Document, page: Int): Pair<List<MediaItem>, Boolean> {
        val items = doc.select("a[data-post-id][title][href]").mapNotNull { card ->
            val slug = card.absUrl("href").substringAfterLast('/')
            if (!slugPattern.matches(slug)) return@mapNotNull null
            val raw = card.attr("title")
            val series = seasonPattern.containsMatchIn(raw) || raw.contains("web series", true)
            MediaItem(
                id = prefix + slug, title = title(raw), year = releaseYearOf(raw),
                posterUrl = card.selectFirst("img")?.absUrl("src"), overview = raw,
                mediaType = if (series) MediaType.SERIES else MediaType.MOVIE,
                provider = "allmovieshub"
            )
        }.distinctBy { it.id }
        val more = doc.select("a[href]").any { it.attr("href").endsWith("/page/" + (page + 1) + "/") }
        return items to more
    }

    internal data class FileOption(
        val id: String,
        val quality: String,
        val season: Int,
        val episode: Int,
        val hevc: Boolean,
        val driveBase: String = defaultDrive
    )

    internal fun episodes(
        doc: Document,
        quality: String,
        defaultSeason: Int,
        hevc: Boolean,
        driveBase: String = defaultDrive
    ) =
        doc.select("a.ep-row[href]").mapNotNull { row ->
            val id = row.attr("href").substringAfterLast('/')
            if (!id.matches(Regex("[0-9]+"))) return@mapNotNull null
            val file = row.selectFirst(".ep-file")?.text().orEmpty()
            val match = episodePattern.find(file)
            val season = match?.groupValues?.get(1)?.toIntOrNull() ?: defaultSeason
            val episode = match?.groupValues?.get(2)?.toIntOrNull()
                ?: row.selectFirst(".ep-name")?.text()?.substringAfterLast(' ')?.toIntOrNull()
                ?: return@mapNotNull null
            FileOption(id, quality, season, episode, hevc || file.contains("x265", true), driveBase)
        }

    private val indexLock = Mutex()
    private var lastIndex: Pair<String, Pair<Document, List<FileOption>>>? = null
    private var indexedAt = 0L

    private suspend fun listing(id: String, refresh: Boolean = false) = indexLock.withLock {
        val base = ensureBaseUrl()
        val saved = lastIndex
        if (!refresh && saved?.first == base + id && System.nanoTime() - indexedAt < TimeUnit.MINUTES.toNanos(2)) {
            saved.second
        } else {
            fetchListing(base, id).also {
                lastIndex = (base + id) to it
                indexedAt = System.nanoTime()
            }
        }
    }

    private suspend fun fetchListing(base: String, id: String): Pair<Document, List<FileOption>> = coroutineScope {
        val slug = id.removePrefix(prefix)
        require(id.startsWith(prefix) && slugPattern.matches(slug))
        val doc = Jsoup.parse(read(base + slug), base + slug)
        val defaultSeason = seasonPattern.find(doc.selectFirst("h1.entry-title")?.text() ?: doc.title())
            ?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val detectedDrive = doc.select("a[href], script[src], iframe[src]")
            .mapNotNull { el ->
                val raw = el.absUrl("href").ifBlank { el.absUrl("src") }
                raw.toHttpUrlOrNull()?.takeIf { it.isHttps && isDriveHost(it.host) }
            }
            .firstOrNull()
            ?.let { "https://${it.host}" }
            ?: activeDrive
        activeDrive = detectedDrive
        val options = doc.select("a[href]").mapNotNull { a ->
            val url = a.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            if (!url.isHttps || !isDriveHost(url.host)) return@mapNotNull null
            val itemDrive = "https://${url.host}"
            activeDrive = itemDrive
            val path = url.encodedPath.trim('/')
            val quality = qualityPattern.find(a.text())?.value?.lowercase() ?: return@mapNotNull null
            val hevc = a.text().contains("HEVC", true) || a.text().contains("x265", true)
            when {
                path.matches(Regex("file/[0-9]+")) ->
                    async { listOf(FileOption(path.substringAfter('/'), quality, 0, 0, hevc, itemDrive)) }
                path.matches(Regex("episodes/[a-zA-Z0-9]+")) -> async {
                    optional { episodes(Jsoup.parse(read("$itemDrive/$path")), quality, defaultSeason, hevc, itemDrive) }.orEmpty()
                }
                else -> null
            }
        }.awaitAll().flatten().distinctBy { it.id }
        if (options.isEmpty() && (doc.select("a[href*=/episodes/]").isNotEmpty() ||
                !AllMoviesHls.hasPlayer(doc))) throw IOException("No supported files found")
        doc to options
    }

    suspend fun details(id: String, cached: MediaItem?) = withContext(Dispatchers.IO) {
        val (doc, files) = listing(id)
        val raw = doc.selectFirst("h1.entry-title")?.text() ?: cached?.overview ?: doc.title()
        val poster = cached?.posterUrl ?: doc.selectFirst("meta[property=og:image]")?.absUrl("content")
        val seasons = files.filter { it.season > 0 }.groupBy { it.season }.toSortedMap().map { (s, group) ->
            val eps = group.map { it.episode }.distinct().sorted().map { e ->
                Episode("$id:s" + s + "e" + e, e, s, "Episode $e")
            }
            Season(s, "Season $s", eps.size, poster, eps)
        }
        MediaDetails(
            id = id, title = title(raw), year = releaseYearOf(raw),
            posterUrl = poster, backdropUrl = poster, provider = "allmovieshub",
            overview = doc.selectFirst("meta[name=description]")?.attr("content")?.ifBlank { raw } ?: raw,
            mediaType = if (seasons.isEmpty()) MediaType.MOVIE else MediaType.SERIES,
            seasons = seasons
        )
    }

    private data class MirrorResponse(
        @SerializedName("status") val status: String?,
        @SerializedName("download_url") val url: String?
    )

    private suspend fun ready(driveBase: String, file: String, type: String): String? {
        val json = read("$driveBase/ajax.php?ajax=$type&op=status&id=$file")
        val response = gson.fromJson(json, MirrorResponse::class.java) ?: return null
        return response.url?.takeIf { response.status == "ready" }
    }

    internal fun pixelUrl(raw: String): String? {
        val url = raw.toHttpUrlOrNull() ?: return null
        if (!url.isHttps || url.host !in setOf("pixeldrain.dev", "pixeldrain.com")) return null
        val key = Regex("""/(?:u|api/file)/([a-zA-Z0-9_-]+)/?""").matchEntire(url.encodedPath)
            ?.groupValues?.get(1) ?: return null
        return "https://pixeldrain.dev/api/file/$key?download"
    }

    private suspend fun mirrors(file: FileOption): List<StreamSource> = coroutineScope {
        fun stream(url: String, name: String, format: String) = StreamSource(
            quality = file.quality, category = file.quality, format = format, url = url,
            label = "AllMoviesHub • " + file.quality + (if (file.hevc) " HEVC" else "") + " [$name]",
            provider = "allmovieshub", mirrorName = name, codec = if (file.hevc) "HEVC" else null
        )
        val driveBase = file.driveBase.ifBlank { activeDrive }
        val r2 = async {
            optional { ready(driveBase, file.id, "r2_direct") }?.takeIf {
                val url = it.toHttpUrlOrNull()
                url != null && url.isHttps && url.host.endsWith(".r2.cloudflarestorage.com")
            }?.let { stream(it, "R2", "MP4") }
        }
        val page = async { optional { Jsoup.parse(read("$driveBase/file/" + file.id), driveBase) } }
        val pixel = async {
            val gd = page.await()?.select("a[href]")?.mapNotNull { it.absUrl("href").toHttpUrlOrNull() }
                ?.firstOrNull { it.isHttps && it.host.endsWith(".gdflix.io") && it.encodedPath.trimStart('/').startsWith("file/") }
            val direct = gd?.let { optional { Jsoup.parse(read(it.toString())).select("a[href]")
                .firstNotNullOfOrNull { anchor -> pixelUrl(anchor.attr("href")) } } }
                ?: optional { ready(driveBase, file.id, "pixeldrain_direct") }?.let(::pixelUrl)
            direct?.let { stream(it, "PixelDrain", "MKV") }
        }
        val google = async {
            val url = page.await()?.selectFirst("[data-dv]")?.attr("data-dv")?.toHttpUrlOrNull()
            if (url != null && url.isHttps && url.host.endsWith(".googleusercontent.com") &&
                StreamHealthValidator.isStreamableMediaUrl(url.toString())
            ) stream(url.toString(), "Google", "MP4") else null
        }
        listOfNotNull(r2.await(), pixel.await(), google.await())
    }

    private val episodeSuffix = Regex("""(?i)\s*(?:[-–•:]\s*)?(?:S\d{1,2}E\d+|Season\s+\d+(?:\s+Episode\s+\d+)?)\s*$""")
    private val seasonRange = Regex("""(?i)\b(?:season\s*|s)(\d{1,2})(?:\s*[-–]\s*s?(\d{1,2}))?""")
    private fun lookupTitle(value: String) =
        value.replace(episodeSuffix, "").replace(releaseDate, "").trim()

    private fun titleKey(value: String) = java.text.Normalizer.normalize(
        lookupTitle(value), java.text.Normalizer.Form.NFD
    ).lowercase().replace(Regex("""\p{M}+"""), "")
        .replace("&", " and ").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
        .removePrefix("the ")

    internal fun matchListing(
        items: List<MediaItem>, title: String, year: String?, season: Int
    ): MediaItem? {
        val key = titleKey(title)
        if (key.isEmpty()) return null
        val expectedYear = year?.let { yearPattern.find(it)?.value } ?: releaseDate.find(title)?.groupValues?.get(1)
        val matches = items.filter { item ->
            (item.mediaType == MediaType.MOVIE) == (season == 0) &&
                titleKey(item.title) == key && (expectedYear == null || expectedYear == item.year)
        }
        if (season == 0) return matches.singleOrNull()
        val ranked = matches.mapNotNull { item ->
            val range = seasonRange.find(item.overview.orEmpty())
            val start = range?.groupValues?.get(1)?.toIntOrNull()
            val end = range?.groupValues?.get(2)?.toIntOrNull() ?: start
            when {
                start == null || end == null -> 2 to item
                season !in start..end -> null
                start == end -> 0 to item
                else -> 1 to item
            }
        }
        val best = ranked.minOfOrNull { it.first } ?: return null
        return ranked.singleOrNull { it.first == best }?.second
    }

    private data class SearchResult(val query: String, val items: List<MediaItem>, val storedAt: Long)
    @Volatile private var recentSearch: SearchResult? = null

    private suspend fun searchForPlayback(query: String, refresh: Boolean): List<MediaItem> {
        if (query.isBlank()) return emptyList()
        val key = ensureBaseUrl() + query
        val saved = recentSearch
        if (!refresh && saved?.query == key && System.nanoTime() - saved.storedAt < TimeUnit.MINUTES.toNanos(2)) {
            return saved.items
        }
        return catalog(query = query).first.also {
            recentSearch = SearchResult(key, it, System.nanoTime())
        }
    }

    suspend fun resolve(
        id: String, title: String, year: String?, season: Int, episode: Int,
        tracker: ProviderProbeTracker, forceRefresh: Boolean
    ) = withContext(Dispatchers.IO) {
        val nativeListing = id.startsWith(prefix)
        val listingId = if (nativeListing) id.substringBefore(":s") else {
            val results = searchForPlayback(lookupTitle(title), forceRefresh)
            tracker.recordSearchResponse(200)
            matchListing(results, title, year, season)?.id ?: return@withContext emptyList<StreamSource>()
        }
        tracker.markContentMatched()
        val (doc, files) = listing(listingId, forceRefresh)
        val series = files.any { it.season > 0 }
        if (!nativeListing && series != (season > 0)) return@withContext emptyList<StreamSource>()
        val selected = files.filter {
            if (series) it.season == season.coerceAtLeast(1) && it.episode == episode.coerceAtLeast(1)
            else it.season == 0
        }
        if (series && selected.isEmpty()) return@withContext emptyList<StreamSource>()
        val online = async {
            AllMoviesHls.resolve(doc, if (series) season.coerceAtLeast(1) else 0, episode.coerceAtLeast(1))
        }
        val direct = selected.map { async { mirrors(it) } }.awaitAll().flatten()
        val sources = (direct + listOfNotNull(online.await())).distinctBy { it.url }
        tracker.recordRawStreamsFound(sources.size)
        sources
    }
}
