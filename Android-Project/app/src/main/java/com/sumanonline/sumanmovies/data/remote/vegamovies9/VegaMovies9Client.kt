package com.sumanonline.sumanmovies.data.remote.vegamovies9

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

internal object VegaMovies9Client {
    const val prefix = "vegamovies9:"
    private const val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .callTimeout(16, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val slug = Regex("""\d+-[\w.-]+\.html""")
    private val year = Regex("""\(((?:19|20)\d{2})\)""")
    private val series = Regex("""(?i)\b(?:season|series|s\d{1,2}(?:e\d+)?)\b""")
    private val suffix = Regex("""(?i)\s+(?:\((?:19|20)\d{2}\)|\(?season\s*\d+|s\d{1,2}\b|(?:480|720|1080|2160)p\b|(?:multi|dual) audio\b).*""")
    private val quality = Regex("""(?i)\b(?:480p|720p|1080p|2160p|4k)\b""")
    private val sizeRegex = Regex("""(?i)\b(\d+(?:\.\d+)?\s*(?:GB|MB|GiB|MiB))\b""")
    private val pixelDrainIdRegex = Regex("""/u/([A-Za-z0-9]+)""")
    private val languages = "Hindi English Japanese Korean Tamil Telugu Malayalam Kannada Bengali Marathi Punjabi Gujarati Spanish French German Chinese Thai".split(" ")
    val platforms = linkedMapOf("nf" to "Netflix", "amzn" to "Prime Video", "jhs" to "JioHotstar", "crunchyroll" to "Crunchyroll")

    data class Entry(val item: MediaItem, val tags: Set<String>)
    data class Page(val entries: List<Entry>, val years: Set<String>, val more: Boolean)
    data class Link(val title: String, val label: String, val url: String)
    data class ExternalLink(val label: String, val url: String)
    data class ResolvedStreams(
        val pageUrl: String,
        val streams: List<StreamSource>,
        val transferItLinks: List<ExternalLink>
    )

    suspend fun base(): HttpUrl {
        val key = "VegaMovies9"
        ProviderDomainManager.syncIfNeeded(force = ProviderDomainManager.getBaseUrl(key).isBlank())
        return ProviderDomainManager.getBaseUrl(key, keepTrailingSlash = true).toHttpUrlOrNull()
            ?.takeIf { it.isHttps && it.username.isEmpty() && it.password.isEmpty() }
            ?: throw IOException("VegaMovies9 is not configured. Please refresh later.")
    }

    private fun read(url: HttpUrl, referer: String? = null): Document {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
        }
        return http.newCall(reqBuilder.build()).execute().use { response ->
            if (response.header("cf-mitigated") == "challenge" || response.code == 403)
                throw IOException("VegaMovies9 requires browser verification. Please try again later.")
            if (response.code == 429) throw IOException("VegaMovies9 is busy. Please try again later.")
            if (!response.isSuccessful) throw IOException("VegaMovies9 returned HTTP " + response.code)
            Jsoup.parse(response.body?.string().orEmpty(), response.request.url.toString())
        }
    }

    suspend fun page(base: HttpUrl, number: Int, year: String?): Page = withContext(Dispatchers.IO) {
        val url = base.newBuilder().apply {
            if (year != null) addPathSegment("movies-by-year").addPathSegment(year)
            if (number > 1) addPathSegment("page").addPathSegment(number.toString())
        }.build()
        val doc = read(url)
        currentCoroutineContext().ensureActive()
        parse(doc, number)
    }

