package com.sumanonline.sumanmovies.data.remote.downloader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class ResolvedMusicMetadata(
    val title: String,
    val artist: String,
    val album: String = "",
    val year: String = "",
    val genre: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val isrc: String = "",
    val artworkUrl: String? = null,
    val artworkBytes: ByteArray? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

object MusicMetadataResolver {
    private const val USER_AGENT = "SumanMovies/1.0 (https://sumanonline.com)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun resolve(
        titleHint: String,
        artistHint: String = "",
        albumHint: String = "",
        coverHint: String? = null,
        durationTextHint: String = "",
        trackIdHint: String = "",
        actualAudioFile: File? = null
    ): ResolvedMusicMetadata = withContext(Dispatchers.IO) {
        var title = titleHint.trim()
        var artist = artistHint.trim()
        var album = albumHint.trim()
        var year = ""
        var genre = ""
        var trackNumber = ""
        var discNumber = ""
        var isrc = ""
        var artworkUrl = coverHint?.takeIf { it.isNotBlank() }
        val actualFileDurationSec = actualAudioFile?.let { readMp3DurationSeconds(it) } ?: 0
        var durationSec = if (actualFileDurationSec > 0) actualFileDurationSec else parseDurationSeconds(durationTextHint)

        if (trackIdHint.startsWith("dz_")) {
            val dzId = trackIdHint.removePrefix("dz_").trim()
            if (dzId.all { it.isDigit() } && dzId.isNotEmpty()) {
                val dzMeta = fetchDeezerTrack(dzId)
                if (dzMeta != null) {
                    if (dzMeta.title.isNotBlank()) title = dzMeta.title
                    if (dzMeta.artist.isNotBlank()) artist = dzMeta.artist
                    if (dzMeta.album.isNotBlank()) album = dzMeta.album
                    if (dzMeta.year.isNotBlank()) year = dzMeta.year
                    if (dzMeta.genre.isNotBlank()) genre = dzMeta.genre
                    if (dzMeta.trackNumber.isNotBlank()) trackNumber = dzMeta.trackNumber
                    if (dzMeta.discNumber.isNotBlank()) discNumber = dzMeta.discNumber
                    if (dzMeta.isrc.isNotBlank()) isrc = dzMeta.isrc
                    if (!dzMeta.artworkUrl.isNullOrBlank()) artworkUrl = dzMeta.artworkUrl
                    if (actualFileDurationSec <= 0 && dzMeta.durationSec > 0) durationSec = dzMeta.durationSec
                }
            }
        }

        val incomingIsCompilation = isCompilationAlbum(album)
        if (incomingIsCompilation || year.isBlank() || genre.isBlank() || album.isBlank() || artworkUrl.isNullOrBlank()) {
            val saavnMeta = fetchJioSaavnBestOriginal(title, artist, durationSec)
            val itMeta = fetchItunesFallback(title, artist, durationSec)
            val bestOriginal = listOfNotNull(saavnMeta, itMeta)
                .filter { it.album.isNotBlank() && !isCompilationAlbum(it.album) }
                .minByOrNull { it.year.toIntOrNull() ?: 9999 }
                ?: saavnMeta
                ?: itMeta

            if (bestOriginal != null) {
                val replaceAlbum = incomingIsCompilation || album.isBlank()
                if (title.isBlank() && bestOriginal.title.isNotBlank()) title = bestOriginal.title
                if (artist.isBlank() && bestOriginal.artist.isNotBlank()) artist = bestOriginal.artist
                if (replaceAlbum && bestOriginal.album.isNotBlank()) {
                    album = bestOriginal.album
                    if (!bestOriginal.artworkUrl.isNullOrBlank()) artworkUrl = bestOriginal.artworkUrl
                    if (bestOriginal.year.isNotBlank()) year = bestOriginal.year
                    if (bestOriginal.trackNumber.isNotBlank()) trackNumber = bestOriginal.trackNumber
                    if (bestOriginal.discNumber.isNotBlank()) discNumber = bestOriginal.discNumber
                } else {
                    if (year.isBlank() && bestOriginal.year.isNotBlank()) year = bestOriginal.year
                    if (artworkUrl.isNullOrBlank() && !bestOriginal.artworkUrl.isNullOrBlank()) artworkUrl = bestOriginal.artworkUrl
                    if (trackNumber.isBlank() && bestOriginal.trackNumber.isNotBlank()) trackNumber = bestOriginal.trackNumber
                    if (discNumber.isBlank() && bestOriginal.discNumber.isNotBlank()) discNumber = bestOriginal.discNumber
                }
                if (genre.isBlank()) {
                    genre = bestOriginal.genre.ifBlank { itMeta?.genre.orEmpty() }
                }
                if (actualFileDurationSec <= 0 && durationSec <= 0 && bestOriginal.durationSec > 0) {
                    durationSec = bestOriginal.durationSec
                }
            }
        }

        val cleanTitle = title.ifBlank { "Track" }
        val cleanArtist = artist.takeUnless {
            it.equals("Unknown Artist", ignoreCase = true) ||
                it.equals("Music Downloader", ignoreCase = true) ||
                it.equals("Spotify", ignoreCase = true)
        }.orEmpty()

        val rawLyrics = fetchLyricsWithFallbacks(cleanTitle, cleanArtist, album, durationSec)
        val lyrics = rawLyrics?.let { romanizeLyricsIfNonEnglish(it) }
        val artworkBytes = artworkUrl?.let { downloadJpegArtwork(it) }

        ResolvedMusicMetadata(
            title = cleanTitle,
            artist = cleanArtist,
            album = album,
            year = year,
            genre = genre,
            trackNumber = trackNumber,
            discNumber = discNumber,
            isrc = isrc,
            artworkUrl = artworkUrl,
            artworkBytes = artworkBytes,
            syncedLyrics = lyrics?.first,
            plainLyrics = lyrics?.second
        )
    }

    private data class PartialTrackMeta(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val year: String = "",
        val genre: String = "",
        val trackNumber: String = "",
        val discNumber: String = "",
        val isrc: String = "",
        val artworkUrl: String? = null,
        val durationSec: Int = 0
    )

    private fun fetchDeezerTrack(trackId: String): PartialTrackMeta? {
        return try {
            val req = Request.Builder()
                .url("https://api.deezer.com/track/$trackId")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                if (json.has("error")) return null
                val contributors = json.optJSONArray("contributors")
                val artistNames = buildList {
                    if (contributors != null) {
                        for (i in 0 until contributors.length()) {
                            val name = contributors.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                            if (name.isNotBlank() && !contains(name)) add(name)
                        }
                    }
                    if (isEmpty()) {
                        val primary = json.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                        if (primary.isNotBlank()) add(primary)
                    }
                }.joinToString(", ")
                val albumObj = json.optJSONObject("album")
                val albumTitle = albumObj?.optString("title").orEmpty().trim()
                val albumId = albumObj?.optString("id").orEmpty().trim()
                val releaseDate = json.optString("release_date").ifBlank {
                    albumObj?.optString("release_date").orEmpty()
                }
                val year = Regex("""\b(19|20)\d{2}\b""").find(releaseDate)?.value.orEmpty()
                val cover = albumObj?.optString("cover_xl")?.takeIf { it.isNotBlank() }
                    ?: albumObj?.optString("cover_big")?.takeIf { it.isNotBlank() }
                    ?: albumObj?.optString("cover_medium")?.takeIf { it.isNotBlank() }
                val trackPos = json.optInt("track_position", 0).takeIf { it > 0 }?.toString().orEmpty()
                val diskNum = json.optInt("disk_number", 0).takeIf { it > 0 }?.toString().orEmpty()
                val genre = if (albumId.all { it.isDigit() } && albumId.isNotEmpty()) {
                    fetchDeezerAlbumGenre(albumId)
                } else ""
                PartialTrackMeta(
                    title = json.optString("title").trim(),
                    artist = artistNames,
                    album = albumTitle,
                    year = year,
                    genre = genre,
                    trackNumber = trackPos,
                    discNumber = diskNum,
                    isrc = json.optString("isrc").trim(),
                    artworkUrl = cover,
                    durationSec = json.optInt("duration", 0)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchDeezerAlbumGenre(albumId: String): String {
        return try {
            val req = Request.Builder()
                .url("https://api.deezer.com/album/$albumId")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val json = JSONObject(resp.body?.string().orEmpty())
                val genres = json.optJSONObject("genres")?.optJSONArray("data")
                genres?.optJSONObject(0)?.optString("name")?.trim().orEmpty()
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun isCompilationAlbum(rawAlbum: String): Boolean {
        val a = rawAlbum.trim().lowercase()
        if (a.isBlank()) return false
        val patterns = listOf(
            "wedding", "hits", "compilation", "best of", "greatest", "collection",
            "anthology", "top 10", "top 20", "top 50", "top 100", "party",
            "mashup", "non-stop", "nonstop", "superhit", "super hit", "evergreen",
            "retro", "chartbuster", "favourite", "favorite", "playlist",
            "various artists", "jukebox", "valentine", "mega mix", "megamix",
            "mixtape", "all time", "golden", "essentials", "workout", "gym",
            "road trip", "chill vibes", "mood", "trending", "love songs"
        )
        return patterns.any { a.contains(it) }
    }

    private fun scoreOriginalAlbumCandidate(
        candTitle: String,
        candArtist: String,
        candAlbum: String,
        candYear: Int,
        candDurationSec: Int,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Int
    ): Int {
        val tNorm = stripTitleNoise(targetTitle).lowercase()
        val cNorm = stripTitleNoise(candTitle).lowercase()
        val targetWantsRemix = tNorm.contains("remix") || tNorm.contains("lofi") || tNorm.contains("slowed") || tNorm.contains("live")
        val candIsRemix = cNorm.contains("remix") || cNorm.contains("lofi") || cNorm.contains("slowed") || cNorm.contains("live")
        val primaryTargetArtist = targetArtist
            .split(Regex("""\s*(?:,|&|;|/|\bfeat\.?|\bft\.?)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull()
            ?.trim()
            ?.lowercase()
            .orEmpty()
        val cArtistLower = candArtist.lowercase()

        var score = 0
        if (candAlbum.isNotBlank() && !isCompilationAlbum(candAlbum)) {
            score += 200
        } else if (isCompilationAlbum(candAlbum)) {
            score -= 220
        }
        if (cNorm == tNorm && tNorm.isNotBlank()) score += 80
        else if (tNorm.isNotBlank() && (cNorm.contains(tNorm) || tNorm.contains(cNorm))) score += 45
        else score -= 60

        if (primaryTargetArtist.isNotBlank() && cArtistLower.contains(primaryTargetArtist)) {
            score += 60
        }
        if (!targetWantsRemix && candIsRemix) {
            score -= 100
        }
        if (targetDurationSec > 0 && candDurationSec > 0) {
            val diff = abs(candDurationSec - targetDurationSec)
            if (diff <= 6) score += 30
            else score -= (diff / 2).coerceAtMost(40)
        }
        if (candYear in 1950..2030) {
            score += (2035 - candYear).coerceIn(0, 60)
        }
        return score
    }

    private fun fetchJioSaavnBestOriginal(
        title: String,
        artist: String,
        targetDurationSec: Int
    ): PartialTrackMeta? {
        val term = listOf(stripTitleNoise(title), artist.split(",").firstOrNull().orEmpty())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (term.isBlank()) return null
        return try {
            val encoded = URLEncoder.encode(term, "UTF-8")
            val url = "https://www.jiosaavn.com/api.php?__call=search.getResults&q=$encoded&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=10"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return null
                var bestMeta: PartialTrackMeta? = null
                var bestScore = Int.MIN_VALUE
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val moreInfo = obj.optJSONObject("more_info")
                    val candTitle = decodeXmlEntities(obj.optString("title").trim())
                    val candAlbum = decodeXmlEntities(moreInfo?.optString("album").orEmpty().trim())
                    val candYearStr = obj.optString("year").trim()
                    val candYear = candYearStr.toIntOrNull() ?: 0
                    val primaryArr = moreInfo?.optJSONObject("artistMap")?.optJSONArray("primary_artists")
                    val candArtists = buildList {
                        if (primaryArr != null) {
                            for (j in 0 until primaryArr.length()) {
                                val nm = primaryArr.optJSONObject(j)?.optString("name")?.trim().orEmpty()
                                if (nm.isNotBlank() && !contains(nm)) add(nm)
                            }
                        }
                    }.joinToString(", ")
                    val rawImg = obj.optString("image").trim()
                    val hiResImg = rawImg
                        .takeIf { it.isNotBlank() }
                        ?.replace("150x150", "500x500")
                        ?.replace("50x50", "500x500")
                    val durSec = moreInfo?.optString("duration")?.toIntOrNull() ?: 0
                    val sc = scoreOriginalAlbumCandidate(
                        candTitle = candTitle,
                        candArtist = candArtists,
                        candAlbum = candAlbum,
                        candYear = candYear,
                        candDurationSec = durSec,
                        targetTitle = title,
                        targetArtist = artist,
                        targetDurationSec = targetDurationSec
                    )
                    if (sc > bestScore) {
                        bestScore = sc
                        bestMeta = PartialTrackMeta(
                            title = candTitle,
                            artist = candArtists,
                            album = candAlbum,
                            year = if (candYear in 1950..2030) candYear.toString() else "",
                            artworkUrl = hiResImg,
                            durationSec = durSec
                        )
                    }
                }
                if (bestScore >= 100) bestMeta else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchItunesFallback(
        title: String,
        artist: String,
        targetDurationSec: Int = 0
    ): PartialTrackMeta? {
        val term = listOf(stripTitleNoise(title), artist.split(",").firstOrNull().orEmpty())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (term.isBlank()) return null
        return try {
            val encoded = URLEncoder.encode(term, "UTF-8")
            val req = Request.Builder()
                .url("https://itunes.apple.com/search?media=music&entity=song&limit=15&term=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return null
                var bestMeta: PartialTrackMeta? = null
                var bestScore = Int.MIN_VALUE
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val candTitle = obj.optString("trackName").trim()
                    val candArtist = obj.optString("artistName").trim()
                    val candAlbum = obj.optString("collectionName").trim()
                    val release = obj.optString("releaseDate")
                    val yearStr = Regex("""\b(19|20)\d{2}\b""").find(release)?.value.orEmpty()
                    val yearInt = yearStr.toIntOrNull() ?: 0
                    val cover = obj.optString("artworkUrl100")
                        .takeIf { it.isNotBlank() }
                        ?.replace("100x100bb", "1400x1400bb")
                    val trackNum = obj.optInt("trackNumber", 0).takeIf { it > 0 }?.toString().orEmpty()
                    val discNum = obj.optInt("discNumber", 0).takeIf { it > 0 }?.toString().orEmpty()
                    val sec = (obj.optLong("trackTimeMillis", 0L) / 1000L).toInt()
                    val sc = scoreOriginalAlbumCandidate(
                        candTitle = candTitle,
                        candArtist = candArtist,
                        candAlbum = candAlbum,
                        candYear = yearInt,
                        candDurationSec = sec,
                        targetTitle = title,
                        targetArtist = artist,
                        targetDurationSec = targetDurationSec
                    )
                    if (sc > bestScore) {
                        bestScore = sc
                        bestMeta = PartialTrackMeta(
                            title = candTitle,
                            artist = candArtist,
                            album = candAlbum,
                            year = yearStr,
                            genre = obj.optString("primaryGenreName").trim(),
                            trackNumber = trackNum,
                            discNumber = discNum,
                            artworkUrl = cover,
                            durationSec = sec
                        )
                    }
                }
                bestMeta
            }
        } catch (_: Exception) {
            null
        }
    }

    private const val MAX_SYNC_DURATION_DIFF_SEC = 6

    private fun readMp3DurationSeconds(file: File): Int {
        if (!file.exists() || file.length() < 128L) return 0
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (ms / 1000L).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            0
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun fetchLyricsWithFallbacks(
        title: String,
        artist: String,
        album: String,
        durationSec: Int
    ): Pair<String?, String?>? {
        if (title.isBlank()) return null
        val cleanTitle = stripTitleNoise(title)
        val primaryArtist = artist.split(Regex("""\s*(?:,|&|;|/|\bfeat\.?|\bft\.?)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull()
            ?.trim()
            .orEmpty()

        var bestPlainFallback: String? = null

        val bini = fetchBiniLyrics(cleanTitle, primaryArtist, durationSec)
        if (bini != null) {
            if (!bini.first.isNullOrBlank()) {
                return bini.first to (bini.second ?: bestPlainFallback)
            }
            if (bestPlainFallback.isNullOrBlank() && !bini.second.isNullOrBlank()) {
                bestPlainFallback = bini.second
            }
        }

        val lrcRed = fetchLrcRedLyrics(cleanTitle, primaryArtist, durationSec)
        if (lrcRed != null) {
            if (!lrcRed.first.isNullOrBlank()) {
                return lrcRed.first to (lrcRed.second ?: bestPlainFallback)
            }
            if (bestPlainFallback.isNullOrBlank() && !lrcRed.second.isNullOrBlank()) {
                bestPlainFallback = lrcRed.second
            }
        }

        val lrclib = fetchLrclibLyrics(cleanTitle, primaryArtist, album, durationSec)
        if (lrclib != null) {
            if (!lrclib.first.isNullOrBlank()) {
                return lrclib
            }
            if (bestPlainFallback.isNullOrBlank() && !lrclib.second.isNullOrBlank()) {
                bestPlainFallback = lrclib.second
            }
        }

        val betterLyrics = fetchBetterLyricsTtml(cleanTitle, primaryArtist, album, durationSec)
        if (betterLyrics != null) {
            if (!betterLyrics.first.isNullOrBlank()) {
                return betterLyrics.first to (betterLyrics.second ?: bestPlainFallback)
            }
            if (bestPlainFallback.isNullOrBlank() && !betterLyrics.second.isNullOrBlank()) {
                bestPlainFallback = betterLyrics.second
            }
        }

        if (bestPlainFallback.isNullOrBlank() && primaryArtist.isNotBlank()) {
            val ovhPlain = fetchLyricsOvh(cleanTitle, primaryArtist)
            if (!ovhPlain.isNullOrBlank()) {
                bestPlainFallback = ovhPlain
            }
        }

        return if (!bestPlainFallback.isNullOrBlank()) null to bestPlainFallback else null
    }

    private fun isTitleMatchLoose(queryTitle: String, candidateTitle: String): Boolean {
        val norm1 = queryTitle.lowercase().replace(Regex("""[^a-z0-9]"""), "").trim()
        val norm2 = candidateTitle.lowercase().replace(Regex("""[^a-z0-9]"""), "").trim()
        if (norm1.isBlank() || norm2.isBlank()) return false
        if (norm1 == norm2 || norm1.contains(norm2) || norm2.contains(norm1)) return true
        val words1 = queryTitle.lowercase().replace(Regex("""[^a-z0-9\s]"""), "").split(Regex("""\s+""")).filter { it.length > 2 }
        val words2 = candidateTitle.lowercase().replace(Regex("""[^a-z0-9\s]"""), "").split(Regex("""\s+""")).filter { it.length > 2 }
        if (words1.isNotEmpty() && words2.isNotEmpty()) {
            val overlap = words1.count { words2.contains(it) }
            if (overlap >= minOf(words1.size, words2.size) * 0.5) return true
        }
        return false
    }

    private fun formatMsToLrcTag(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val min = safe / 60_000L
        val sec = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", min, sec, centis)
    }

    private fun fetchBiniLyrics(
        cleanTitle: String,
        primaryArtist: String,
        durationSec: Int
    ): Pair<String?, String?>? {
        return try {
            val url = buildString {
                append("https://lyricsplus.binimum.org/v2/lyrics/get?title=")
                append(URLEncoder.encode(cleanTitle, "UTF-8"))
                if (primaryArtist.isNotBlank()) {
                    append("&artist=").append(URLEncoder.encode(primaryArtist, "UTF-8"))
                }
                if (durationSec > 0) {
                    append("&duration=").append(durationSec)
                }
            }
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val data = JSONObject(resp.body?.string().orEmpty())
                val arr = data.optJSONArray("lyrics") ?: return null
                if (arr.length() == 0) return null
                val lrcLines = mutableListOf<String>()
                val plainLines = mutableListOf<String>()
                var maxEndSec = 0
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isBlank()) continue
                    val timeMs = obj.optLong("time", 0L)
                    val durMs = obj.optLong("duration", 0L)
                    lrcLines.add("${formatMsToLrcTag(timeMs)} $text")
                    plainLines.add(text)
                    val endSec = ((timeMs + durMs) / 1000L).toInt()
                    if (endSec > maxEndSec) maxEndSec = endSec
                }
                if (lrcLines.size < 3) return null
                val lrc = lrcLines.joinToString("\n")
                val plain = plainLines.joinToString("\n")
                val validSync = durationSec <= 0 || maxEndSec <= durationSec + 8
                if (validSync) lrc to plain else null to plain
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchLrcRedLyrics(
        cleanTitle: String,
        primaryArtist: String,
        durationSec: Int
    ): Pair<String?, String?>? {
        return try {
            val urls = buildList {
                if (primaryArtist.isNotBlank()) {
                    add("https://lrc.red/match.json?title=${URLEncoder.encode(cleanTitle, "UTF-8")}&artist=${URLEncoder.encode(primaryArtist, "UTF-8")}")
                }
                add("https://lrc.red/search.json?q=${URLEncoder.encode(listOf(primaryArtist, cleanTitle).filter { it.isNotBlank() }.joinToString(" "), "UTF-8")}")
            }
            var chosenIsrc: String? = null
            for (u in urls) {
                val req = Request.Builder()
                    .url(u)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val hits = JSONObject(resp.body?.string().orEmpty()).optJSONArray("hits") ?: return@use
                    for (i in 0 until hits.length()) {
                        val h = hits.optJSONObject(i) ?: continue
                        val hitTitle = h.optString("title")
                        val isrc = h.optString("isrc").trim()
                        if (isrc.isNotBlank() && isTitleMatchLoose(cleanTitle, hitTitle)) {
                            chosenIsrc = isrc
                            break
                        }
                    }
                }
                if (!chosenIsrc.isNullOrBlank()) break
            }
            val isrc = chosenIsrc ?: return null
            val lrcReq = Request.Builder()
                .url("https://lrc.red/s/$isrc.lrc")
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(lrcReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val rawLrc = resp.body?.string().orEmpty().trim()
                if (rawLrc.isBlank()) return null
                val normalizedLrc = rawLrc.lines()
                    .map { line -> line.replace(Regex("""<\d{1,2}:\d{2}(?:[.:]\d{1,3})?>"""), "").trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                val plain = stripLrcTimestamps(normalizedLrc)
                val lastSec = extractLastLrcTimestampSec(normalizedLrc)
                if (lastSec <= 0 || plain.lines().size < 3) return null
                val validSync = durationSec <= 0 || lastSec <= durationSec + 8
                if (validSync) normalizedLrc to plain else null to plain
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchLrclibLyrics(
        cleanTitle: String,
        primaryArtist: String,
        album: String,
        durationSec: Int
    ): Pair<String?, String?>? {
        var plainFallback: String? = null

        if (primaryArtist.isNotBlank() && durationSec > 0) {
            try {
                val params = buildString {
                    append("track_name=").append(URLEncoder.encode(cleanTitle, "UTF-8"))
                    append("&artist_name=").append(URLEncoder.encode(primaryArtist, "UTF-8"))
                    if (album.isNotBlank()) {
                        append("&album_name=").append(URLEncoder.encode(album, "UTF-8"))
                    }
                    append("&duration=").append(durationSec)
                }
                val req = Request.Builder()
                    .url("https://lrclib.net/api/get?$params")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val candDur = obj.optDouble("duration", 0.0).toInt()
                        val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                        val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                        if (!plain.isNullOrBlank()) plainFallback = plain
                        if (!synced.isNullOrBlank() && isSyncedDurationMatch(candDur, durationSec, synced)) {
                            return synced to (plain ?: stripLrcTimestamps(synced))
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        val searchQueries = buildList {
            if (primaryArtist.isNotBlank()) {
                add("track_name=${URLEncoder.encode(cleanTitle, "UTF-8")}&artist_name=${URLEncoder.encode(primaryArtist, "UTF-8")}")
            }
            add("q=${URLEncoder.encode(listOf(cleanTitle, primaryArtist).filter { it.isNotBlank() }.joinToString(" "), "UTF-8")}")
        }

        for (qs in searchQueries) {
            try {
                val req = Request.Builder()
                    .url("https://lrclib.net/api/search?$qs")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    val picked = pickBestLyricsCandidate(arr, cleanTitle, primaryArtist, durationSec) ?: return@use
                    val candDur = picked.optDouble("duration", 0.0).toInt()
                    val synced = picked.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                    val plain = picked.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                    if (!synced.isNullOrBlank() && isSyncedDurationMatch(candDur, durationSec, synced)) {
                        return synced to (plain ?: stripLrcTimestamps(synced))
                    }
                    if (plainFallback.isNullOrBlank() && !plain.isNullOrBlank()) {
                        plainFallback = plain
                    }
                }
            } catch (_: Exception) {}
        }

        return if (!plainFallback.isNullOrBlank()) null to plainFallback else null
    }

    private fun fetchBetterLyricsTtml(
        cleanTitle: String,
        primaryArtist: String,
        album: String,
        durationSec: Int
    ): Pair<String?, String?>? {
        return try {
            val url = buildString {
                append("https://lyrics-api.boidu.dev/getLyrics?s=")
                append(URLEncoder.encode(cleanTitle, "UTF-8"))
                if (primaryArtist.isNotBlank()) {
                    append("&a=").append(URLEncoder.encode(primaryArtist, "UTF-8"))
                }
                if (album.isNotBlank()) {
                    append("&al=").append(URLEncoder.encode(album, "UTF-8"))
                }
                if (durationSec > 0) {
                    append("&d=").append(durationSec)
                }
            }
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val ttml = json.optString("ttml").takeIf { it.isNotBlank() && it != "null" } ?: return null
                val converted = convertTtmlToLrc(ttml) ?: return null
                val (lrc, lastEndSec) = converted
                val validSync = durationSec <= 0 || lastEndSec <= durationSec + 8
                val plain = stripLrcTimestamps(lrc)
                if (validSync) lrc to plain else null to plain
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchLyricsOvh(cleanTitle: String, primaryArtist: String): String? {
        return try {
            val encodedArtist = URLEncoder.encode(primaryArtist, "UTF-8").replace("+", "%20")
            val encodedTitle = URLEncoder.encode(cleanTitle, "UTF-8").replace("+", "%20")
            val req = Request.Builder()
                .url("https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val lyrics = JSONObject(resp.body?.string().orEmpty())
                    .optString("lyrics")
                    .trim()
                lyrics.takeIf { it.length >= 20 }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun convertTtmlToLrc(ttml: String): Pair<String, Int>? {
        val pRegex = Regex("""<p\b([^>]*)>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val beginRegex = Regex("begin\\s*=\\s*\"([^\"]+)\"")
        val endRegex = Regex("end\\s*=\\s*\"([^\"]+)\"")
        val lines = mutableListOf<String>()
        var maxEndSec = 0
        for (match in pRegex.findAll(ttml)) {
            val attrs = match.groupValues[1]
            val beginRaw = beginRegex.find(attrs)?.groupValues?.get(1) ?: continue
            val beginMs = parseTtmlTimestampMs(beginRaw) ?: continue
            val endRaw = endRegex.find(attrs)?.groupValues?.get(1)
            val endMs = endRaw?.let { parseTtmlTimestampMs(it) } ?: beginMs
            val text = decodeXmlEntities(
                match.groupValues[2].replace(Regex("""<[^>]+>"""), "")
            ).replace(Regex("""\s+"""), " ").trim()
            if (text.isBlank()) continue
            val min = beginMs / 60_000L
            val sec = (beginMs % 60_000L) / 1_000L
            val centis = (beginMs % 1_000L) / 10L
            lines.add(String.format(Locale.US, "[%02d:%02d.%02d] %s", min, sec, centis, text))
            val endSec = (endMs / 1000L).toInt()
            if (endSec > maxEndSec) maxEndSec = endSec
        }
        return if (lines.size >= 3) lines.joinToString("\n") to maxEndSec else null
    }

    private fun parseTtmlTimestampMs(raw: String): Long? {
        val s = raw.trim()
        val parts = s.split(":")
        return try {
            val totalSec = when (parts.size) {
                1 -> parts[0].toDouble()
                2 -> parts[0].toLong() * 60.0 + parts[1].toDouble()
                3 -> parts[0].toLong() * 3600.0 + parts[1].toLong() * 60.0 + parts[2].toDouble()
                else -> return null
            }
            (totalSec * 1000.0).toLong().coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeXmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
    }

    private fun isSyncedDurationMatch(candidateSec: Int, targetSec: Int, lrc: String): Boolean {
        if (targetSec <= 0) return true
        if (candidateSec > 0 && abs(candidateSec - targetSec) > MAX_SYNC_DURATION_DIFF_SEC) {
            return false
        }
        val lastLineSec = extractLastLrcTimestampSec(lrc)
        if (lastLineSec > targetSec + 8) {
            return false
        }
        return true
    }

    private fun extractLastLrcTimestampSec(lrc: String): Int {
        val rx = Regex("""\[(\d{1,2}):(\d{2})(?:\.\d{1,3})?\]""")
        var maxSec = 0
        for (m in rx.findAll(lrc)) {
            val sec = (m.groupValues[1].toIntOrNull() ?: 0) * 60 + (m.groupValues[2].toIntOrNull() ?: 0)
            if (sec > maxSec) maxSec = sec
        }
        return maxSec
    }

    private fun pickBestLyricsCandidate(
        arr: JSONArray,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Int
    ): JSONObject? {
        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        val normTitle = targetTitle.lowercase().trim()
        val normArtist = targetArtist.lowercase().trim()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
            val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
            if (synced == null && plain == null) continue
            val dur = obj.optDouble("duration", 0.0).toInt()
            val syncMatchesDur = synced != null && isSyncedDurationMatch(dur, targetDurationSec, synced)
            var score = when {
                syncMatchesDur -> 200
                plain != null -> 40
                else -> -50
            }
            if (targetDurationSec > 0 && dur > 0) {
                val diff = abs(dur - targetDurationSec)
                score -= (diff * 4).coerceAtMost(120)
            }
            val candTitle = obj.optString("trackName").lowercase().trim()
            val candArtist = obj.optString("artistName").lowercase().trim()
            if (normTitle.isNotBlank() && candTitle == normTitle) score += 25
            else if (normTitle.isNotBlank() && candTitle.contains(normTitle)) score += 10
            if (normArtist.isNotBlank() && candArtist.contains(normArtist)) score += 20
            if (score > bestScore) {
                bestScore = score
                best = obj
            }
        }
        return best
    }

    private fun downloadJpegArtwork(url: String): ByteArray? {
        val candidates = buildList {
            add(url)
            if (url.contains("1400x1400bb")) {
                add(url.replace("1400x1400bb", "1000x1000bb"))
                add(url.replace("1400x1400bb", "600x600bb"))
            }
            if (url.contains("500x500") && url.contains("saavncdn.com")) {
                add(url.replace("500x500", "150x150"))
            }
        }.distinct()

        for (candidateUrl in candidates) {
            val bytes = tryDownloadHdJpeg(candidateUrl)
            if (bytes != null && bytes.isNotEmpty()) {
                return bytes
            }
        }
        return null
    }

    private fun tryDownloadHdJpeg(url: String): ByteArray? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.bytes() ?: return null
                if (raw.isEmpty()) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
                val maxDim = 1400
                if (isJpeg(raw) && bounds.outWidth in 1..maxDim && bounds.outHeight in 1..maxDim) {
                    return raw
                }
                val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw.takeIf { isJpeg(it) }
                val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                    val ratio = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                    val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
                    val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(bitmap, w, h, true).also {
                        if (it !== bitmap) bitmap.recycle()
                    }
                } else {
                    bitmap
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 95, out)
                scaled.recycle()
                out.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isJpeg(bytes: ByteArray): Boolean {
        return bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
    }

    private fun stripTitleNoise(raw: String): String {
        return raw
            .replace(Regex("""\(From\s+[^)]+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[(Official|Lyrics|Audio|Video|HD|4K|MP3)[^\]]*\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+-\s+(Single|EP)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun containsNonLatinScript(text: String): Boolean {
        val rx = Regex("""[\u0400-\u052F\u0590-\u05FF\u0600-\u06FF\u0900-\u0D7F\u0E00-\u0E7F\u1100-\u11FF\u3040-\u30FF\u3400-\u9FFF\uAC00-\uD7AF]""")
        return rx.containsMatchIn(text)
    }

    private fun formatRomanizedLyric(raw: String, origText: String): String {
        if (raw.isBlank()) return ""
        var s = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
            .replace(Regex("""[\u0300-\u036f]"""), "")
        val charMap = mapOf(
            'ḵ' to "k", 'Ḵ' to "K",
            'ḥ' to "h", 'Ḥ' to "H",
            'ṣ' to "s", 'Ṣ' to "S",
            'ḍ' to "d", 'Ḍ' to "D",
            'ṭ' to "t", 'Ṭ' to "T",
            'ẓ' to "z", 'Ẓ' to "Z",
            'ġ' to "gh", 'Ġ' to "Gh",
            'ʿ' to "", 'ʾ' to "",
            'ā' to "a", 'Ā' to "A",
            'ī' to "i", 'Ī' to "I",
            'ū' to "u", 'Ū' to "U",
            'ē' to "e", 'Ē' to "E",
            'ō' to "o", 'Ō' to "O"
        )
        val sb = StringBuilder(s.length)
        for (ch in s) {
            sb.append(charMap[ch] ?: ch)
        }
        s = sb.toString()
            .replace(Regex("""\bhay\b""", RegexOption.IGNORE_CASE), "hai")
            .replace(Regex("""\bkask\b""", RegexOption.IGNORE_CASE), "kasak")
            .replace(Regex("""\bqasm\b""", RegexOption.IGNORE_CASE), "qasam")
            .replace(Regex("""\bqsm\b""", RegexOption.IGNORE_CASE), "qasam")
            .replace(Regex("""\bbagichay\b""", RegexOption.IGNORE_CASE), "bagichai")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (s.isEmpty()) return ""
        return if (Regex("""[\u0980-\u09FF]""").containsMatchIn(origText)) {
            s.split(" ").joinToString(" ") { w ->
                if (w.isNotEmpty()) w.replaceFirstChar { it.uppercaseChar() } else ""
            }
        } else {
            s.replaceFirstChar { it.uppercaseChar() }
        }
    }

    private fun romanizeSingleLine(line: String): String {
        if (!containsNonLatinScript(line)) return line
        val clients = listOf("dict-chrome-ex", "gtx")
        for (clientName in clients) {
            try {
                val encoded = URLEncoder.encode(line, "UTF-8")
                val url = "https://translate.googleapis.com/translate_a/single?client=$clientName&sl=auto&tl=en&dt=t&dt=rm&q=$encoded"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val root = JSONArray(resp.body?.string().orEmpty())
                    val sentences = root.optJSONArray(0) ?: return@use
                    for (i in 0 until sentences.length()) {
                        val tuple = sentences.optJSONArray(i) ?: continue
                        if (tuple.length() > 3 && !tuple.isNull(3)) {
                            val rawRom = tuple.optString(3).trim()
                            if (rawRom.isNotBlank()) {
                                val formatted = formatRomanizedLyric(rawRom, line)
                                if (formatted.isNotBlank()) return formatted
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return line
    }

    private fun romanizeLyricsIfNonEnglish(pair: Pair<String?, String?>): Pair<String?, String?> {
        val synced = pair.first
        val plain = pair.second
        val sample = synced ?: plain ?: return pair
        if (!containsNonLatinScript(sample)) return pair

        val lineCache = HashMap<String, String>()
        fun romCached(text: String): String {
            val trimmed = text.trim()
            if (trimmed.isEmpty() || !containsNonLatinScript(trimmed)) return trimmed
            return lineCache.getOrPut(trimmed) { romanizeSingleLine(trimmed) }
        }

        val lrcTagRegex = Regex("""^((?:\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?\])+)\s*(.*)$""")
        val newSynced = synced?.lines()?.joinToString("\n") { rawLine ->
            val m = lrcTagRegex.find(rawLine.trim())
            if (m != null) {
                val tags = m.groupValues[1]
                val body = m.groupValues[2].trim()
                if (body.isEmpty()) rawLine else "$tags ${romCached(body)}"
            } else {
                rawLine
            }
        }
        val newPlain = when {
            !newSynced.isNullOrBlank() -> stripLrcTimestamps(newSynced)
            !plain.isNullOrBlank() -> plain.lines().joinToString("\n") { romCached(it) }
            else -> plain
        }
        return newSynced to newPlain
    }

    private fun stripLrcTimestamps(lrc: String): String {
        return lrc.lines()
            .map { it.replace(Regex("""\[\d{1,2}:\d{2}(?:\.\d{1,3})?\]"""), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    private fun parseDurationSeconds(text: String): Int {
        val parts = text.trim().split(":")
        return when (parts.size) {
            2 -> (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
            3 -> (parts[0].toIntOrNull() ?: 0) * 3600 + (parts[1].toIntOrNull() ?: 0) * 60 + (parts[2].toIntOrNull() ?: 0)
            else -> 0
        }
    }
}
