package com.sumanonline.sumanmovies.data.remote.downloader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class MusicSearchTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationText: String,
    val coverUrl: String?,
    val previewUrl: String? = null,
    val directYouTubeUrl: String? = null
)

class MusicSearchClient {
    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

        fun isSpotifyUrl(url: String): Boolean {
            val l = url.trim().lowercase()
            return l.contains("open.spotify.com/") || l.contains("spotify.link/")
        }

        fun isYouTubeMusicUrl(url: String): Boolean {
            val l = url.trim().lowercase()
            return l.contains("music.youtube.com/") ||
                l.contains("youtube.com/watch") ||
                l.contains("youtu.be/")
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun lookupSpotifyUrl(rawUrl: String): Result<MusicSearchTrack> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        try {
            val encoded = URLEncoder.encode(url, "UTF-8")
            val req = Request.Builder()
                .url("https://open.spotify.com/oembed?url=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val rawTitle = json.optString("title").trim()
                    val thumb = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    val cleanTitle = YtdlLolClient.cleanMediaTitle(rawTitle, "Spotify Track")
                    val extraMatch = searchDeezer(cleanTitle, 1).firstOrNull()
                    return@withContext Result.success(
                        MusicSearchTrack(
                            id = "spotify_${url.hashCode()}",
                            title = extraMatch?.title?.ifBlank { cleanTitle } ?: cleanTitle,
                            artist = extraMatch?.artist ?: json.optString("provider_name").ifBlank { "Spotify" },
                            album = extraMatch?.album ?: "",
                            durationText = extraMatch?.durationText ?: "",
                            coverUrl = thumb ?: extraMatch?.coverUrl
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        try {
            val preview = YtdlLolClient().fetchSocialPreview(url)
            if (preview?.title != null) {
                val clean = YtdlLolClient.cleanMediaTitle(preview.title, "Spotify Track")
                val extra = searchDeezer(clean, 1).firstOrNull()
                return@withContext Result.success(
                    MusicSearchTrack(
                        id = "spotify_${url.hashCode()}",
                        title = extra?.title ?: clean,
                        artist = extra?.artist ?: "Spotify",
                        album = extra?.album ?: "",
                        durationText = extra?.durationText ?: "",
                        coverUrl = preview.thumbnailUrl ?: extra?.coverUrl
                    )
                )
            }
        } catch (_: Exception) {}

        Result.failure(Exception("Could not read Spotify track metadata"))
    }

    suspend fun lookupYouTubeMusicUrl(rawUrl: String): Result<MusicSearchTrack> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        val ytId = YtdlLolClient.extractYouTubeVideoId(url)
        val thumb = ytId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
        try {
            val encoded = URLEncoder.encode(url, "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val title = YtdlLolClient.cleanMediaTitle(json.optString("title"), "YouTube Music")
                    val author = json.optString("author_name").ifBlank { "YouTube Music" }
                    val cover = json.optString("thumbnail_url").takeIf { it.isNotBlank() } ?: thumb
                    return@withContext Result.success(
                        MusicSearchTrack(
                            id = "ytm_${ytId ?: url.hashCode()}",
                            title = title,
                            artist = author,
                            album = "YouTube Music",
                            durationText = "",
                            coverUrl = cover,
                            directYouTubeUrl = url
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        if (ytId != null) {
            return@withContext Result.success(
                MusicSearchTrack(
                    id = "ytm_$ytId",
                    title = "YouTube Music Track",
                    artist = "YouTube Music",
                    album = "",
                    durationText = "",
                    coverUrl = thumb,
                    directYouTubeUrl = url
                )
            )
        }
        Result.failure(Exception("Could not read YouTube Music link"))
    }

    suspend fun searchSongs(query: String): List<MusicSearchTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val deezer = searchDeezer(clean, 15)
        if (deezer.isNotEmpty()) return@withContext deezer
        searchItunes(clean, 15)
    }

    suspend fun resolveYouTubeUrlForTrack(track: MusicSearchTrack): Result<String> = withContext(Dispatchers.IO) {
        if (!track.directYouTubeUrl.isNullOrBlank()) {
            return@withContext Result.success(track.directYouTubeUrl)
        }
        val query = listOf(track.title, track.artist)
            .filter { it.isNotBlank() && !it.equals("Spotify", ignoreCase = true) }
            .joinToString(" ") + " audio"
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/results?search_query=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val html = resp.body?.string().orEmpty()
                    val videoId = Regex(""""videoId":"([A-Za-z0-9_-]{11})"""").find(html)?.groupValues?.get(1)
                    if (!videoId.isNullOrBlank()) {
                        return@withContext Result.success("https://www.youtube.com/watch?v=$videoId")
                    }
                }
            }
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(e.message ?: "Failed to match audio source"))
        }
        Result.failure(Exception("No matching YouTube audio source found for ${track.title}"))
    }

    private fun searchDeezer(query: String, limit: Int): List<MusicSearchTrack> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://api.deezer.com/search?q=$encoded&limit=$limit")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("data") ?: return emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        if (id.isBlank()) continue
                        val title = YtdlLolClient.cleanMediaTitle(obj.optString("title"), "Track")
                        val artist = obj.optJSONObject("artist")?.optString("name").orEmpty().ifBlank { "Unknown Artist" }
                        val albumObj = obj.optJSONObject("album")
                        val album = albumObj?.optString("title").orEmpty()
                        val cover = albumObj?.optString("cover_big")?.takeIf { it.isNotBlank() }
                            ?: albumObj?.optString("cover_medium")?.takeIf { it.isNotBlank() }
                        val preview = obj.optString("preview").takeIf { it.isNotBlank() }
                        val sec = obj.optInt("duration", 0)
                        val durText = if (sec > 0) "${sec / 60}:${String.format(java.util.Locale.US, "%02d", sec % 60)}" else ""
                        add(
                            MusicSearchTrack(
                                id = "dz_$id",
                                title = title,
                                artist = artist,
                                album = album,
                                durationText = durText,
                                coverUrl = cover,
                                previewUrl = preview
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchItunes(query: String, limit: Int): List<MusicSearchTrack> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://itunes.apple.com/search?media=music&entity=song&limit=$limit&term=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("results") ?: return emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("trackId")
                        if (id.isBlank()) continue
                        val title = YtdlLolClient.cleanMediaTitle(obj.optString("trackName"), "Track")
                        val artist = obj.optString("artistName").ifBlank { "Unknown Artist" }
                        val album = obj.optString("collectionName").orEmpty()
                        val cover = obj.optString("artworkUrl100")
                            .takeIf { it.isNotBlank() }
                            ?.replace("100x100bb", "500x500bb")
                        val preview = obj.optString("previewUrl").takeIf { it.isNotBlank() }
                        val ms = obj.optLong("trackTimeMillis", 0L)
                        val sec = (ms / 1000L).toInt()
                        val durText = if (sec > 0) "${sec / 60}:${String.format(java.util.Locale.US, "%02d", sec % 60)}" else ""
                        add(
                            MusicSearchTrack(
                                id = "it_$id",
                                title = title,
                                artist = artist,
                                album = album,
                                durationText = durText,
                                coverUrl = cover,
                                previewUrl = preview
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