    internal fun parse(doc: Document, number: Int): Page {
        val host = doc.location().toHttpUrlOrNull()?.host
        val entries = doc.select("a[data-post-id][title][href]").mapNotNull { a ->
            val url = a.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            val path = url.encodedPath.trim('/')
            if (url.host != host || !slug.matches(path)) return@mapNotNull null
            val raw = a.attr("title").trim()
            val title = raw.replace(suffix, "").trim().ifEmpty { raw }
            val categories = a.closest("article")?.classNames().orEmpty()
            val isSeries = categories.any { it.endsWith("-series") } ||
                (!raw.contains("Full Movie", true) && series.containsMatchIn(raw.removePrefix(title)))
            val tags = buildSet {
                platforms.keys.filter { "category-$it" in categories }.forEach { add("provider:$it") }
                val metadata = raw.removePrefix(title)
                languages.filter { metadata.contains(it, true) || "category-" + it.lowercase() in categories }
                    .forEach { add("lang:$it") }
                if (metadata.contains("Dual Audio", true)) add("lang:Dual Audio")
                if (metadata.contains("Multi Audio", true)) add("lang:Multi Audio")
            }
            Entry(MediaItem(
                id = prefix + path, title = title, overview = raw, provider = "vegamovies9",
                year = year.find(raw)?.groupValues?.get(1),
                mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                posterUrl = a.selectFirst("img")?.absUrl("src")
            ), tags)
        }.distinctBy { it.item.id }
        val paths = doc.select("a[href]").mapNotNull { a ->
            a.absUrl("href").toHttpUrlOrNull()?.takeIf { it.host == host }?.encodedPath?.trim('/')
        }
        val years = paths.filter { it.matches(Regex("movies-by-year/(19|20)[0-9]{2}")) }
            .map { it.substringAfterLast('/') }.toSet()
        return Page(entries, years, paths.any { it.endsWith("page/" + (number + 1)) })
    }

    suspend fun links(item: MediaItem): Pair<String, List<Link>> = withContext(Dispatchers.IO) {
        val path = item.id.removePrefix(prefix)
        require(item.id.startsWith(prefix) && slug.matches(path))
        val url = base().newBuilder().addPathSegment(path).build()
        url.toString() to parseLinks(read(url))
    }

