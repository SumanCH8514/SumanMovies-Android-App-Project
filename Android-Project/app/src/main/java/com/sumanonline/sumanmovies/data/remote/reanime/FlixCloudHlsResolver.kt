package com.sumanonline.sumanmovies.data.remote.reanime

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class FlixCloudV2Metadata(
    val filename: String?,
    val resolution: String,
    val sizeHuman: String,
    val thumbnailUrl: String?,
    val format: String,
    val fileId: String?,
    val baseHost: String?,
    val token: String?,
    val downloadDisabled: Boolean = false
)

data class FlixCloudHlsResult(
    val masterM3u8Url: String,
    val subtitles: List<SubtitleTrack>,
    val thumbnailsVttUrl: String?,
    val headers: Map<String, String> = emptyMap()
)

object FlixCloudHlsResolver {

    private val cachedHlsResults = ConcurrentHashMap<String, Pair<Long, FlixCloudHlsResult>>()
    private val cachedMetadata = ConcurrentHashMap<String, Pair<Long, FlixCloudV2Metadata>>()
    private val cachedDirectUrls = ConcurrentHashMap<String, Pair<Long, String>>()
    private val expRegex = Regex("""[?&]exp=(\d+)""")
    private const val CACHE_TTL_MS = 2 * 60 * 1000L
    private const val META_CACHE_TTL_MS = 90 * 1000L
    private const val DIRECT_CACHE_TTL_MS = 60 * 1000L
    private const val DIRECT_EXP_MARGIN_SEC = 45L
    private const val DEFAULT_RATE_LIMIT_COOLDOWN_MS = 30 * 1000L

    @Volatile
    private var rateLimitedUntilMs: Long = 0L

    fun isRateLimited(): Boolean {
        return System.currentTimeMillis() < rateLimitedUntilMs
    }

    fun getCachedHls(accessId: String): FlixCloudHlsResult? {
        if (accessId.isBlank()) return null
        val entry = cachedHlsResults[accessId] ?: return null
        return if (System.currentTimeMillis() - entry.first < CACHE_TTL_MS) entry.second else null
    }

    private fun recordRateLimit(retryAfterHeader: String?) {
        val retryAfterSec = retryAfterHeader?.trim()?.toLongOrNull()?.coerceIn(5L, 120L)
        val cooldownMs = if (retryAfterSec != null) retryAfterSec * 1000L else DEFAULT_RATE_LIMIT_COOLDOWN_MS
        val target = System.currentTimeMillis() + cooldownMs
        if (target > rateLimitedUntilMs) {
            rateLimitedUntilMs = target
        }
    }

    private fun isDirectUrlFresh(url: String): Boolean {
        val match = expRegex.find(url) ?: return true
        val expSec = match.groupValues[1].toLongOrNull() ?: return true
        val nowSec = System.currentTimeMillis() / 1000L
        return (expSec - nowSec) > DIRECT_EXP_MARGIN_SEC
    }

    fun invalidateCache(accessId: String) {
        if (accessId.isNotBlank()) {
            cachedHlsResults.remove(accessId)
            cachedMetadata.remove(accessId)
            cachedDirectUrls.remove(accessId)
        }
    }

