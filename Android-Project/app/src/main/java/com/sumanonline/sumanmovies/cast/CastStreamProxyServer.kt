package com.sumanonline.sumanmovies.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class CastStreamProxyServer(private val context: Context) {
    private data class ProxyTarget(
        val url: String,
        val headers: Map<String, String>,
        val isSubtitle: Boolean = false
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val targets = ConcurrentHashMap<String, ProxyTarget>()
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var executor: ExecutorService? = null

    @Volatile
    private var running = false

    @Volatile
    var hasClientConnected: Boolean = false
        private set

    val port: Int
        get() = serverSocket?.localPort ?: 0

    fun startIfNeeded(): Int {
        if (running && serverSocket != null && !serverSocket!!.isClosed) {
            return serverSocket!!.localPort
        }
        synchronized(this) {
            if (running && serverSocket != null && !serverSocket!!.isClosed) {
                return serverSocket!!.localPort
            }
            val socket = ServerSocket(0)
            serverSocket = socket
            executor = Executors.newCachedThreadPool()
            running = true
            acceptThread = Thread {
                while (running && !socket.isClosed) {
                    try {
                        val clientSocket = socket.accept()
                        executor?.execute { handleClient(clientSocket) }
                    } catch (_: Exception) {
                        if (!running || socket.isClosed) break
                    }
                }
            }.apply {
                isDaemon = true
                name = "CastStreamProxyAccept"
                start()
            }
            return socket.localPort
        }
    }

    fun registerMedia(url: String, headers: Map<String, String>): String? {
        val lanIp = getLocalLanIpv4() ?: return null
        val localPort = startIfNeeded()
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        targets[token] = ProxyTarget(url = url, headers = headers, isSubtitle = false)
        val ext = when {
            url.contains(".m3u8", ignoreCase = true) -> ".m3u8"
            url.contains(".mpd", ignoreCase = true) -> ".mpd"
            url.contains(".mkv", ignoreCase = true) -> ".mkv"
            else -> ".mp4"
        }
        return "http://$lanIp:$localPort/media/$token$ext"
    }

    fun registerSubtitle(url: String, headers: Map<String, String>): String? {
        val lanIp = getLocalLanIpv4() ?: return null
        val localPort = startIfNeeded()
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        targets[token] = ProxyTarget(url = url, headers = headers, isSubtitle = true)
        return "http://$lanIp:$localPort/sub/$token.vtt"
    }

    fun clearRegistrations() {
        targets.clear()
        hasClientConnected = false
    }

    fun stop() {
        running = false
        targets.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { executor?.shutdownNow() }
        executor = null
    }

    private fun handleClient(socket: Socket) {
        hasClientConnected = true
        socket.use { clientSock ->
            try {
                clientSock.soTimeout = 30_000
                val input = BufferedInputStream(clientSock.getInputStream())
                val output = BufferedOutputStream(clientSock.getOutputStream())

                val headerLines = readHttpRequestHeaders(input)
                if (headerLines.isEmpty()) return
                val requestLine = headerLines.first().split(" ")
                if (requestLine.size < 2) return
                val method = requestLine[0].uppercase()
                val rawPath = requestLine[1].substringBefore("?")

                if (method == "OPTIONS") {
                    writeCorsPreflight(output)
                    return
                }

                val reqHeaders = mutableMapOf<String, String>()
                for (i in 1 until headerLines.size) {
                    val line = headerLines[i]
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        reqHeaders[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                    }
                }

                val hostHeader = reqHeaders["host"] ?: "${getLocalLanIpv4() ?: "127.0.0.1"}:$port"

                when {
                    rawPath.startsWith("/media/") -> {
                        val token = rawPath.removePrefix("/media/").substringBefore(".")
                        val target = targets[token]
                        if (target == null) {
                            writeSimpleError(output, 404, "Not Found")
                            return
                        }
                        proxyMediaRequest(
                            method = method,
                            targetUrl = target.url,
                            customHeaders = target.headers,
                            rangeHeader = reqHeaders["range"],
                            hostHeader = hostHeader,
                            baseToken = token,
                            output = output
                        )
                    }
                    rawPath.startsWith("/hls/") -> {
                        val rest = rawPath.removePrefix("/hls/")
                        val slashIdx = rest.indexOf('/')
                        if (slashIdx <= 0) {
                            writeSimpleError(output, 404, "Not Found")
                            return
                        }
                        val baseToken = rest.substring(0, slashIdx)
                        val encodedUrl = rest.substring(slashIdx + 1)
                        val target = targets[baseToken]
                        if (target == null) {
                            writeSimpleError(output, 404, "Not Found")
                            return
                        }
                        val decodedUrl = runCatching {
                            String(Base64.decode(encodedUrl, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
                        }.getOrNull()
                        if (decodedUrl.isNullOrBlank()) {
                            writeSimpleError(output, 400, "Bad Request")
                            return
                        }
                        proxyMediaRequest(
                            method = method,
                            targetUrl = decodedUrl,
                            customHeaders = target.headers,
                            rangeHeader = reqHeaders["range"],
                            hostHeader = hostHeader,
                            baseToken = baseToken,
                            output = output
                        )
                    }
                    rawPath.startsWith("/sub/") -> {
                        val token = rawPath.removePrefix("/sub/").substringBefore(".")
                        val target = targets[token]
                        if (target == null) {
                            writeSimpleError(output, 404, "Not Found")
                            return
                        }
                        proxySubtitleRequest(target.url, target.headers, output)
                    }
                    else -> writeSimpleError(output, 404, "Not Found")
                }
            } catch (_: Exception) {}
        }
    }

    private fun proxyMediaRequest(
        method: String,
        targetUrl: String,
        customHeaders: Map<String, String>,
        rangeHeader: String?,
        hostHeader: String,
        baseToken: String,
        output: BufferedOutputStream
    ) {
        val reqBuilder = Request.Builder().url(targetUrl)
        if (method == "HEAD") {
            reqBuilder.head()
        } else {
            reqBuilder.get()
        }
        for ((k, v) in customHeaders) {
            if (!k.startsWith("__") && v.isNotBlank()) {
                reqBuilder.header(k, v)
            }
        }
        if (!rangeHeader.isNullOrBlank()) {
            reqBuilder.header("Range", rangeHeader)
        }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val contentType = resp.header("Content-Type") ?: guessMimeType(finalUrl)
            val isM3u8 = finalUrl.contains(".m3u8", ignoreCase = true) ||
                contentType.contains("mpegurl", ignoreCase = true) ||
                (method != "HEAD" && (contentType.contains("text/plain", ignoreCase = true) || contentType.contains("octet-stream", ignoreCase = true)) && (resp.peekBody(64).string().trimStart().startsWith("#EXTM3U")))

            if (isM3u8 && method != "HEAD") {
                val rawBody = resp.body?.string() ?: ""
                val rewritten = rewriteHlsPlaylist(rawBody, finalUrl, hostHeader, baseToken)
                val bytes = rewritten.toByteArray(Charsets.UTF_8)
                val header = buildString {
                    append("HTTP/1.1 ${resp.code} ${resp.message.ifBlank { "OK" }}\r\n")
                    append("Content-Type: application/vnd.apple.mpegurl\r\n")
                    append("Content-Length: ${bytes.size}\r\n")
                    append("Access-Control-Allow-Origin: *\r\n")
                    append("Access-Control-Allow-Private-Network: true\r\n")
                    append("Access-Control-Expose-Headers: *\r\n")
                    append("Cache-Control: no-cache\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(header.toByteArray(Charsets.UTF_8))
                output.write(bytes)
                output.flush()
                return
            }

            val contentLength = resp.header("Content-Length")
            val contentRange = resp.header("Content-Range")
            val acceptRanges = resp.header("Accept-Ranges") ?: "bytes"

            val resolvedContentType = if (
                baseToken.isNotEmpty() &&
                (contentType.startsWith("image/", ignoreCase = true) ||
                    contentType.startsWith("text/plain", ignoreCase = true))
            ) {
                "video/mp2t"
            } else {
                contentType
            }

            val header = buildString {
                append("HTTP/1.1 ${resp.code} ${resp.message.ifBlank { "OK" }}\r\n")
                append("Content-Type: $resolvedContentType\r\n")
                if (!contentLength.isNullOrBlank()) {
                    append("Content-Length: $contentLength\r\n")
                }
                if (!contentRange.isNullOrBlank()) {
                    append("Content-Range: $contentRange\r\n")
                }
                append("Accept-Ranges: $acceptRanges\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                append("Access-Control-Allow-Private-Network: true\r\n")
                append("Access-Control-Expose-Headers: Content-Range, Content-Length, Accept-Ranges\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(header.toByteArray(Charsets.UTF_8))
            output.flush()

            if (method != "HEAD") {
                val bodyStream = resp.body?.byteStream()
                if (bodyStream != null) {
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = bodyStream.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
        }
    }

    private fun proxySubtitleRequest(
        subUrl: String,
        customHeaders: Map<String, String>,
        output: BufferedOutputStream
    ) {
        val reqBuilder = Request.Builder().url(subUrl)
        for ((k, v) in customHeaders) {
            if (!k.startsWith("__") && v.isNotBlank()) {
                reqBuilder.header(k, v)
            }
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                writeSimpleError(output, resp.code, "Subtitle Unavailable")
                return
            }
            val rawText = resp.body?.string() ?: ""
            val vttText = convertSrtToVttIfNeeded(rawText)
            val bytes = vttText.toByteArray(Charsets.UTF_8)
            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: text/vtt; charset=utf-8\r\n")
                append("Content-Length: ${bytes.size}\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                append("Access-Control-Allow-Private-Network: true\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(header.toByteArray(Charsets.UTF_8))
            output.write(bytes)
            output.flush()
        }
    }

    private fun convertSrtToVttIfNeeded(raw: String): String {
        val cleaned = raw.removePrefix("\uFEFF").replace("\r\n", "\n")
        if (cleaned.trimStart().startsWith("WEBVTT", ignoreCase = true)) {
            return cleaned
        }
        val converted = cleaned.replace(
            Regex("""(\d{2}:\d{2}:\d{2}),(\d{3})"""),
            "$1.$2"
        )
        return "WEBVTT\n\n$converted"
    }

    private fun rewriteHlsPlaylist(
        playlist: String,
        baseUrl: String,
        hostHeader: String,
        baseToken: String
    ): String {
        val uriRegex = Regex("""URI="([^"]+)"""")
        val lines = playlist.replace("\r\n", "\n").split("\n")
        return lines.joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> line
                trimmed.startsWith("#") -> {
                    uriRegex.replace(line) { m ->
                        val resolved = resolveRelativeUrl(baseUrl, m.groupValues[1])
                        val encoded = Base64.encodeToString(
                            resolved.toByteArray(Charsets.UTF_8),
                            Base64.URL_SAFE or Base64.NO_WRAP
                        )
                        "URI=\"http://$hostHeader/hls/$baseToken/$encoded\""
                    }
                }
                else -> {
                    val resolved = resolveRelativeUrl(baseUrl, trimmed)
                    val encoded = Base64.encodeToString(
                        resolved.toByteArray(Charsets.UTF_8),
                        Base64.URL_SAFE or Base64.NO_WRAP
                    )
                    "http://$hostHeader/hls/$baseToken/$encoded"
                }
            }
        }
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        if (relative.startsWith("http://", ignoreCase = true) ||
            relative.startsWith("https://", ignoreCase = true)
        ) {
            return relative
        }
        return runCatching {
            URI(baseUrl).resolve(relative).toString()
        }.getOrDefault(relative)
    }

    private fun guessMimeType(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") -> "application/vnd.apple.mpegurl"
            lower.contains(".mpd") -> "application/dash+xml"
            lower.contains(".mkv") -> "video/x-matroska"
            lower.contains(".ts") -> "video/mp2t"
            lower.contains(".m4s") -> "video/iso.segment"
            else -> "video/mp4"
        }
    }

    private fun readHttpRequestHeaders(input: InputStream): List<String> {
        val lines = mutableListOf<String>()
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) break
            if (b == '\n'.code) {
                val line = buf.toString("UTF-8").trimEnd('\r')
                buf.reset()
                if (line.isEmpty()) break
                lines.add(line)
            } else {
                buf.write(b)
            }
        }
        return lines
    }

    private fun writeCorsPreflight(output: BufferedOutputStream) {
        val response = buildString {
            append("HTTP/1.1 204 No Content\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Private-Network: true\r\n")
            append("Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Range, Origin, Content-Type\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(response.toByteArray(Charsets.UTF_8))
        output.flush()
    }

    private fun writeSimpleError(output: BufferedOutputStream, code: Int, reason: String) {
        val response = "HTTP/1.1 $code $reason\r\nContent-Length: 0\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n"
        output.write(response.toByteArray(Charsets.UTF_8))
        output.flush()
    }

    private fun getLocalLanIpv4(): String? {
        try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm != null) {
                for (network in cm.allNetworks) {
                    val caps = cm.getNetworkCapabilities(network) ?: continue
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    ) {
                        val lp = cm.getLinkProperties(network) ?: continue
                        for (la in lp.linkAddresses) {
                            val addr = la.address
                            if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                                return addr.hostAddress
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: return null
            val sorted = interfaces.sortedBy { nif ->
                val name = nif.name.lowercase()
                when {
                    name.startsWith("wlan") || name.startsWith("ap") -> 0
                    name.startsWith("eth") -> 1
                    name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("tun") -> 3
                    else -> 2
                }
            }
            for (nif in sorted) {
                if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