    suspend fun resolveStreamsForItem(
        itemId: String,
        title: String = "",
        episode: Int = 1,
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val path = itemId.removePrefix(prefix)
        if (!itemId.startsWith(prefix) || !slug.matches(path)) return@withContext emptyList()
        val pageUrl = try {
            base().newBuilder().addPathSegment(path).build()
        } catch (_: Exception) {
            return@withContext emptyList()
        }
        val postDoc = try {
            read(pageUrl)
        } catch (e: Exception) {
            tracker?.recordSearchException(e)
            return@withContext emptyList()
        }
        tracker?.markContentMatched()
        val qualityLinks = parseLinks(postDoc)
        if (qualityLinks.isEmpty()) return@withContext emptyList()

        val sortedLinks = qualityLinks.sortedByDescending { link ->
            when {
                link.title.contains("1080p", true) -> 4
                link.title.contains("720p", true) -> 3
                link.title.contains("4K", true) || link.title.contains("2160p", true) -> 2
                else -> 1
            }
        }

        val resolved = coroutineScope {
            sortedLinks.take(4).map { qLink ->
                async {
                    try {
                        resolveStreamsFromGoat(qLink.url, qLink.title, title, episode).streams
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
        val unique = resolved.distinctBy { it.url }
        tracker?.recordRawStreamsFound(unique.size)
        unique
    }

    suspend fun resolveAllForLink(
        goatUrl: String,
        qualityTitle: String,
        mediaTitle: String = "",
        targetEpisode: Int = 1
    ): ResolvedStreams = withContext(Dispatchers.IO) {
        resolveStreamsFromGoat(goatUrl, qualityTitle, mediaTitle, targetEpisode)
    }

    private fun resolveStreamsFromGoat(
        goatUrl: String,
        qualityTitle: String,
        mediaTitle: String,
        targetEpisode: Int
    ): ResolvedStreams {
        val httpUrl = goatUrl.toHttpUrlOrNull() ?: return ResolvedStreams(goatUrl, emptyList(), emptyList())
        val goatDoc = read(httpUrl, referer = "https://vegamovies9.sbs/")
        val gdflixLinks = goatDoc.select("a[href]").mapNotNull { a ->
            val href = a.absUrl("href").trim()
            val text = a.text().trim()
            val lower = (href + " " + text).lowercase()
            if (href.startsWith("http") && (lower.contains("gdflix") || lower.contains("gdlink"))) {
                href to text
            } else {
                null
            }
        }.distinctBy { it.first }

        if (gdflixLinks.isEmpty()) {
            return ResolvedStreams(goatUrl, emptyList(), emptyList())
        }

        val epIndex = (targetEpisode - 1).coerceIn(0, gdflixLinks.lastIndex)
        val orderedCandidates = buildList {
            add(gdflixLinks[epIndex])
            gdflixLinks.forEachIndexed { idx, pair ->
                if (idx != epIndex && size < 2) {
                    add(pair)
                }
            }
        }

        val streams = mutableListOf<StreamSource>()
        val transferItLinks = mutableListOf<ExternalLink>()
        val qualityBucket = extractQualityBucket(qualityTitle)
        val sizeText = sizeRegex.find(qualityTitle)?.groupValues?.get(1)?.uppercase()

        for ((gdUrl, _) in orderedCandidates) {
            val (foundStreams, foundTransfers) = resolveGdFlixMirrors(
                gdflixUrl = gdUrl,
                qualityBucket = qualityBucket,
                sizeText = sizeText,
                mediaTitle = mediaTitle
            )
            streams.addAll(foundStreams)
            transferItLinks.addAll(foundTransfers)
            if (streams.isNotEmpty()) break
        }

        return ResolvedStreams(
            pageUrl = goatUrl,
            streams = streams.distinctBy { it.url },
            transferItLinks = transferItLinks.distinctBy { it.url }
        )
    }

    private fun resolveGdFlixMirrors(
        gdflixUrl: String,
        qualityBucket: String,
        sizeText: String?,
        mediaTitle: String
    ): Pair<List<StreamSource>, List<ExternalLink>> {
        val gdHttpUrl = gdflixUrl.toHttpUrlOrNull() ?: return emptyList<StreamSource>() to emptyList()
        val gdDoc = try {
            read(gdHttpUrl, referer = "https://vegamoviesgoat.com/")
        } catch (_: Exception) {
            return emptyList<StreamSource>() to emptyList()
        }
        val refererOrigin = gdDoc.location().ifBlank { gdflixUrl }
        val pageTitle = gdDoc.selectFirst("h5, h4, h3, .card-header")?.text()?.trim()?.takeIf { it.isNotBlank() }
        val displayTitle = pageTitle ?: mediaTitle.ifBlank { "VegaMovies9 Stream" }
        val resolvedSize = sizeText ?: sizeRegex.find(gdDoc.text())?.groupValues?.get(1)?.uppercase()

        val streams = mutableListOf<StreamSource>()
        val transferItLinks = mutableListOf<ExternalLink>()

        var instantDlHref: String? = null
        var pixelDrainHref: String? = null
        var mgtDirectHref: String? = null

        for (a in gdDoc.select("a[href]")) {
            val href = a.absUrl("href").trim()
            if (!href.startsWith("http")) continue
            val text = a.text().trim()
            val lowerText = text.lowercase()
            val lowerHref = href.lowercase()

            when {
                instantDlHref == null &&
                    (lowerText.contains("instant dl") || lowerText.contains("10gbps") || lowerHref.contains("instadl")) &&
                    !lowerHref.contains("/login") -> {
                    instantDlHref = href
                }
                pixelDrainHref == null &&
                    (lowerText.contains("pixeldrain") || lowerHref.contains("pixeldrain")) -> {
                    pixelDrainHref = href
                }
                mgtDirectHref == null &&
                    (lowerText.contains("direct server [mgt]") || lowerText.contains("[mgt]") || lowerHref.contains("mxgserver.workers.dev")) -> {
                    mgtDirectHref = href
                }
            }
        }

        if (!instantDlHref.isNullOrBlank()) {
            val googleDirect = resolveInstantDlToGoogleDirect(instantDlHref, refererOrigin)
            if (!googleDirect.isNullOrBlank()) {
                streams.add(
                    StreamSource(
                        url = googleDirect,
                        quality = qualityBucket,
                        category = qualityBucket,
                        format = detectFormat(googleDirect, displayTitle),
                        provider = "vegamovies9",
                        label = "G-Direct Instant",
                        title = displayTitle,
                        sizeFormatted = resolvedSize,
                        mirrorName = "Google Direct",
                        headers = mapOf("User-Agent" to userAgent),
                        isOnline = true
                    )
                )
            }
        }

        if (!pixelDrainHref.isNullOrBlank()) {
            val pdDirect = buildPixelDrainDirectUrl(pixelDrainHref)
            if (!pdDirect.isNullOrBlank()) {
                streams.add(
                    StreamSource(
                        url = pdDirect,
                        quality = qualityBucket,
                        category = qualityBucket,
                        format = detectFormat(pdDirect, displayTitle),
                        provider = "vegamovies9",
                        label = "PixelDrain",
                        title = displayTitle,
                        sizeFormatted = resolvedSize,
                        mirrorName = "PixelDrain",
                        headers = mapOf("User-Agent" to userAgent),
                        isOnline = true
                    )
                )
            }
        }

        if (!mgtDirectHref.isNullOrBlank()) {
            val transferUrl = followSingleRedirect(mgtDirectHref, refererOrigin) ?: mgtDirectHref
            if (transferUrl.contains("transfer.it", ignoreCase = true)) {
                transferItLinks.add(
                    ExternalLink(
                        label = "DIRECT SERVER [MGT] (transfer.it)",
                        url = transferUrl
                    )
                )
            } else if (transferUrl.startsWith("http")) {
                streams.add(
                    StreamSource(
                        url = transferUrl,
                        quality = qualityBucket,
                        category = qualityBucket,
                        format = detectFormat(transferUrl, displayTitle),
                        provider = "vegamovies9",
                        label = "Direct Server [MGT]",
                        title = displayTitle,
                        sizeFormatted = resolvedSize,
                        mirrorName = "MGT Direct",
                        headers = mapOf("User-Agent" to userAgent),
                        isOnline = true
                    )
                )
            }
        }

        return streams to transferItLinks
    }

    private fun resolveInstantDlToGoogleDirect(instantUrl: String, referer: String): String? {
        val location = followSingleRedirect(instantUrl, referer) ?: return null
        if (location.contains("googleusercontent.com", ignoreCase = true)) {
            return location
        }
        val nested = location.toHttpUrlOrNull()?.queryParameter("url")
            ?: run {
                val idx = location.indexOf("url=")
                if (idx >= 0) {
                    runCatching {
                        URLDecoder.decode(location.substring(idx + 4).substringBefore("&"), "UTF-8")
                    }.getOrNull()
                } else null
            }
        return nested?.takeIf { it.startsWith("http") }
    }

    private fun followSingleRedirect(url: String, referer: String): String? {
        val httpUrl = url.toHttpUrlOrNull() ?: return null
        return try {
            val req = Request.Builder()
                .url(httpUrl)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .get()
                .build()
            noRedirectHttp.newCall(req).execute().use { resp ->
                if (resp.code in 300..399) {
                    resp.header("Location")?.trim()?.takeIf { it.startsWith("http") }
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildPixelDrainDirectUrl(pixelDrainUrl: String): String? {
        val parsed = pixelDrainUrl.toHttpUrlOrNull() ?: return null
        val match = pixelDrainIdRegex.find(parsed.encodedPath) ?: return null
        val id = match.groupValues[1]
        if (id.isBlank()) return null
        val host = if (parsed.host.contains("pixeldrain", ignoreCase = true)) parsed.host else "pixeldrain.dev"
        return "https://$host/api/file/$id?download"
    }

    private fun extractQualityBucket(raw: String): String {
        return when {
            raw.contains("2160p", true) || raw.contains("4k", true) -> "4K"
            raw.contains("1080p", true) -> "1080p"
            raw.contains("720p", true) -> "720p"
            raw.contains("480p", true) -> "480p"
            raw.contains("360p", true) -> "360p"
            else -> "HD"
        }
    }

    private fun detectFormat(url: String, title: String): String {
        val combined = (url.substringBefore("?") + " " + title).lowercase()
        return when {
            combined.contains(".m3u8") -> "HLS"
            combined.contains(".mp4") -> "MP4"
            combined.contains(".webm") -> "WEBM"
            else -> "MKV"
        }
    }

    internal fun parseLinks(doc: Document): List<Link> {
        var heading = ""
        return doc.select("h2,h3,h4,h5,h6,a[href]").mapNotNull { element ->
            if (element.tagName() != "a") {
                heading = element.text().takeIf { quality.containsMatchIn(it) }.orEmpty()
                return@mapNotNull null
            }
            val url = element.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            if (!url.isHttps || url.host != "vegamoviesgoat.com" || heading.isBlank()) return@mapNotNull null
            Link(heading, element.text().trim(' ', '⚡', '\uFE0F'), url.toString())
        }.distinctBy { it.url }
    }
}