    fun fetchMetadataV2(
        client: OkHttpClient,
        accessId: String,
        userAgent: String,
        probeTracker: ProviderProbeTracker? = null,
        forceRefresh: Boolean = false
    ): FlixCloudV2Metadata? {
        if (!forceRefresh) {
            cachedMetadata[accessId]?.let { (ts, cached) ->
                if (System.currentTimeMillis() - ts < META_CACHE_TTL_MS) {
                    return cached
                }
            }
        }
        if (isRateLimited()) {
            return cachedMetadata[accessId]?.second
        }
        val metaUrl = "https://flixcloud.cc/d/$accessId/__data.json?v=2&x-appkit-invalidated=01"
        val request = Request.Builder()
            .url(metaUrl)
            .header("Referer", "https://flixcloud.cc/d/$accessId?v=2")
            .header("User-Agent", userAgent)
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (resp.code == 429) {
                    recordRateLimit(resp.header("Retry-After"))
                }
                val str = resp.body?.string()
                probeTracker?.recordStreamResponse(resp.code, str, "flixcloud.cc")
                if (!resp.isSuccessful || str.isNullOrBlank()) return null

                val root = JsonParser.parseString(str).asJsonObject
                val nodes = root.getAsJsonArray("nodes") ?: return null
                if (nodes.size() < 2) return null
                val node1 = nodes[1].takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val dataArr = node1.getAsJsonArray("data") ?: return null

                var baseHost: String? = null
                var token: String? = null
                var downloadDisabled = false
                var fileId: String? = null
                var filename: String? = null
                var resolution = "1080p"
                var sizeHuman = ""
                var thumbnailUrl: String? = null
                var format = ""

                for (elem in dataArr) {
                    if (!elem.isJsonObject) continue
                    val obj = elem.asJsonObject
                    if (obj.has("base") && obj.has("token")) {
                        baseHost = dataArr.stringAt(obj.get("base"))?.trimEnd('/') ?: baseHost
                        token = dataArr.stringAt(obj.get("token")) ?: token
                        downloadDisabled = dataArr.boolAt(obj.get("disabled")) ?: downloadDisabled
                    }
                    if (obj.has("fileId") && obj.has("filename")) {
                        fileId = dataArr.stringAt(obj.get("fileId")) ?: fileId
                        filename = dataArr.stringAt(obj.get("filename")) ?: filename
                        resolution = dataArr.stringAt(obj.get("resolution")) ?: resolution
                        sizeHuman = dataArr.stringAt(obj.get("sizeHuman"))
                            ?: dataArr.stringAt(obj.get("size"))
                            ?: sizeHuman
                        thumbnailUrl = dataArr.stringAt(obj.get("thumbnailUrl")) ?: thumbnailUrl
                        format = dataArr.stringAt(obj.get("format")) ?: format
                    }
                }

                if (baseHost == null || token == null || fileId == null) {
                    for (elem in dataArr) {
                        if (!elem.isJsonPrimitive) continue
                        val v = elem.asString
                        if (thumbnailUrl == null && v.contains("/thumbnail/")) {
                            thumbnailUrl = v
                        }
                        if (baseHost == null && v.startsWith("https://") && !v.contains("/thumbnail") && !v.contains("/e/")) {
                            baseHost = v.trimEnd('/')
                        }
                        if (token == null && v.startsWith("eyJ") && v.contains(".")) {
                            token = v
                        }
                        if (fileId == null && v.matches(Regex("^[0-9a-fA-F-]{36}$"))) {
                            fileId = v
                        }
                        if (filename == null && (v.endsWith(".mkv", ignoreCase = true) || v.endsWith(".mp4", ignoreCase = true))) {
                            filename = v
                        }
                    }
                }

                if (sizeHuman.isBlank()) {
                    for (elem in dataArr) {
                        if (!elem.isJsonPrimitive) continue
                        val v = elem.asString.trim()
                        if (v.matches(Regex("""^\d+(?:\.\d+)?\s*(?:GB|MB|GiB|MiB)$""", RegexOption.IGNORE_CASE))) {
                            sizeHuman = v.uppercase()
                            break
                        }
                    }
                }

                val metadata = FlixCloudV2Metadata(
                    filename = filename,
                    resolution = resolution,
                    sizeHuman = sizeHuman,
                    thumbnailUrl = thumbnailUrl,
                    format = format,
                    fileId = fileId,
                    baseHost = baseHost,
                    token = token,
                    downloadDisabled = downloadDisabled
                )
                cachedMetadata[accessId] = System.currentTimeMillis() to metadata
                metadata
            }
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            null
        }
    }

    private fun JsonArray.stringAt(idxElem: JsonElement?): String? {
        val idx = idxElem?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt ?: return null
        if (idx !in 0 until size()) return null
        return this[idx].takeIf { it.isJsonPrimitive }?.asString
    }

    private fun JsonArray.boolAt(idxElem: JsonElement?): Boolean? {
        val idx = idxElem?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt ?: return null
        if (idx !in 0 until size()) return null
        val prim = this[idx].takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean } ?: return null
        return prim.asBoolean
    }

    fun resolveDirectDownloadUrl(
        redirectClient: OkHttpClient,
        accessId: String,
        meta: FlixCloudV2Metadata,
        userAgent: String,
        forceRefresh: Boolean = false
    ): String? {
        if (meta.downloadDisabled) return null
        if (!forceRefresh) {
            cachedDirectUrls[accessId]?.let { (ts, cachedUrl) ->
                if (System.currentTimeMillis() - ts < DIRECT_CACHE_TTL_MS && isDirectUrlFresh(cachedUrl)) {
                    return cachedUrl
                }
            }
        }
        if (isRateLimited()) {
            return cachedDirectUrls[accessId]?.second?.takeIf { isDirectUrlFresh(it) }
        }
        val baseHost = meta.baseHost?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: return null
        val fileId = meta.fileId?.takeIf { it.isNotBlank() } ?: return null
        val token = meta.token?.takeIf { it.isNotBlank() } ?: return null

        return try {
            val downloadUrl = "$baseHost/download/$fileId?token=${URLEncoder.encode(token, "UTF-8")}"
            val dlRequest = Request.Builder()
                .url(downloadUrl)
                .header("Referer", "https://flixcloud.cc/d/$accessId?v=2")
                .header("User-Agent", userAgent)
                .header("Range", "bytes=0-0")
                .build()

            val resolved = redirectClient.newCall(dlRequest).execute().use { dlResp ->
                if (dlResp.code == 429) {
                    recordRateLimit(dlResp.header("Retry-After"))
                    return@use null
                }
                when (dlResp.code) {
                    in 300..399 -> {
                        val loc = dlResp.header("Location")?.trim()?.takeIf { it.isNotBlank() } ?: return@use null
                        dlResp.request.url.resolve(loc)?.toString() ?: loc
                    }
                    200, 206 -> downloadUrl
                    else -> null
                }
            }
            if (!resolved.isNullOrBlank()) {
                cachedDirectUrls[accessId] = System.currentTimeMillis() to resolved
                StreamHealthValidator.markHealth(resolved, true)
            }
            resolved
        } catch (_: Exception) {
            null
        }
    }

    fun resolveFreshDirectDownloadUrl(
        client: OkHttpClient,
        redirectClient: OkHttpClient,
        accessId: String,
        userAgent: String
    ): String? {
        if (isRateLimited()) {
            return cachedDirectUrls[accessId]?.second?.takeIf { isDirectUrlFresh(it) }
        }
        val meta = fetchMetadataV2(client, accessId, userAgent, forceRefresh = true) ?: return null
        return resolveDirectDownloadUrl(redirectClient, accessId, meta, userAgent, forceRefresh = true)
    }

    fun parseEmbedSubtitlesAndVtt(
        client: OkHttpClient,
        accessId: String,
        userAgent: String
    ): Pair<List<SubtitleTrack>, String?> {
        val embedUrl = "https://flixcloud.cc/e/$accessId?v=2&autoplay=true"
        val req = Request.Builder()
            .url(embedUrl)
            .header("Referer", "https://flixcloud.cc/d/$accessId?v=2")
            .header("User-Agent", userAgent)
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return Pair(emptyList(), null)
                val html = resp.body?.string() ?: return Pair(emptyList(), null)

                val subtitles = mutableListOf<SubtitleTrack>()
                val subBlockMatch = Regex("""subtitles\s*:\s*\[([\s\S]*?)\]""").find(html)
                if (subBlockMatch != null) {
                    val block = subBlockMatch.groupValues[1]
                    val itemRegex = Regex("""\{([^}]+)\}""")
                    var idx = 0
                    for (m in itemRegex.findAll(block)) {
                        val objStr = m.groupValues[1]
                        val url = Regex("""url\s*:\s*["']([^"']+)["']""").find(objStr)?.groupValues?.get(1)?.replace("\\/", "/") ?: continue
                        val language = Regex("""language\s*:\s*["']([^"']+)["']""").find(objStr)?.groupValues?.get(1) ?: "Track ${idx + 1}"
                        val format = Regex("""format\s*:\s*["']([^"']+)["']""").find(objStr)?.groupValues?.get(1)
                            ?: url.substringAfterLast('.', "ass").substringBefore('?')
                        val langCode = extractLangCode(language, url)
                        subtitles.add(
                            SubtitleTrack(
                                id = "flix_sub_${idx++}",
                                language = langCode,
                                label = language,
                                url = url,
                                format = format.lowercase()
                            )
                        )
                    }
                }

                val sortedSubtitles = subtitles.sortedWith(
                    compareByDescending<SubtitleTrack> {
                        it.language.equals("en", ignoreCase = true) && !it.label.contains("Forced", ignoreCase = true)
                    }.thenByDescending {
                        it.language.equals("en", ignoreCase = true)
                    }
                )

                val vttUrl = Regex("""thumbnails_vtt\s*:\s*["'](https?://[^"']+)["']""")
                    .find(html)?.groupValues?.get(1)?.replace("\\/", "/")

                Pair(sortedSubtitles, vttUrl)
            }
        } catch (_: Exception) {
            Pair(emptyList(), null)
        }
    }

    private fun extractLangCode(label: String, url: String): String {
        val lower = label.lowercase()
        return when {
            lower.contains("english") -> "en"
            lower.contains("japanese") -> "ja"
            lower.contains("spanish") -> "es"
            lower.contains("french") -> "fr"
            lower.contains("german") -> "de"
            lower.contains("italian") -> "it"
            lower.contains("portuguese") -> "pt"
            lower.contains("russian") -> "ru"
            lower.contains("arabic") -> "ar"
            lower.contains("polish") -> "pl"
            lower.contains("hindi") -> "hi"
            else -> Regex("""_([a-z]{2,3})_\d+\.""").find(url)?.groupValues?.get(1) ?: "en"
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun resolveHlsPlayback(
        client: OkHttpClient,
        accessId: String,
        userAgent: String,
        preParsedSubsAndVtt: Pair<List<SubtitleTrack>, String?>? = null
    ): FlixCloudHlsResult? {
        cachedHlsResults[accessId]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                return cached
            }
        }

        val (subtitles, vttFromHtml) = preParsedSubsAndVtt ?: withContext(Dispatchers.IO) {
            parseEmbedSubtitlesAndVtt(client, accessId, userAgent)
        }

        val masterDeferred = CompletableDeferred<Triple<String, String?, Map<String, String>>>()
        var capturedVtt = vttFromHtml

        withContext(Dispatchers.Main) {
            var webView: WebView? = null
            var hostDecorView: ViewGroup? = null
            try {
                val app = SumanMoviesApp.get()
                val activity = app.getCurrentActivity()
                hostDecorView = activity?.window?.decorView as? ViewGroup
                val webContext = activity ?: app
                webView = WebView(webContext).apply {
                    alpha = 0f
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.userAgentString = userAgent

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val u = request?.url?.toString() ?: return true
                            return !(u.contains("flixcloud.cc", ignoreCase = true) || u.contains("reanime.wtf", ignoreCase = true))
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): android.webkit.WebResourceResponse? {
                            val reqUrl = request?.url?.toString() ?: return null
                            if (reqUrl.contains("thumbnails_vtt", ignoreCase = true) && capturedVtt == null) {
                                capturedVtt = reqUrl
                            }
                            if (reqUrl.startsWith("http") && reqUrl.contains("master.m3u8", ignoreCase = true)) {
                                if (!masterDeferred.isCompleted) {
                                    val capturedHeaders = LinkedHashMap<String, String>()
                                    request?.requestHeaders?.forEach { (k, v) ->
                                        if (!k.equals("Host", ignoreCase = true) &&
                                            !k.equals("Accept-Encoding", ignoreCase = true) &&
                                            !k.equals("Content-Length", ignoreCase = true) &&
                                            v.isNotBlank()
                                        ) {
                                            capturedHeaders[k] = v
                                        }
                                    }
                                    val cookies = try {
                                        val c1 = cookieManager.getCookie(reqUrl).orEmpty()
                                        val c2 = cookieManager.getCookie("https://flixcloud.cc").orEmpty()
                                        listOf(c1, c2).filter { it.isNotBlank() }.distinct().joinToString("; ")
                                    } catch (_: Exception) {
                                        ""
                                    }
                                    if (cookies.isNotBlank() && !capturedHeaders.containsKey("Cookie")) {
                                        capturedHeaders["Cookie"] = cookies
                                    }
                                    if (!capturedHeaders.containsKey("Referer")) {
                                        capturedHeaders["Referer"] = "https://flixcloud.cc/"
                                    }
                                    if (!capturedHeaders.containsKey("Origin")) {
                                        capturedHeaders["Origin"] = "https://flixcloud.cc"
                                    }
                                    if (!capturedHeaders.containsKey("User-Agent")) {
                                        capturedHeaders["User-Agent"] = userAgent
                                    }
                                    masterDeferred.complete(Triple(reqUrl, capturedVtt, capturedHeaders))
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!masterDeferred.isCompleted) {
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                        try {
                                            var btn = document.querySelector('.art-control-play, .art-video-player, video');
                                            if (btn && btn.click) btn.click();
                                        } catch (e) {}
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            }
                        }
                    }
                    hostDecorView?.addView(this, ViewGroup.LayoutParams(1, 1))
                    val targetUrl = "https://flixcloud.cc/e/$accessId?v=2&autoplay=true"
                    val framedHtml = """
                        <!DOCTYPE html>
                        <html>
                        <head><meta name="viewport" content="width=device-width,initial-scale=1"></head>
                        <body style="margin:0;padding:0;background:#000;overflow:hidden;">
                        <iframe src="$targetUrl" allow="autoplay; fullscreen; encrypted-media" style="width:100vw;height:100vh;border:0;"></iframe>
                        </body>
                        </html>
                    """.trimIndent()
                    loadDataWithBaseURL(
                        com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("ReAnime", "https://reanime.wtf", keepTrailingSlash = true),
                        framedHtml,
                        "text/html",
                        "utf-8",
                        null
                    )
                }

                withTimeoutOrNull(14_000L) {
                    masterDeferred.await()
                }
            } catch (_: Exception) {
                null
            } finally {
                try {
                    if (webView != null) {
                        hostDecorView?.removeView(webView)
                    }
                    webView?.stopLoading()
                    webView?.destroy()
                } catch (_: Exception) {}
            }
        }

        val resolved = if (masterDeferred.isCompleted) {
            val (m3u8, vtt, hdrs) = masterDeferred.getCompleted()
            FlixCloudHlsResult(
                masterM3u8Url = m3u8,
                subtitles = subtitles,
                thumbnailsVttUrl = vtt ?: capturedVtt,
                headers = hdrs
            )
        } else {
            null
        }

        if (resolved != null) {
            cachedHlsResults[accessId] = System.currentTimeMillis() to resolved
        }

        return resolved
    }
}
