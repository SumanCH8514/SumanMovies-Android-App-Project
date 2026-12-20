package com.sumanonline.sumanmovies.data.remote.allmovieshub

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.StreamSource
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.nodes.Document
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

internal object AllMoviesHls {
    private val http = OkHttpClient.Builder().callTimeout(4, TimeUnit.SECONDS)
        .followRedirects(false).build()
    private val playerSlot = Semaphore(1)
    private val imdb = Regex("""\bDLE_IMDB_ID\s*=\s*["'](tt\d+)["']""")
    private val playerHosts = setOf("salov447hev.com", "gufin435siv.com")
    private val heights = Regex("""RESOLUTION=\d+x(\d+)""")
    private val audioName = Regex("""(?:^|,)(?:NAME|LANGUAGE)="([^"]+)""" + "\"")
    private data class Candidate(val url: HttpUrl, val headers: Map<String, String>)

    private fun mediaHost(host: String, providerHost: String?) = host == "limtx454mso.com" ||
        host.endsWith(".limtx454mso.com") || host in playerHosts ||
        host == "bollydrive.bond" || host == providerHost

    internal fun hasPlayer(doc: Document): Boolean = embeddedId(doc) != null ||
        doc.select("video[src], video source[src], source[type*=mpegurl], iframe[src]").any {
            val url = it.absUrl("src").toHttpUrlOrNull()
            url != null && url.isHttps && mediaHost(url.host, doc.location().toHttpUrlOrNull()?.host) &&
                (url.encodedPath.endsWith(".m3u8", true) || url.host in playerHosts)
        }

    internal fun embeddedId(doc: Document): String? {
        if (doc.select("script[src*=bd-photos-player.js]").isEmpty()) return null
        return doc.select("script:not([src])").firstNotNullOfOrNull {
            imdb.find(it.data())?.groupValues?.get(1)
        }
    }

