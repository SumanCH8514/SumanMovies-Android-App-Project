package com.sumanonline.sumanmovies.data.remote.xanime

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class XanimeFilterChip(
    val label: String,
    val value: String
)

data class XanimeEpisode(
    val number: Int,
    val title: String,
    val url: String
)

class XanimeMobileClient(
    sharedClient: OkHttpClient? = null
) {
    private val client: OkHttpClient = sharedClient ?: OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("Xanime").trimEnd('/')

    private suspend fun ensureBaseUrl(): String {
        val current = baseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return baseUrl
    }

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private fun absoluteUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$baseUrl$trimmed"
            else -> "$baseUrl/$trimmed"
        }
    }

    private fun buildSearchUrl(
        query: String = "",
        page: Int = 1,
        genre: String = "",
        status: String = "",
        year: String = "",
        sortBy: String = "field_update",
        includeNsfw: Boolean = false
    ): String {
        val params = mutableListOf<String>()
        if (query.isNotBlank()) {
            params.add("word=${URLEncoder.encode(query.trim(), "UTF-8")}")
        }
        if (genre.isNotBlank() && genre != "all") {
            params.add("genres=${URLEncoder.encode(genre.trim().lowercase(), "UTF-8")}")
        }
        if (status.isNotBlank() && status != "all") {
            params.add("status=${URLEncoder.encode(status.trim(), "UTF-8")}")
        }
        if (year.isNotBlank() && year != "all") {
            params.add("year=${URLEncoder.encode(year.trim(), "UTF-8")}")
        }
        if (sortBy.isNotBlank() && sortBy != "all") {
            params.add("sortby=${URLEncoder.encode(sortBy.trim(), "UTF-8")}")
        }
        if (includeNsfw) {
            params.add("nsfw=1")
        }
        params.add("page=${page.coerceAtLeast(1)}")
        return "$baseUrl/search?${params.joinToString("&")}"
    }

    suspend fun browseCatalog(
        page: Int = 1,
        genre: String = "",
        status: String = "",
        year: String = "",
        sortBy: String = "field_update",
        includeNsfw: Boolean = false,
        query: String = ""
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val resolvedBase = ensureBaseUrl()
        if (resolvedBase.isBlank()) return@withContext emptyList()
        val url = buildSearchUrl(
            query = query,
            page = page,
            genre = genre,
            status = status,
            year = year,
            sortBy = sortBy,
            includeNsfw = includeNsfw
        )
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", "$resolvedBase/")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val html = resp.body?.string() ?: return@withContext emptyList()
                parseCatalogCards(html)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun searchAnime(
        query: String,
        page: Int = 1,
        includeNsfw: Boolean = false
    ): List<MediaItem> = browseCatalog(
        page = page,
        query = query,
        sortBy = "field_popularity",
        includeNsfw = includeNsfw
    )

    private fun parseCatalogCards(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val seenIds = mutableSetOf<String>()
        val cardRegex = Regex(
            """<a[^>]+href=["'](/title/(\d+)(?:-[^"'/?#]+)?)["'][^>]*>([\s\S]{0,4000}?)</a>""",
            RegexOption.IGNORE_CASE
        )
        val imgRegex = Regex(
            """<img[^>]+src=["']([^"']*/media/ac(?:ov|v)/[^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val altRegex = Regex(
            """<img[^>]+alt=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val titleAttrRegex = Regex(
            """<img[^>]+title=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )

        for (match in cardRegex.findAll(html)) {
            val path = match.groupValues[1]
            val numericId = match.groupValues[2]
            val inner = match.groupValues[3]
            val posterRaw = imgRegex.find(inner)?.groupValues?.get(1) ?: continue
            if (!seenIds.add(numericId)) continue
            val rawTitle = altRegex.find(inner)?.groupValues?.get(1)
                ?: titleAttrRegex.find(inner)?.groupValues?.get(1)
                ?: path.substringAfter("$numericId-", "").replace('-', ' ').trim()
            val cleanTitle = decodeHtml(rawTitle).trim()
            if (cleanTitle.isBlank()) continue
            val slugPart = path.removePrefix("/title/")
            items.add(
                MediaItem(
                    id = "xanime:$slugPart",
                    title = cleanTitle,
                    mediaType = MediaType.SERIES,
                    posterUrl = absoluteUrl(posterRaw),
                    provider = "xanime"
                )
            )
        }
        return items
    }

    suspend fun getEpisodes(idOrUrl: String): List<XanimeEpisode> = withContext(Dispatchers.IO) {
        val resolvedBase = ensureBaseUrl()
        if (resolvedBase.isBlank()) return@withContext emptyList()
        val seriesUrl = resolveSeriesUrl(idOrUrl) ?: return@withContext emptyList()
        val numericId = Regex("""/title/(\d+)""").find(seriesUrl)?.groupValues?.get(1) ?: return@withContext emptyList()
        try {
            val req = Request.Builder()
                .url(seriesUrl)
                .header("User-Agent", userAgent)
                .header("Referer", "$resolvedBase/")
                .build()
            val html = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                resp.body?.string() ?: return@withContext emptyList()
            }
            parseEpisodes(html, numericId)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseEpisodes(html: String, numericId: String): List<XanimeEpisode> {
        val epRegex = Regex(
            """href=["'](/title/$numericId/\d+-episode-(\d+)(?:/\d+)?)["']""",
            RegexOption.IGNORE_CASE
        )
        val seen = linkedMapOf<Int, XanimeEpisode>()
        for (match in epRegex.findAll(html)) {
            val path = match.groupValues[1]
            val number = match.groupValues[2].toIntOrNull() ?: continue
            if (!seen.containsKey(number)) {
                seen[number] = XanimeEpisode(
                    number = number,
                    title = "Episode $number",
                    url = absoluteUrl(path)
                )
            }
        }
        return seen.values.sortedBy { it.number }
    }

    private fun resolveSeriesUrl(idOrUrl: String): String? {
        val clean = idOrUrl.trim()
        return when {
            clean.isBlank() -> null
            clean.startsWith("http://", ignoreCase = true) ||
                clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("xanime:", ignoreCase = true) -> {
                val rest = clean.substringAfter(':').trimStart('/')
                if (rest.startsWith("title/")) "$baseUrl/$rest" else "$baseUrl/title/$rest"
            }
            clean.startsWith("/") -> "$baseUrl$clean"
            else -> "$baseUrl/title/$clean"
        }
    }

    suspend fun getStreams(
        idOrUrl: String,
        episodeNumber: Int = 1,
        titleHint: String? = null,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = getStreamsAndSubtitles(
        idOrUrl = idOrUrl,
        episodeNumber = episodeNumber,
        titleHint = titleHint,
        probeTracker = probeTracker
    ).first

    suspend fun getStreamsAndSubtitles(
        idOrUrl: String,
        episodeNumber: Int = 1,
        titleHint: String? = null,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        val resolvedBase = ensureBaseUrl()
        if (resolvedBase.isBlank()) return@withContext emptyList<StreamSource>() to emptyList()
        try {
            var episodeUrl: String? = null
            val trimmed = idOrUrl.trim()

            if (trimmed.contains("-episode-", ignoreCase = true)) {
                episodeUrl = resolveSeriesUrl(trimmed)
            } else if (trimmed.startsWith("xanime:", ignoreCase = true) || trimmed.contains("/title/", ignoreCase = true)) {
                val episodes = getEpisodes(trimmed)
                episodeUrl = episodes.firstOrNull { it.number == episodeNumber }?.url
                    ?: if (episodeNumber <= 1) episodes.firstOrNull()?.url else null
            }

            if (episodeUrl.isNullOrBlank() && !titleHint.isNullOrBlank()) {
                val candidates = searchAnime(titleHint, page = 1, includeNsfw = true)
                val best = pickBestTitleMatch(candidates, titleHint)
                if (best != null) {
                    val episodes = getEpisodes(best.id)
                    episodeUrl = episodes.firstOrNull { it.number == episodeNumber }?.url
                        ?: if (episodeNumber <= 1) episodes.firstOrNull()?.url else null
                }
            }

            if (episodeUrl.isNullOrBlank()) return@withContext emptyList<StreamSource>() to emptyList()

            val epReq = Request.Builder()
                .url(episodeUrl)
                .header("User-Agent", userAgent)
                .header("Referer", "$resolvedBase/")
                .build()

            val epHtml = client.newCall(epReq).execute().use { resp ->
                val body = resp.body?.string()
                probeTracker?.recordStreamResponse(resp.code, body, baseUrl)
                if (resp.isSuccessful && body != null) body else ""
            }
            if (epHtml.isBlank()) return@withContext emptyList<StreamSource>() to emptyList()

            val masterEntries = extractMasterPlaylistEntries(epHtml)
            if (masterEntries.isEmpty()) return@withContext emptyList<StreamSource>() to emptyList()

            val subtitles = extractSubtitles(epHtml)

            val playbackHeaders = mapOf(
                "User-Agent" to userAgent,
                "Referer" to "$baseUrl/",
                "Origin" to baseUrl
            )

            val streams = mutableListOf<StreamSource>()
            masterEntries.forEachIndexed { idx, (masterUrl, audioLabel) ->
                val variants = parseMasterVariants(masterUrl, playbackHeaders)
                val serverNumber = idx + 1
                if (variants.isEmpty()) {
                    streams.add(
                        StreamSource(
                            quality = "1080p",
                            category = "1080p",
                            format = "HLS",
                            url = masterUrl,
                            headers = playbackHeaders,
                            directFile = false,
                            label = "Xanime Server $serverNumber ($audioLabel · Auto HLS)",
                            title = "Xanime Server $serverNumber ($audioLabel · Auto HLS)",
                            mirrorName = "Xanime",
                            audioLangs = audioLabel,
                            provider = "xanime",
                            isStreamable = true
                        )
                    )
                } else {
                    for ((label, meta) in variants) {
                        val (height, bitrate) = meta
                        val headers = playbackHeaders.toMutableMap().apply {
                            put("__hls_variant_height", height.toString())
                            if (bitrate > 0) put("__hls_variant_bitrate", bitrate.toString())
                        }
                        streams.add(
                            StreamSource(
                                quality = label,
                                category = label,
                                format = "HLS",
                                url = masterUrl,
                                headers = headers,
                                directFile = false,
                                codec = "H264",
                                label = "Xanime Server $serverNumber ($audioLabel · $label HLS)",
                                title = "Xanime Server $serverNumber ($audioLabel · $label HLS)",
                                mirrorName = "Xanime",
                                audioLangs = audioLabel,
                                provider = "xanime",
                                isStreamable = true
                            )
                        )
                    }
                }
            }

            val ordered = streams.sortedWith(
                compareByDescending<StreamSource> { qualityRank(it.quality) }
                    .thenBy { it.label }
            )
            if (ordered.isNotEmpty()) {
                probeTracker?.recordRawStreamsFound(ordered.size)
            }
            ordered to subtitles
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            emptyList<StreamSource>() to emptyList()
        }
    }

    private fun extractSubtitles(html: String): List<SubtitleTrack> {
        val patternFull = Regex(
            "\"([^\"]{1,60})\",\"(?:captions|subtitles)\",(?:true|false),\"[^\"]*\\.vtt\",\"(https?://[^\"]+\\.vtt[^\"]*)\"",
            RegexOption.IGNORE_CASE
        )
        val patternCompact = Regex(
            "\"([^\"]{1,60})\",\"[^\"]*\\.vtt\",\"(https?://[^\"]+\\.vtt[^\"]*)\"",
            RegexOption.IGNORE_CASE
        )
        val seenUrls = mutableSetOf<String>()
        val seenLabels = mutableSetOf<String>()
        val tracks = mutableListOf<SubtitleTrack>()

        fun addTrack(rawLabel: String, rawUrl: String) {
            val url = decodeHtml(rawUrl).trim()
            if (!url.startsWith("http") || !seenUrls.add(url)) return
            val label = decodeHtml(rawLabel).trim().ifBlank { return }
            if (label.contains(".vtt", ignoreCase = true) || label.startsWith("http", ignoreCase = true)) return
            if (label.equals("captions", ignoreCase = true) || label.equals("subtitles", ignoreCase = true)) return
            val normalizedKey = label.lowercase()
            if (!seenLabels.add(normalizedKey)) return
            val lang = inferLanguageCode(label)
            val id = "xanime_sub_${tracks.size}_${lang}"
            tracks.add(
                SubtitleTrack(
                    id = id,
                    language = lang,
                    label = label,
                    url = url,
                    format = "vtt"
                )
            )
        }

        for (match in patternFull.findAll(html)) {
            addTrack(match.groupValues[1], match.groupValues[2])
        }
        for (match in patternCompact.findAll(html)) {
            addTrack(match.groupValues[1], match.groupValues[2])
        }

        return tracks.sortedBy { track ->
            val lower = track.label.lowercase()
            when {
                lower == "english" -> 0
                lower.startsWith("english") && !lower.contains("forced") && !lower.contains("sdh") -> 1
                lower.startsWith("english") && lower.contains("sdh") -> 2
                lower.startsWith("english") && lower.contains("forced") -> 3
                else -> 4
            }
        }
    }

    private fun inferLanguageCode(label: String): String {
        val lower = label.lowercase()
        return when {
            lower.startsWith("english") -> "en"
            lower.startsWith("arabic") -> "ar"
            lower.startsWith("german") -> "de"
            lower.startsWith("spanish") -> "es"
            lower.startsWith("french") -> "fr"
            lower.startsWith("indonesian") -> "id"
            lower.startsWith("italian") -> "it"
            lower.startsWith("malay") -> "ms"
            lower.startsWith("polish") -> "pl"
            lower.startsWith("portuguese") -> "pt"
            lower.startsWith("russian") -> "ru"
            lower.startsWith("thai") -> "th"
            lower.startsWith("vietnamese") -> "vi"
            lower.startsWith("japanese") -> "ja"
            lower.startsWith("korean") -> "ko"
            lower.startsWith("chinese") -> "zh"
            lower.startsWith("hindi") -> "hi"
            lower.startsWith("turkish") -> "tr"
            else -> lower.take(2).ifBlank { "en" }
        }
    }

    private fun extractMasterPlaylistEntries(html: String): List<Pair<String, String>> {
        val m3u8Regex = Regex(
            """https?://[^"'\s<>\\]+a-master\.m3u8[^"'\s<>\\]*""",
            RegexOption.IGNORE_CASE
        )
        val fallbackRegex = Regex(
            """https?://[^"'\s<>\\]+\.m3u8\?[^"'\s<>\\]*""",
            RegexOption.IGNORE_CASE
        )
        val matches = m3u8Regex.findAll(html).toList().ifEmpty {
            fallbackRegex.findAll(html).toList()
        }
        val dubRegex = Regex("""["']dub["']""", RegexOption.IGNORE_CASE)
        val subRegex = Regex("""["']sub["']""", RegexOption.IGNORE_CASE)
        val seen = linkedMapOf<String, String>()
        for (match in matches) {
            val url = decodeHtml(match.value)
            if (seen.containsKey(url)) continue
            val beforeStart = (match.range.first - 140).coerceAtLeast(0)
            val before = html.substring(beforeStart, match.range.first)
            val lastDub = dubRegex.findAll(before).lastOrNull()?.range?.first ?: -1
            val lastSub = subRegex.findAll(before).lastOrNull()?.range?.first ?: -1
            val afterEnd = (match.range.last + 400).coerceAtMost(html.length)
            val after = html.substring(match.range.last, afterEnd)
            val audioLabel = when {
                lastDub > lastSub -> "English Dub"
                lastSub > lastDub -> "Japanese Sub"
                after.contains("Forced_eng", ignoreCase = true) -> "English Dub"
                else -> "Japanese Sub"
            }
            seen[url] = audioLabel
        }
        return seen.entries.map { it.key to it.value }
    }

    private fun parseMasterVariants(
        masterUrl: String,
        headers: Map<String, String>
    ): List<Pair<String, Pair<Int, Int>>> {
        return try {
            val reqBuilder = Request.Builder().url(masterUrl)
            for ((k, v) in headers) {
                reqBuilder.header(k, v)
            }
            val manifest = client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                if (!body.contains("#EXTM3U")) return emptyList()
                body
            }
            val streamRegex = Regex("""#EXT-X-STREAM-INF:([^\r\n]+)""", RegexOption.IGNORE_CASE)
            val resRegex = Regex("""RESOLUTION=(\d+)x(\d+)""", RegexOption.IGNORE_CASE)
            val bwRegex = Regex("""BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE)
            val map = linkedMapOf<String, Pair<Int, Int>>()
            for (m in streamRegex.findAll(manifest)) {
                val attrs = m.groupValues[1]
                val height = resRegex.find(attrs)?.groupValues?.get(2)?.toIntOrNull() ?: continue
                val bitrate = bwRegex.find(attrs)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val label = when {
                    height >= 1000 -> "1080p"
                    height >= 700 -> "720p"
                    height >= 460 -> "480p"
                    else -> "360p"
                }
                val prev = map[label]
                if (prev == null || bitrate > prev.second) {
                    map[label] = height to bitrate
                }
            }
            listOf("1080p", "720p", "480p", "360p")
                .mapNotNull { label -> map[label]?.let { label to it } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun pickBestTitleMatch(candidates: List<MediaItem>, targetTitle: String): MediaItem? {
        if (candidates.isEmpty()) return null
        val normTarget = normalizeTitle(targetTitle)
        if (normTarget.isBlank()) return candidates.firstOrNull()
        val targetTokens = normTarget.split(' ').filter { it.length > 1 }.toSet()
        return candidates.maxByOrNull { item ->
            val normCand = normalizeTitle(item.title)
            when {
                normCand == normTarget -> 1000
                normCand.contains(normTarget) || normTarget.contains(normCand) -> 500 - kotlin.math.abs(normCand.length - normTarget.length)
                else -> {
                    val candTokens = normCand.split(' ').filter { it.length > 1 }.toSet()
                    if (candTokens.isEmpty() || targetTokens.isEmpty()) 0
                    else candTokens.intersect(targetTokens).size * 10 - kotlin.math.abs(candTokens.size - targetTokens.size)
                }
            }
        }
    }

    private fun normalizeTitle(value: String): String {
        return value.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun qualityRank(quality: String): Int {
        val q = quality.lowercase()
        return when {
            q.contains("2160") || q.contains("4k") -> 2160
            q.contains("1440") -> 1440
            q.contains("1080") -> 1080
            q.contains("720") -> 720
            q.contains("480") -> 480
            q.contains("360") -> 360
            else -> 0
        }
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }

    companion object {
        val SORTS = listOf(
            XanimeFilterChip("Latest", "field_update"),
            XanimeFilterChip("Popular", "field_popularity"),
            XanimeFilterChip("Top Rated", "field_score")
        )

        val STATUSES = listOf(
            XanimeFilterChip("All", "all"),
            XanimeFilterChip("Airing", "currently_airing"),
            XanimeFilterChip("Completed", "finished_airing"),
            XanimeFilterChip("Upcoming", "not_yet_aired")
        )

        val GENRES = listOf(
            XanimeFilterChip("All", "all"),
            XanimeFilterChip("Action", "action"),
            XanimeFilterChip("Adventure", "adventure"),
            XanimeFilterChip("Comedy", "comedy"),
            XanimeFilterChip("Drama", "drama"),
            XanimeFilterChip("Fantasy", "fantasy"),
            XanimeFilterChip("Romance", "romance"),
            XanimeFilterChip("Sci-Fi", "sci-fi"),
            XanimeFilterChip("Horror", "horror"),
            XanimeFilterChip("Mystery", "mystery"),
            XanimeFilterChip("Psychological", "psychological"),
            XanimeFilterChip("Slice of Life", "slice-of-life"),
            XanimeFilterChip("Sports", "sports"),
            XanimeFilterChip("Supernatural", "supernatural"),
            XanimeFilterChip("Thriller", "thriller"),
            XanimeFilterChip("Mecha", "mecha"),
            XanimeFilterChip("Music", "music")
        )

        val ADULT_GENRES = listOf(
            XanimeFilterChip("Ecchi (18+)", "ecchi")
        )

        val YEARS: List<XanimeFilterChip> = buildList {
            add(XanimeFilterChip("All", "all"))
            for (y in 2026 downTo 2000) {
                add(XanimeFilterChip(y.toString(), y.toString()))
            }
        }
    }
}
