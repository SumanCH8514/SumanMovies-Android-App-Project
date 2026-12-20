package com.sumanonline.sumanmovies.data.remote.allmovieshub

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

internal data class DirectFileMetadata(val name: String?, val bytes: Long?) {
    val size: String? get() = bytes?.let {
        when {
            it >= 1L.shl(30) -> String.format(Locale.US, "%.2f GiB", it / 1073741824.0)
            it >= 1L.shl(20) -> String.format(Locale.US, "%.1f MiB", it / 1048576.0)
            it >= 1024 -> String.format(Locale.US, "%.1f KiB", it / 1024.0)
            else -> "$it B"
        }
    }
}

internal object DirectFileProbe {
    private val client = OkHttpClient.Builder().callTimeout(6, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).build()
    private val slots = Semaphore(4)
    private val extended = Regex("""(?i)(?:^|;)\s*filename\*\s*=\s*"?UTF-8'[^']*'([^";]+)""")
    private val regular = Regex("""(?i)(?:^|;)\s*filename\s*=\s*(?:"([^"]+)"|([^;]+))""")
    private val total = Regex("""(?i)bytes\s+\d+-\d+/(\d+)""")

    internal fun filename(disposition: String?): String? {
        val value = disposition ?: return null
        val encoded = extended.find(value)?.groupValues?.get(1)
        val decoded = encoded?.let {
            runCatching { URLDecoder.decode(it.replace("+", "%2B"), "UTF-8") }.getOrNull()
        }
        val raw = decoded ?: regular.find(value)?.groupValues?.let { it[1].ifBlank { it[2] } }
        return raw?.substringAfterLast('/')?.substringAfterLast('\\')
            ?.filterNot { it.isISOControl() || it in '\u202A'..'\u202E' }?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun hint(url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        return filename(parsed.queryParameter("response-content-disposition"))
            ?: parsed.pathSegments.lastOrNull()?.takeIf {
                it.contains('.') && !it.equals("video.mp4", true) &&
                    it.substringAfterLast('.').lowercase() in setOf("mp4", "mkv", "webm", "avi", "mov")
            }
    }

    // A 206 Content-Length describes the requested fragment, never the whole movie.
    internal fun byteCount(code: Int, range: String?, length: String?): Long? = when (code) {
        206 -> total.matchEntire(range.orEmpty().trim())?.groupValues?.get(1)?.toLongOrNull()
        200 -> length?.toLongOrNull()
        else -> null
    }?.takeIf { it > 0 }

    suspend fun lookup(url: String, headers: Map<String, String>): DirectFileMetadata? = slots.withPermit {
        val parsed = url.toHttpUrlOrNull() ?: return@withPermit null
        if (!parsed.isHttps) return@withPermit null
        val base = Request.Builder().url(parsed).apply {
            headers.forEach { (key, value) -> if (!key.startsWith("__")) header(key, value) }
        }.header("Accept-Encoding", "identity").header("Cache-Control", "no-cache")
        // R2 signatures may only authorize GET. Close the body immediately even if Range was ignored.
        val result = probe(base.header("Range", "bytes=0-0").build())
        if (result?.bytes != null) return@withPermit result
        val head = probe(base.removeHeader("Range").head().build())
        DirectFileMetadata(result?.name ?: head?.name, head?.bytes)
    }

    private suspend fun probe(request: Request): DirectFileMetadata? = suspendCancellableCoroutine { wait ->
        val call = client.newCall(request)
        wait.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = wait.resume(null)

            override fun onResponse(call: Call, response: Response) {
                val result = response.use {
                    val type = it.header("Content-Type").orEmpty().lowercase()
                    if (!it.isSuccessful || type.startsWith("text/") || type.contains("json") ||
                        type.contains("xml") || type.startsWith("image/")) return@use null
                    DirectFileMetadata(
                        filename(it.header("Content-Disposition")) ?: hint(it.request.url.toString()),
                        byteCount(it.code, it.header("Content-Range"), it.header("Content-Length"))
                    )
                }
                wait.resume(result)
            }
        })
    }
}