    internal fun manifest(url: String, body: String, headers: Map<String, String>): StreamSource? {
        val lines = body.removePrefix("\uFEFF").lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.firstOrNull() != "#EXTM3U") return null
        val master = lines.any { it.startsWith("#EXT-X-STREAM-INF:") }
        if (!master && (!lines.any { it.startsWith("#EXTINF:") } ||
                !lines.any { it.startsWith("#EXT-X-TARGETDURATION:") })) return null
        if (lines.none { !it.startsWith("#") && !it.startsWith("<") }) return null
        val audio = lines.filter { it.startsWith("#EXT-X-MEDIA:") && it.contains("TYPE=AUDIO") }
            .mapNotNull { audioName.find(it)?.groupValues?.get(1) }.distinct()
        val maxHeight = heights.findAll(body).mapNotNull { it.groupValues[1].toIntOrNull() }.maxOrNull()
        val quality = maxHeight?.let { "Auto (up to " + it + "p)" } ?: if (master) "Auto" else "HLS"
        // Preserve the master, including alternate audio groups, for Media3.
        return StreamSource(
            url = url, format = "HLS", quality = quality, category = "Online • HLS",
            provider = "allmovieshub", directFile = false, headers = headers,
            label = "AllMoviesHub • Online HLS", mirrorName = "Online HLS",
            audioLangs = audio.joinToString(", ").ifBlank { null }
        )
    }

    private fun fetch(url: HttpUrl, headers: Map<String, String>): String? {
        val request = Request.Builder().url(url).apply {
            headers.forEach { (key, value) -> header(key, value) }
        }.build()
        return http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.peekBody(512L * 1024)
            if (body.contentLength() >= 512L * 1024) null else body.string()
        }
    }

    @Volatile private var playerBase: Pair<Long, HttpUrl>? = null

    private fun configuredPlayer(id: String): HttpUrl? {
        val cached = playerBase
        if (cached != null && System.nanoTime() - cached.first < TimeUnit.MINUTES.toNanos(10)) {
            return cached.second.resolve(id)
        }
        val health = "https://bollydrive.bond/photos-stream-api.php?action=health".toHttpUrlOrNull() ?: return null
        val config = JsonParser.parseString(fetch(health, emptyMap()) ?: return null).asJsonObject
        if (config.get("imdb_enabled")?.asString !in listOf("1", "true")) return null
        val base = config.get("imdb_play_url")?.asString?.toHttpUrlOrNull() ?: return null
        if (!base.isHttps || base.host !in playerHosts || base.encodedPath != "/play/") return null
        playerBase = System.nanoTime() to base
        return base.resolve(id)
    }

    internal fun playerScope(doc: Document, season: Int, episode: Int) =
        if (season == 0) doc else doc.selectFirst("[data-season='$season'][data-episode='$episode']")

    suspend fun resolve(doc: Document, season: Int, episode: Int): StreamSource? = try {
        if (!hasPlayer(doc)) null else withTimeoutOrNull(10_000) {
            val scope = playerScope(doc, season, episode) ?: return@withTimeoutOrNull null
            val referer = doc.location()
            val source = scope.select("video[src], video source[src], source[type*=mpegurl]")
                .mapNotNull { it.absUrl("src").toHttpUrlOrNull() }
                .firstOrNull { it.isHttps && mediaHost(it.host, referer.toHttpUrlOrNull()?.host) && it.encodedPath.endsWith(".m3u8", true) }
            if (source != null) {
                val headers = mapOf("Referer" to referer)
                fetch(source, headers)?.let { manifest(source.toString(), it, headers) }
                    ?.let { return@withTimeoutOrNull it }
            }
            val frame = scope.select("iframe[src]").mapNotNull { it.absUrl("src").toHttpUrlOrNull() }
                .firstOrNull { it.isHttps && it.host in playerHosts && it.encodedPath.startsWith("/play/") }
                ?: if (season == 0) embeddedId(doc)?.let { configuredPlayer(it) } else null
            if (frame == null) return@withTimeoutOrNull null
            playerSlot.withPermit { observe(frame, referer) }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // A missing WebView, unavailable player or invalid playlist never removes direct links.
        null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun observe(frame: HttpUrl, referer: String): StreamSource? =
        withContext(Dispatchers.Main.immediate) {
            val app = SumanMoviesApp.get()
            val activity = app.getCurrentActivity() ?: return@withContext null
            val providerHost = referer.toHttpUrlOrNull()?.host
            val requests = Channel<Candidate>(8)
            val view = WebView(activity)
            try {
                view.settings.apply {
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptEnabled = true
                    javaScriptCanOpenWindowsAutomatically = false
                    mediaPlaybackRequiresUserGesture = true
                }
                view.webViewClient = object : WebViewClient() {
                    private fun blocked() = WebResourceResponse(
                        "text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0))
                    )

                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

                    override fun onReceivedHttpError(
                        view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse
                    ) {
                        if (request.isForMainFrame) requests.close()
                    }

                    override fun shouldInterceptRequest(
                        view: WebView, request: WebResourceRequest
                    ): WebResourceResponse? {
                        val url = request.url.toString().toHttpUrlOrNull() ?: return blocked()
                        if (!url.isHttps || url.port != 443 ||
                            (!mediaHost(url.host, providerHost) && url.host != "cdn.jsdelivr.net")) return blocked()
                        if (url.encodedPath.endsWith(".m3u8", true) && mediaHost(url.host, providerHost)) {
                            val headers = request.requestHeaders.filterKeys {
                                it.lowercase() in setOf("referer", "origin", "user-agent")
                            }
                            requests.trySend(Candidate(url, headers))
                        }
                        // Only observe playlist discovery; do not play the movie in the probe.
                        if (url.encodedPath.substringAfterLast('.').lowercase() in
                            setOf("ts", "m4s", "mp4", "aac", "m4a")) return blocked()
                        return null
                    }
                }
                view.loadUrl(frame.toString(), mapOf("Referer" to referer))
                val seen = mutableSetOf<HttpUrl>()
                var fallback: StreamSource? = null
                while (seen.size < 4) {
                    val candidate = if (fallback == null) requests.receiveCatching().getOrNull()
                        else withTimeoutOrNull(400) { requests.receiveCatching().getOrNull() }
                    if (candidate == null) break
                    if (!seen.add(candidate.url)) continue
                    val body = withContext(Dispatchers.IO) {
                        try { fetch(candidate.url, candidate.headers) } catch (_: java.io.IOException) { null }
                    } ?: continue
                    val stream = manifest(candidate.url.toString(), body, candidate.headers) ?: continue
                    if (body.contains("#EXT-X-STREAM-INF:")) return@withContext stream
                    if (fallback == null) fallback = stream
                }
                fallback
            } finally {
                requests.close()
                view.stopLoading()
                view.destroy()
            }
        }
}
