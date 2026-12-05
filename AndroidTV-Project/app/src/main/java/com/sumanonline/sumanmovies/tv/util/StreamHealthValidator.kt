package com.sumanonline.sumanmovies.tv.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object StreamHealthValidator {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val healthCache = ConcurrentHashMap<String, Boolean>()
    private val verifiedPixelDrainCache = ConcurrentHashMap<String, String>()

    private val nonMediaExtensions = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg",
        "txt", "srt", "vtt", "ass", "ssa", "sub",
        "zip", "rar", "7z", "tar", "gz",
        "html", "htm", "json", "xml", "pdf", "exe", "apk"
    )

    private val mediaExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "ts", "flv", "3gp", "m3u8"
    )

    fun extractPixelDrainId(url: String): String? {
        val trimmed = url.trim()
        if (!trimmed.contains("pixeldrain.com", ignoreCase = true) &&
            !trimmed.contains("pixeldrain.dev", ignoreCase = true)
        ) {
            return null
        }
        return Regex("""pixeldrain\.(?:com|dev)/(?:u|api/file)/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
            .find(trimmed)
            ?.groupValues
            ?.get(1)
            ?.takeIf { it.isNotBlank() }
    }

    fun normalizeDirectUrl(url: String): String {
        val trimmed = url.trim()
        val fileId = extractPixelDrainId(trimmed)
        if (fileId != null) {
            val host = if (trimmed.contains("pixeldrain.dev", ignoreCase = true)) "pixeldrain.dev" else "pixeldrain.dev"
            return "https://$host/api/file/$fileId?download"
        }
        return trimmed
    }

    suspend fun verifyPixelDrainMediaUrl(url: String): String? = withContext(Dispatchers.IO) {
        val fileId = extractPixelDrainId(url) ?: return@withContext null
        verifiedPixelDrainCache[fileId]?.let { cached ->
            return@withContext cached.ifBlank { null }
        }

        val hosts = if (url.contains("pixeldrain.com", ignoreCase = true)) {
            listOf("pixeldrain.dev", "pixeldrain.com")
        } else {
            listOf("pixeldrain.dev", "pixeldrain.com")
        }

        for (host in hosts) {
            val verifiedUrl = checkPixelDrainHost(host, fileId)
            if (verifiedUrl != null) {
                verifiedPixelDrainCache[fileId] = verifiedUrl
                healthCache[verifiedUrl] = true
                healthCache[url.trim()] = true
                return@withContext verifiedUrl
            }
        }

        verifiedPixelDrainCache[fileId] = ""
        healthCache[url.trim()] = false
        null
    }

    private fun checkPixelDrainHost(host: String, fileId: String): String? {
        val infoUrl = "https://$host/api/file/$fileId/info"
        val downloadUrl = "https://$host/api/file/$fileId?download"
        try {
            val infoReq = Request.Builder()
                .url(infoUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                .build()

            client.newCall(infoReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                if (!json.optBoolean("success", true)) return null
                val canDownload = if (json.has("can_download")) json.optBoolean("can_download", true) else true
                if (!canDownload) return null
                val availability = json.optString("availability", "").lowercase()
                if (availability.contains("limit") || availability.contains("captcha") || availability.contains("not_found")) {
                    return null
                }

                val name = json.optString("name", "").trim()
                val mime = json.optString("mime_type", "").lowercase()
                val size = json.optLong("size", 0L)

                if (size in 1L..500_000L) return null

                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext.isNotBlank() && nonMediaExtensions.contains(ext)) {
                    return null
                }

                val isMediaMime = mime.startsWith("video/") ||
                    mime.startsWith("audio/") ||
                    mime.contains("octet-stream") ||
                    mime.contains("matroska") ||
                    mime.contains("mp4")
                val isMediaExt = ext.isNotBlank() && mediaExtensions.contains(ext)

                if (!isMediaMime && !isMediaExt) {
                    return null
                }
            }

            return if (checkUrlDirect(downloadUrl, emptyMap())) downloadUrl else null
        } catch (_: Exception) {
            return null
        }
    }

    suspend fun isStreamableMediaUrl(url: String, headers: Map<String, String> = emptyMap()): Boolean = withContext(Dispatchers.IO) {
        if (extractPixelDrainId(url) != null) {
            return@withContext verifyPixelDrainMediaUrl(url) != null
        }

        val normalized = normalizeDirectUrl(url)
        if (normalized.isBlank() || !normalized.startsWith("http")) return@withContext false

        healthCache[normalized]?.let { return@withContext it }

        val isValid = checkUrlDirect(normalized, headers)
        healthCache[normalized] = isValid
        healthCache[url.trim()] = isValid
        isValid
    }

    private fun checkUrlDirect(url: String, headers: Map<String, String>): Boolean {
        return try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                .header("Range", "bytes=0-1024")

            headers.forEach { (k, v) ->
                if (!k.equals("Range", ignoreCase = true)) {
                    reqBuilder.header(k, v)
                }
            }

            val response = client.newCall(reqBuilder.build()).execute()
            response.use { resp ->
                val code = resp.code
                if (code !in 200..299 && code != 206) {
                    return false
                }

                val contentType = resp.header("Content-Type")?.lowercase() ?: ""
                if (contentType.contains("application/json") ||
                    contentType.contains("text/html") ||
                    contentType.contains("text/plain") ||
                    contentType.startsWith("image/") ||
                    contentType.contains("application/zip") ||
                    contentType.contains("application/x-rar")
                ) {
                    return false
                }

                val contentDisposition = resp.header("Content-Disposition")?.lowercase() ?: ""
                val hasMediaDisposition = mediaExtensions.any { contentDisposition.contains(".$it") }
                val hasNonMediaDisposition = nonMediaExtensions.any { contentDisposition.contains(".$it") }
                if (hasNonMediaDisposition) {
                    return false
                }

                val pathLower = url.substringBefore("?").lowercase()
                val pathHasMediaExt = mediaExtensions.any { pathLower.endsWith(".$it") }
                val pathHasNonMediaExt = nonMediaExtensions.any { pathLower.endsWith(".$it") }
                if (pathHasNonMediaExt) {
                    return false
                }

                val isMediaContent = contentType.contains("video/") ||
                    contentType.contains("octet-stream") ||
                    contentType.contains("application/x-matroska") ||
                    contentType.contains("mpegurl") ||
                    contentType.contains("audio/") ||
                    (contentType.isBlank() && (hasMediaDisposition || pathHasMediaExt))

                if (!isMediaContent && !hasMediaDisposition) {
                    return false
                }

                val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                if (contentLength in 1..2048 && (contentType.contains("text/") || contentType.contains("json"))) {
                    return false
                }

                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun markHealth(url: String, isOnline: Boolean) {
        val norm = normalizeDirectUrl(url)
        healthCache[norm] = isOnline
        healthCache[url.trim()] = isOnline
    }

    fun getCachedHealth(url: String): Boolean? {
        val norm = normalizeDirectUrl(url)
        return healthCache[norm] ?: healthCache[url.trim()]
    }
}
