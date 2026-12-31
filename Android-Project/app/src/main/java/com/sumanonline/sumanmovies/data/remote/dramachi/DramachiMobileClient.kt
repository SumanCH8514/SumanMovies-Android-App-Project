package com.sumanonline.sumanmovies.data.remote.dramachi

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.models.cleanMediaFileName
import com.sumanonline.sumanmovies.data.models.deduplicateStreams
import com.sumanonline.sumanmovies.data.models.extractMediaFileNameFromUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class DramachiMobileClient(
    private val configuredBaseUrl: String? = null,
    private val imageCdnBase: String = "https://static.nodeobjects.com/thumbnail/"
) {
    private val baseUrl: String
        get() = configuredBaseUrl?.takeIf { it.isNotBlank() }
            ?: ProviderDomainManager.getBaseUrl("Dramachi")
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private fun normalizedBaseUrl(): String =
        com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl(
            "Dramachi",
            baseUrl,
            keepTrailingSlash = true
        )

    private fun executeGet(url: String): Pair<Int, String?> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, text/plain, */*")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = if (resp.isSuccessful) resp.body?.string() else null
            return resp.code to body
        }
    }

    suspend fun search(
        query: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        try {
            val encodedQ = URLEncoder.encode(trimmed, "UTF-8")
            val url = "${normalizedBaseUrl()}?interface=search&q=$encodedQ&filter=all&page=1"
            val (code, body) = executeGet(url)
            probeTracker?.recordSearchResponse(code)
            if (body.isNullOrBlank()) return@withContext emptyList()

            val root = JsonParser.parseString(body).asJsonObject
            val dataArr = root.getAsJsonArray("data") ?: return@withContext emptyList()
            parseDataArray(dataArr)
        } catch (e: Exception) {
            probeTracker?.recordSearchException(e)
            emptyList()
        }
    }

    fun getGenres(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("K-Drama", "korean"),
        ProviderCatalogGenre("C-Drama", "chinese"),
        ProviderCatalogGenre("Drama", "drama"),
        ProviderCatalogGenre("TV Series", "tv series"),
        ProviderCatalogGenre("Movies", "movies"),
        ProviderCatalogGenre("Hollywood", "hollywood"),
        ProviderCatalogGenre("Action", "action"),
        ProviderCatalogGenre("Romance", "romance"),
        ProviderCatalogGenre("Thriller", "thriller"),
        ProviderCatalogGenre("Comedy", "comedy"),
        ProviderCatalogGenre("Horror", "horror")
    )

    suspend fun getCatalog(
        contentFilter: String = "all",
        genreFilter: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        try {
            val safePage = page.coerceAtLeast(1)
            val normalizedFilter = contentFilter.trim().lowercase().replace("-", "")
            val searchQuery = when {
                !genreFilter.isNullOrBlank() -> genreFilter.trim()
                normalizedFilter == "kdrama" -> "korean"
                normalizedFilter == "cdrama" -> "chinese"
                normalizedFilter == "drama" -> "drama"
                normalizedFilter == "series" -> "tv series"
                normalizedFilter == "movies" -> "movies"
                normalizedFilter == "hollywood" -> "hollywood"
                normalizedFilter == "bollywood" -> "bollywood"
                else -> ""
            }
            val encodedQ = URLEncoder.encode(searchQuery, "UTF-8")
            val collected = mutableListOf<MediaItem>()
            var lastRawCount = 0
            val maxScanPages = if (normalizedFilter == "all" && genreFilter.isNullOrBlank()) 1 else 3

            for (offset in 0 until maxScanPages) {
                val targetPage = (safePage - 1) * maxScanPages + 1 + offset
                val url = "${normalizedBaseUrl()}?interface=search&q=$encodedQ&filter=all&page=$targetPage"
                val (_, body) = executeGet(url)
                if (body.isNullOrBlank()) break
                val root = JsonParser.parseString(body).asJsonObject
                val dataArr = root.getAsJsonArray("data") ?: break
                lastRawCount = dataArr.size()
                if (lastRawCount == 0) break

                val parsed = parseDataArray(dataArr, normalizedFilter, genreFilter)
                collected.addAll(parsed)
                if (collected.size >= 18) break
            }

            val deduped = collected.distinctBy { it.id }
            val hasMore = lastRawCount >= 15
            Pair(deduped, hasMore)
        } catch (_: Exception) {
            Pair(emptyList(), false)
        }
    }

    private fun parseDataArray(
        dataArr: JsonArray,
        contentFilter: String = "all",
        genreFilter: String? = null
    ): List<MediaItem> {
        val results = mutableListOf<MediaItem>()
        for (el in dataArr) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            if (id.isBlank()) continue
            val title = obj.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                .ifBlank { "Unknown" }
            val content = obj.get("content")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
            val category = obj.get("category")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()

            val normalizedTab = contentFilter.trim().lowercase().replace("-", "")
            val matchesTab = when (normalizedTab) {
                "movies" -> content == "movie" || content == "movies"
                "series" -> content == "series" || content == "tv series" || content.contains("series") || content.contains("drama") || category.contains("series")
                "drama" -> content.contains("drama") || category.contains("drama") || category.contains("k drama") || category.contains("c drama")
                "kdrama" -> category.contains("k drama") || category.contains("korean") || title.contains("korean", ignoreCase = true) || title.contains("kdrama", ignoreCase = true)
                "cdrama" -> category.contains("c drama") || category.contains("chinese") || title.contains("chinese", ignoreCase = true) || title.contains("cdrama", ignoreCase = true)
                "hollywood" -> category.contains("hollywood")
                "bollywood" -> category.contains("bollywood")
                else -> true
            }
            if (!matchesTab) continue

            if (!genreFilter.isNullOrBlank()) {
                val g = genreFilter.trim().lowercase()
                val matchesGenre = category.contains(g) || content.contains(g) || title.lowercase().contains(g)
                if (!matchesGenre) continue
            }

            val mediaType = when {
                content == "movie" || content == "movies" -> MediaType.MOVIE
                content.contains("drama") || category.contains("drama") -> MediaType.DRAMA
                else -> MediaType.SERIES
            }
            val year = obj.get("year")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() && it != "null" }
            val thumb = obj.get("thumb")?.takeIf { !it.isJsonNull }?.asString?.trim()
                ?: obj.get("poster")?.takeIf { !it.isJsonNull }?.asString?.trim()
                ?: ""
            val posterUrl = when {
                thumb.startsWith("http://") || thumb.startsWith("https://") -> thumb
                thumb.isNotBlank() -> "$imageCdnBase${thumb.trimStart('/')}"
                else -> null
            }

            results.add(
                MediaItem(
                    id = "dramachi:$id",
                    title = title,
                    mediaType = mediaType,
                    year = year,
                    posterUrl = posterUrl,
                    genres = listOfNotNull(category.takeIf { it.isNotBlank() }),
                    provider = "dramachi"
                )
            )
        }
        return results
    }

    suspend fun resolveStreams(
        titleId: String,
        season: Int = 1,
        episode: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        val cleanId = titleId.removePrefix("dramachi:").trim()
        if (cleanId.isBlank()) return@withContext Pair(emptyList(), emptyList())

        try {
            val encodedId = URLEncoder.encode(cleanId, "UTF-8")
            val titleUrl = "${normalizedBaseUrl()}?interface=title_v2&id=$encodedId"
            val (titleCode, titleBody) = executeGet(titleUrl)
            if (titleBody.isNullOrBlank()) {
                probeTracker?.recordStreamResponse(titleCode)
                return@withContext Pair(emptyList(), emptyList())
            }

            val titleRoot = JsonParser.parseString(titleBody).asJsonObject
            val albumArr = titleRoot.getAsJsonArray("album")
            val albumObj = if (albumArr != null && albumArr.size() > 0) albumArr[0].asJsonObject else titleRoot
            val content = albumObj.get("content")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
            val category = albumObj.get("category")?.takeIf { !it.isJsonNull }?.asString?.lowercase().orEmpty()
            val seasonsObj = titleRoot.getAsJsonObject("seasons")

            val isMovie = season <= 0 || ((content == "movie" || content == "movies") && !category.contains("series") && (seasonsObj == null || (seasonsObj.size() <= 1 && seasonsObj.keySet().none { parseSeasonNumber(it) != null })))

            val seasonVersions = selectSeasonVersions(seasonsObj, if (isMovie) 0 else season)
            if (seasonVersions.isEmpty()) {
                probeTracker?.recordStreamResponse(200)
                return@withContext Pair(emptyList(), emptyList())
            }

            val allMatchedItems = coroutineScope {
                seasonVersions.map { (ripKey, versionAudioLabel) ->
                    async {
                        val encodedSeason = URLEncoder.encode(ripKey, "UTF-8")
                        val eplistUrl = "${normalizedBaseUrl()}?interface=eplist&season=$encodedSeason&id=$encodedId"
                        val (epCode, epBody) = executeGet(eplistUrl)
                        probeTracker?.recordStreamResponse(epCode)
                        if (epBody.isNullOrBlank()) return@async emptyList<MatchedEpisodeEntry>()

                        val epRoot = JsonParser.parseString(epBody).asJsonObject
                        val epArr = epRoot.getAsJsonArray("episode_list") ?: return@async emptyList<MatchedEpisodeEntry>()
                        val entries = mutableListOf<JsonObject>()
                        for (el in epArr) {
                            if (el.isJsonObject) entries.add(el.asJsonObject)
                        }
                        if (entries.isEmpty()) return@async emptyList<MatchedEpisodeEntry>()

                        val matchedObjects = if (isMovie) {
                            entries
                        } else {
                            matchEpisodeEntries(entries, season, episode)
                        }

                        matchedObjects.mapNotNull { epObj ->
                            val fid = epObj.get("fid")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                            val disk = epObj.get("disk")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                            if (fid.isBlank() || disk.isBlank()) return@mapNotNull null
                            val quality = epObj.get("quality")?.takeIf { !it.isJsonNull }?.asString?.trim()?.ifBlank { null } ?: "720p"
                            val size = epObj.get("size")?.takeIf { !it.isJsonNull }?.asString?.trim()?.ifBlank { null }
                            val fTitle = epObj.get("f_title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                            MatchedEpisodeEntry(
                                fid = fid,
                                disk = disk,
                                quality = quality,
                                size = size,
                                fTitle = fTitle,
                                audioLang = versionAudioLabel
                            )
                        }
                    }
                }.awaitAll().flatten()
            }

            if (allMatchedItems.isEmpty()) {
                return@withContext Pair(emptyList(), emptyList())
            }

            val resolvedStreams = coroutineScope {
                allMatchedItems.map { item ->
                    async {
                        resolveFileStream(item)
                    }
                }.awaitAll().filterNotNull()
            }.deduplicateStreams().sortedWith(
                compareByDescending<StreamSource> { qualityScore(it.quality) }
                    .thenBy { if (it.audioLangs.isNullOrBlank()) 0 else 1 }
            )

            if (resolvedStreams.isNotEmpty()) {
                probeTracker?.recordRawStreamsFound(resolvedStreams.size)
            }
            Pair(resolvedStreams, emptyList())
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            Pair(emptyList(), emptyList())
        }
    }

    private fun resolveFileStream(item: MatchedEpisodeEntry): StreamSource? {
        return try {
            val encodedFid = URLEncoder.encode(item.fid, "UTF-8")
            val encodedDisk = URLEncoder.encode(item.disk, "UTF-8")
            val url = "${normalizedBaseUrl()}?interface=getFile&fid=$encodedFid&findex=$encodedDisk"
            val (_, body) = executeGet(url)
            if (body.isNullOrBlank()) return null

            val root = JsonParser.parseString(body).asJsonObject
            val hostInfo = root.getAsJsonObject("hostInfo") ?: root.getAsJsonObject("host_info")
            val fileArr = root.getAsJsonArray("fileInfo") ?: root.getAsJsonArray("file_info")
            val fileInfo = if (fileArr != null && fileArr.size() > 0) fileArr[0].asJsonObject else null

            val rawHost = hostInfo?.get("host")?.takeIf { !it.isJsonNull }?.asString?.trim()?.trimEnd('/') ?: return null
            val rawPath = fileInfo?.get("url")?.takeIf { !it.isJsonNull }?.asString?.trim()?.trimStart('/') ?: return null
            if (rawHost.isBlank() || rawPath.isBlank()) return null

            val streamUrl = if (rawHost.startsWith("http://") || rawHost.startsWith("https://")) {
                "$rawHost/cdn/$rawPath"
            } else {
                "https://$rawHost/cdn/$rawPath"
            }

            val rawFilename = fileInfo.get("filename")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: extractMediaFileNameFromUrl(streamUrl)
                ?: item.fTitle.takeIf { it.isNotBlank() }
                ?: "${item.fid}.mkv"
            val cleanFileName = cleanMediaFileName(rawFilename)

            val rawExt = fileInfo.get("ext")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanFileName.substringAfterLast('.', "mkv")
            val format = rawExt.uppercase()

            val sizeFormatted = fileInfo.get("size")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: item.size

            val quality = item.quality.ifBlank {
                when {
                    cleanFileName.contains("2160", ignoreCase = true) || cleanFileName.contains("4k", ignoreCase = true) -> "4K"
                    cleanFileName.contains("1080", ignoreCase = true) -> "1080p"
                    cleanFileName.contains("720", ignoreCase = true) -> "720p"
                    cleanFileName.contains("540", ignoreCase = true) -> "540p"
                    cleanFileName.contains("480", ignoreCase = true) -> "480p"
                    cleanFileName.contains("360", ignoreCase = true) -> "360p"
                    else -> "720p"
                }
            }

            StreamSource(
                quality = quality,
                format = format,
                url = streamUrl,
                headers = emptyMap(),
                directFile = true,
                label = cleanFileName,
                provider = "dramachi",
                audioLangs = item.audioLang,
                sizeFormatted = sizeFormatted,
                title = cleanFileName
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseSeasonNumber(raw: String): Int? {
        val m1 = Regex("""(?i)(?:season|s)\s*0*(\d+)""").find(raw)
        if (m1 != null) return m1.groupValues[1].toIntOrNull()
        val m2 = Regex("""^\s*0*(\d+)\s*$""").find(raw)
        if (m2 != null) return m2.groupValues[1].toIntOrNull()
        return null
    }

    private fun selectSeasonVersions(
        seasonsObj: JsonObject?,
        requestedSeason: Int
    ): List<Pair<String, String?>> {
        if (seasonsObj == null || seasonsObj.size() == 0) {
            return if (requestedSeason <= 1) listOf("hd Rip" to null) else emptyList()
        }

        val entries = seasonsObj.entrySet().map { (key, value) ->
            val obj = if (value.isJsonObject) value.asJsonObject else null
            val seasonName = obj?.get("season_name")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val num = parseSeasonNumber(key) ?: parseSeasonNumber(seasonName)
            Triple(key, obj, num)
        }

        val selectedEntry = if (requestedSeason <= 0) {
            entries.firstOrNull { it.first.equals("hd Rip", ignoreCase = true) }
                ?: entries.firstOrNull()
        } else {
            val numericEntries = entries.filter { it.third != null }
            if (numericEntries.isNotEmpty()) {
                numericEntries.firstOrNull { it.third == requestedSeason }
            } else if (requestedSeason == 1) {
                entries.firstOrNull()
            } else {
                null
            }
        } ?: return emptyList()

        val (seasonKey, seasonJson, _) = selectedEntry
        val versionsArr = seasonJson?.getAsJsonArray("versions")
        if (versionsArr == null || versionsArr.size() == 0) {
            return listOf(seasonKey to null)
        }

        val hasMultipleVersions = versionsArr.size() > 1
        val versionPairs = mutableListOf<Pair<String, String?>>()
        for (el in versionsArr) {
            if (!el.isJsonObject) continue
            val vObj = el.asJsonObject
            val rip = vObj.get("rip")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() } ?: seasonKey
            val vName = vObj.get("version_name")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() }
            val audioLabel = if (hasMultipleVersions && vName != null) vName else null
            if (versionPairs.none { it.first.equals(rip, ignoreCase = true) }) {
                versionPairs.add(rip to audioLabel)
            }
        }
        return versionPairs.take(3).ifEmpty { listOf(seasonKey to null) }
    }

    private fun parseEpisodeFromTitle(fTitle: String): Pair<Int?, Int?> {
        val seMatch = Regex("""(?i)S0*(\d+)\s*E0*(\d+)(?!\d)""").find(fTitle)
        if (seMatch != null) {
            return seMatch.groupValues[1].toIntOrNull() to seMatch.groupValues[2].toIntOrNull()
        }
        val epMatch = Regex("""(?i)(?<![a-zA-Z])E(?:pisode|p)?\.?\s*0*(\d+)(?!\d)""").find(fTitle)
        if (epMatch != null) {
            return null to epMatch.groupValues[1].toIntOrNull()
        }
        val cleaned = fTitle
            .replace(Regex("""(?i)(?<![a-zA-Z0-9])(?:2160|1080|720|540|480|360)p(?![a-zA-Z])"""), "")
            .replace(Regex("""(?i)(?<![a-zA-Z0-9])4k(?![a-zA-Z])"""), "")
            .replace(Regex("""(?<![0-9])(?:19|20)\d{2}(?![0-9])"""), "")
            .trim()
        val numMatch = Regex("""(?<![a-zA-Z0-9])0*(\d{1,3})\s*$""").find(cleaned)
        if (numMatch != null) {
            return null to numMatch.groupValues[1].toIntOrNull()
        }
        return null to null
    }

    private fun matchEpisodeEntries(
        entries: List<JsonObject>,
        targetSeason: Int,
        targetEpisode: Int
    ): List<JsonObject> {
        val parsed = entries.map { obj ->
            val fTitle = obj.get("f_title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val (parsedSeason, parsedEp) = parseEpisodeFromTitle(fTitle)
            Triple(obj, parsedSeason, parsedEp)
        }

        val hasAnyParsedEpisode = parsed.any { it.third != null }
        if (hasAnyParsedEpisode) {
            return parsed.filter { (_, parsedSeason, parsedEp) ->
                parsedEp == targetEpisode && (parsedSeason == null || parsedSeason == targetSeason)
            }.map { it.first }
        }

        val ordered = entries.reversed()
        val idx = targetEpisode - 1
        return if (idx in ordered.indices) listOf(ordered[idx]) else emptyList()
    }

    private fun qualityScore(quality: String): Int {
        val q = quality.lowercase()
        return when {
            q.contains("2160") || q.contains("4k") -> 500
            q.contains("1080") -> 400
            q.contains("720") -> 300
            q.contains("540") -> 250
            q.contains("480") -> 200
            q.contains("360") -> 100
            else -> 150
        }
    }

    private data class MatchedEpisodeEntry(
        val fid: String,
        val disk: String,
        val quality: String,
        val size: String?,
        val fTitle: String,
        val audioLang: String?
    )
}
