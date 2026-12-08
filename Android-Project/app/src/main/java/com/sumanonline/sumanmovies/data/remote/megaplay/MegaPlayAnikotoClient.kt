package com.sumanonline.sumanmovies.data.remote.megaplay

import android.util.Base64
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class MegaPlayBundle(
    val embedUrl: String = "",
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val thumbnailsVttUrl: String? = null,
    val introStartSec: Int? = null,
    val introEndSec: Int? = null,
    val outroStartSec: Int? = null,
    val outroEndSec: Int? = null
)

class MegaPlayAnikotoClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val megaPlayBase = "https://megaplay.buzz"
    private val anikotoApiBase = "https://anikotoapi.site"
    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val sourceEncKey = "i?LMTAx0Q6,:}50U"
    private val sourceEncIv = "W0;27ToaUpl_P%'c"

    @Volatile
    private var recentCache: Pair<Long, JSONArray>? = null
    private val seriesEpisodesCache = HashMap<Int, JSONArray>()

    suspend fun resolveEpisodePlayback(
        anilistId: Int?,
        malId: Int? = null,
        title: String? = null,
        episodeNumber: Int,
        isDub: Boolean
    ): MegaPlayBundle = withContext(Dispatchers.IO) {
        val type = if (isDub) "dub" else "sub"

        if (anilistId != null && anilistId > 0) {
            val aniEmbed = "$megaPlayBase/stream/ani/$anilistId/$episodeNumber/$type"
            val aniBundle = resolveFromEmbedUrl(aniEmbed, "$megaPlayBase/", isDub)
            if (aniBundle.streams.isNotEmpty()) {
                return@withContext aniBundle
            }
        }

        if (malId != null && malId > 0) {
            val malEmbed = "$megaPlayBase/stream/mal/$malId/$episodeNumber/$type"
            val malBundle = resolveFromEmbedUrl(malEmbed, "$megaPlayBase/", isDub)
            if (malBundle.streams.isNotEmpty()) {
                return@withContext malBundle
            }
        }

        val s2Embed = findAnikotoEmbedUrl(anilistId, malId, title, episodeNumber, type)
        if (!s2Embed.isNullOrBlank()) {
            val s2Bundle = resolveFromEmbedUrl(s2Embed, "https://anikoto.cz/", isDub)
            if (s2Bundle.streams.isNotEmpty()) {
                return@withContext s2Bundle
            }
        }

        MegaPlayBundle()
    }

    suspend fun resolveFromEmbedUrl(
        embedUrl: String,
        referer: String = "$megaPlayBase/",
        isDub: Boolean = false
    ): MegaPlayBundle = withContext(Dispatchers.IO) {
        try {
            val embedReq = Request.Builder()
                .url(embedUrl)
                .header("Referer", referer)
                .header("User-Agent", userAgent)
                .build()

            val html = client.newCall(embedReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext MegaPlayBundle()
                resp.body?.string().orEmpty()
            }
            if (html.isBlank()) return@withContext MegaPlayBundle()

            val dataId = Regex("""data-id="([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
                ?: return@withContext MegaPlayBundle()

            val sourcesUrl = "$megaPlayBase/stream/getSources?id=$dataId"
            val sourcesReq = Request.Builder()
                .url(sourcesUrl)
                .header("Referer", embedUrl)
                .header("Origin", megaPlayBase)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("User-Agent", userAgent)
                .build()

            val body = client.newCall(sourcesReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext MegaPlayBundle()
                resp.body?.string().orEmpty()
            }
            if (body.isBlank()) return@withContext MegaPlayBundle()

            val root = JSONObject(body)
            val enc = root.optString("enc", "")
            var m3u8Url = ""
            if (enc.isNotBlank()) {
                val decrypted = decryptSourceEnc(enc)
                if (!decrypted.isNullOrBlank()) {
                    val decJson = JSONObject(decrypted)
                    m3u8Url = decJson.optString("file", "")
                }
            }
            if (m3u8Url.isBlank()) {
                val sourcesObj = root.optJSONObject("sources")
                if (sourcesObj != null) {
                    m3u8Url = sourcesObj.optString("file", "")
                }
            }
            if (m3u8Url.isBlank()) return@withContext MegaPlayBundle()

            val subtitles = mutableListOf<SubtitleTrack>()
            var thumbnailsVtt: String? = null
            val tracks = root.optJSONArray("tracks")
            if (tracks != null) {
                for (i in 0 until tracks.length()) {
                    val track = tracks.optJSONObject(i) ?: continue
                    val fileUrl = track.optString("file", "").trim()
                    if (fileUrl.isBlank()) continue
                    val kind = track.optString("kind", "").trim().lowercase()
                    if (kind == "thumbnails") {
                        thumbnailsVtt = fileUrl
                        continue
                    }
                    if (kind == "captions" || kind == "subtitles" || kind.isBlank()) {
                        val label = track.optString("label", "Subtitle").ifBlank { "Subtitle" }
                        val langCode = label.take(2).lowercase().ifBlank { "en" }
                        subtitles.add(
                            SubtitleTrack(
                                id = "megaplay_${i}_${langCode}",
                                language = langCode,
                                label = label,
                                url = fileUrl,
                                format = "vtt"
                            )
                        )
                    }
                }
            }

            val introObj = root.optJSONObject("intro")
            val outroObj = root.optJSONObject("outro")
            val tag = if (isDub) "DUB" else "SUB"
            val langTitle = if (isDub) "English Dub" else "Japanese Sub"

            val stream = StreamSource(
                quality = "1080p",
                format = "HLS",
                url = m3u8Url,
                headers = mapOf(
                    "Referer" to "$megaPlayBase/",
                    "Origin" to megaPlayBase,
                    "User-Agent" to userAgent
                ),
                directFile = false,
                label = "[$tag] Anikoto Auto HLS",
                provider = "anikoto",
                audioLangs = langTitle,
                mirrorName = "Anikoto"
            )

            MegaPlayBundle(
                embedUrl = embedUrl,
                streams = listOf(stream),
                subtitles = subtitles,
                thumbnailsVttUrl = thumbnailsVtt,
                introStartSec = introObj?.optInt("start")?.takeIf { it >= 0 },
                introEndSec = introObj?.optInt("end")?.takeIf { it > 0 },
                outroStartSec = outroObj?.optInt("start")?.takeIf { it >= 0 },
                outroEndSec = outroObj?.optInt("end")?.takeIf { it > 0 }
            )
        } catch (_: Exception) {
            MegaPlayBundle()
        }
    }

    private fun decryptSourceEnc(enc: String): String? {
        return try {
            var b64 = enc.replace('-', '+').replace('_', '/')
            val rem = b64.length % 4
            if (rem != 0) {
                b64 += "=".repeat(4 - rem)
            }
            val cipherBytes = Base64.decode(b64, Base64.DEFAULT)
            val keyBytes = ByteArray(32)
            val rawKey = sourceEncKey.toByteArray(Charsets.UTF_8)
            System.arraycopy(rawKey, 0, keyBytes, 0, minOf(rawKey.size, 32))
            val ivBytes = sourceEncIv.toByteArray(Charsets.UTF_8).copyOf(16)
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                IvParameterSpec(ivBytes)
            )
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun findAnikotoEmbedUrl(
        anilistId: Int?,
        malId: Int?,
        title: String?,
        episodeNumber: Int,
        type: String
    ): String? {
        val seriesId = findAnikotoSeriesId(anilistId, malId, title) ?: return null
        val episodes = fetchSeriesEpisodes(seriesId) ?: return null
        for (i in 0 until episodes.length()) {
            val ep = episodes.optJSONObject(i) ?: continue
            if (ep.optInt("number", -1) != episodeNumber) continue
            val embedObj = ep.optJSONObject("embed_url")
            val directEmbed = embedObj?.optString(type, "")?.takeIf { it.isNotBlank() }
            if (!directEmbed.isNullOrBlank()) return directEmbed
            val embedId = ep.optString("episode_embed_id", "").trim()
            if (embedId.isNotBlank()) {
                return "$megaPlayBase/stream/s-2/$embedId/$type"
            }
        }
        return null
    }

    private fun findAnikotoSeriesId(
        anilistId: Int?,
        malId: Int?,
        title: String?
    ): Int? {
        val recent = fetchRecentAnime() ?: return null
        val aniStr = anilistId?.toString()
        val malStr = malId?.toString()
        val normalizedTitle = title?.trim()?.lowercase()?.replace(Regex("""[^a-z0-9]"""), "")

        for (i in 0 until recent.length()) {
            val item = recent.optJSONObject(i) ?: continue
            if (!aniStr.isNullOrBlank() && item.optString("ani_id") == aniStr) {
                return item.optInt("id", -1).takeIf { it > 0 }
            }
            if (!malStr.isNullOrBlank() && item.optString("mal_id") == malStr) {
                return item.optInt("id", -1).takeIf { it > 0 }
            }
        }

        if (!normalizedTitle.isNullOrBlank()) {
            for (i in 0 until recent.length()) {
                val item = recent.optJSONObject(i) ?: continue
                val candidates = listOf(
                    item.optString("title", ""),
                    item.optString("alternative", ""),
                    item.optString("titles", "")
                )
                for (c in candidates) {
                    val norm = c.trim().lowercase().replace(Regex("""[^a-z0-9]"""), "")
                    if (norm.isNotBlank() && (norm == normalizedTitle || norm.contains(normalizedTitle) || normalizedTitle.contains(norm))) {
                        return item.optInt("id", -1).takeIf { it > 0 }
                    }
                }
            }
        }
        return null
    }

    private fun fetchRecentAnime(): JSONArray? {
        val now = System.currentTimeMillis()
        val cached = recentCache
        if (cached != null && now - cached.first < 15 * 60_000L) {
            return cached.second
        }
        return try {
            val req = Request.Builder()
                .url("$anikotoApiBase/recent-anime?page=1&per_page=100")
                .header("User-Agent", userAgent)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) return null
                val arr = json.optJSONArray("data") ?: return null
                recentCache = Pair(now, arr)
                arr
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchSeriesEpisodes(seriesId: Int): JSONArray? {
        synchronized(seriesEpisodesCache) {
            seriesEpisodesCache[seriesId]?.let { return it }
        }
        return try {
            val req = Request.Builder()
                .url("$anikotoApiBase/series/$seriesId")
                .header("User-Agent", userAgent)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) return null
                val eps = json.optJSONObject("data")?.optJSONArray("episodes") ?: return null
                synchronized(seriesEpisodesCache) {
                    seriesEpisodesCache[seriesId] = eps
                }
                eps
            }
        } catch (_: Exception) {
            null
        }
    }
}
