package com.sumanonline.sumanmovies.ui.screens.player.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import com.sumanonline.sumanmovies.ui.screens.player.PlaybackNetworkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class ThumbnailRepository(
    private val context: Context? = null,
    val cacheManager: ThumbnailCacheManager? = context?.let { ThumbnailCacheManager(it) }
) {
    private class RetrieverSessionHolder(val generation: Long) {
        val lock = Any()
        val extractionSemaphore = Semaphore(permits = 1)
        @Volatile var closed = false
        var url: String? = null
        var retriever: MediaMetadataRetriever? = null
    }

    private val httpClient = PlaybackNetworkConfig.streamingHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private val vttCuesByStream = ConcurrentHashMap<String, List<ThumbnailSpriteCue>>()
    private val vttAttemptedStreams = ConcurrentHashMap.newKeySet<String>()
    private val hlsSegmentsByStream = ConcurrentHashMap<String, List<HlsSegmentEntry>>()
    private val activeCalls = ConcurrentHashMap.newKeySet<Call>()

    private val sessionGeneration = AtomicLong(0L)
    private val currentSession = AtomicReference(RetrieverSessionHolder(0L))

    private val cleanupExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ThumbnailRetrieverCleanup").apply {
            isDaemon = true
        }
    }

    fun registerWebVttCues(streamKey: String, cues: List<ThumbnailSpriteCue>) {
        vttCuesByStream[streamKey] = cues
    }

    private fun ensureWebVttRegistered(streamUrl: String, headers: Map<String, String>) {
        if (vttCuesByStream.containsKey(streamUrl) || !vttAttemptedStreams.add(streamUrl)) return
        val vttUrl = headers["__thumbs_vtt_url"]?.trim() ?: return
        if (!vttUrl.startsWith("http://") && !vttUrl.startsWith("https://")) return
        val fallbackSprite = headers["__thumbs_sprite_url"]?.trim()
        try {
            val reqBuilder = Request.Builder().url(vttUrl).get()
            headers.forEach { (k, v) ->
                if (!k.startsWith("__") && k.isNotBlank() && v.isNotBlank()) {
                    reqBuilder.header(k, v)
                }
            }
            val call = httpClient.newCall(reqBuilder.build())
            activeCalls.add(call)
            try {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) return
                    val body = resp.body?.string() ?: return
                    val cues = parseWebVttCues(body, vttUrl, fallbackSprite)
                    if (cues.isNotEmpty()) {
                        vttCuesByStream[streamUrl] = cues
                    }
                }
            } finally {
                activeCalls.remove(call)
            }
        } catch (_: Exception) {
        }
    }

    private fun parseWebVttCues(
        vttText: String,
        vttBaseUrl: String,
        fallbackSpriteUrl: String?
    ): List<ThumbnailSpriteCue> {
        val cues = mutableListOf<ThumbnailSpriteCue>()
        val lines = vttText.replace("\r\n", "\n").split("\n")
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.contains("-->")) {
                val parts = line.split("-->")
                if (parts.size >= 2) {
                    val startMs = parseVttTimestampMs(parts[0].trim())
                    val endMs = parseVttTimestampMs(parts[1].trim().substringBefore(" "))
                    var payload = ""
                    var j = i + 1
                    while (j < lines.size && lines[j].trim().isBlank()) j++
                    if (j < lines.size) {
                        payload = lines[j].trim()
                        i = j
                    }
                    if (startMs >= 0L && endMs > startMs && payload.isNotBlank()) {
                        val hashIdx = payload.indexOf("#xywh=")
                        val rawImg = if (hashIdx >= 0) payload.substring(0, hashIdx) else payload
                        val resolvedImg = when {
                            rawImg.startsWith("http://") || rawImg.startsWith("https://") -> rawImg
                            rawImg.isBlank() && !fallbackSpriteUrl.isNullOrBlank() -> fallbackSpriteUrl
                            else -> try { URL(URL(vttBaseUrl), rawImg).toString() } catch (_: Exception) { fallbackSpriteUrl ?: rawImg }
                        }
                        var x = 0
                        var y = 0
                        var w = 0
                        var h = 0
                        if (hashIdx >= 0) {
                            val coords = payload.substring(hashIdx + 6).split(",")
                            if (coords.size >= 4) {
                                x = coords[0].trim().toIntOrNull() ?: 0
                                y = coords[1].trim().toIntOrNull() ?: 0
                                w = coords[2].trim().toIntOrNull() ?: 0
                                h = coords[3].trim().toIntOrNull() ?: 0
                            }
                        }
                        if (resolvedImg.startsWith("http")) {
                            cues.add(ThumbnailSpriteCue(startMs, endMs, resolvedImg, x, y, w, h))
                        }
                    }
                }
            }
            i++
        }
        return cues
    }

    private fun parseVttTimestampMs(raw: String): Long {
        val clean = raw.replace(",", ".").trim()
        val segments = clean.split(":")
        return try {
            when (segments.size) {
                3 -> {
                    val h = segments[0].toLong()
                    val m = segments[1].toLong()
                    val s = (segments[2].toDouble() * 1000.0).toLong()
                    (h * 3600_000L) + (m * 60_000L) + s
                }
                2 -> {
                    val m = segments[0].toLong()
                    val s = (segments[1].toDouble() * 1000.0).toLong()
                    (m * 60_000L) + s
                }
                else -> -1L
            }
        } catch (_: Exception) {
            -1L
        }
    }

    suspend fun getThumbnail(
        mediaId: String,
        streamUrl: String?,
        headers: Map<String, String>,
        timestampMs: Long,
        posterUrl: String? = null
    ): ThumbnailFrame = withContext(Dispatchers.IO) {
        val holder = currentSession.get()
        if (holder.closed || streamUrl.isNullOrBlank() || timestampMs < 0L) {
            return@withContext ThumbnailFrame(
                timestampMs = timestampMs.coerceAtLeast(0L),
                bitmap = null,
                isPlaceholder = true,
                placeholderUrl = posterUrl
            )
        }

        val bucketIndex = timestampMs / 10000L
        val bucketTimestampMs = bucketIndex * 10000L
        val cacheKey = "${mediaId}_${streamUrl.hashCode()}_${bucketIndex}"

        val cachedBitmap = cacheManager?.getBitmap(cacheKey)
        if (cachedBitmap != null) {
            return@withContext ThumbnailFrame(
                timestampMs = timestampMs,
                bitmap = cachedBitmap,
                isPlaceholder = false
            )
        }

        currentCoroutineContext().ensureActive()
        if (holder.closed) {
            return@withContext ThumbnailFrame(
                timestampMs = timestampMs,
                bitmap = null,
                isPlaceholder = true,
                placeholderUrl = posterUrl
            )
        }

        ensureWebVttRegistered(streamUrl, headers)
        val vttCues = vttCuesByStream[streamUrl]
        if (!vttCues.isNullOrEmpty()) {
            val matchedCue = vttCues.firstOrNull { it.contains(timestampMs) }
            if (matchedCue != null) {
                val spriteBitmap = loadAndCropSprite(matchedCue, holder)
                if (spriteBitmap != null) {
                    cacheManager?.putBitmap(cacheKey, spriteBitmap)
                    return@withContext ThumbnailFrame(
                        timestampMs = timestampMs,
                        bitmap = spriteBitmap,
                        isPlaceholder = false
                    )
                }
            }
        }

        val extractedBitmap = if (isHlsStream(streamUrl)) {
            extractHlsFrame(streamUrl, headers, bucketTimestampMs, holder)
        } else {
            extractProgressiveFrame(streamUrl, headers, bucketTimestampMs, holder)
        }

        if (extractedBitmap != null && !holder.closed) {
            cacheManager?.putBitmap(cacheKey, extractedBitmap)
            return@withContext ThumbnailFrame(
                timestampMs = timestampMs,
                bitmap = extractedBitmap,
                isPlaceholder = false
            )
        }

        return@withContext ThumbnailFrame(
            timestampMs = timestampMs,
            bitmap = null,
            isPlaceholder = true,
            placeholderUrl = posterUrl
        )
    }

    private fun isHlsStream(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".m3u8") || lower.contains("/hls/") || lower.contains("m3u8")
    }

    private fun executeCall(request: Request, holder: RetrieverSessionHolder): Response? {
        if (holder.closed) return null
        val call = httpClient.newCall(request)
        activeCalls.add(call)
        return try {
            if (holder.closed) {
                call.cancel()
                null
            } else {
                call.execute()
            }
        } catch (_: Throwable) {
            null
        } finally {
            activeCalls.remove(call)
        }
    }

    private fun extractHlsFrame(
        streamUrl: String,
        headers: Map<String, String>,
        timestampMs: Long,
        holder: RetrieverSessionHolder
    ): Bitmap? {
        if (holder.closed) return null
        val segments = hlsSegmentsByStream.getOrPut(streamUrl) {
            fetchHlsSegments(streamUrl, headers, holder)
        }
        if (segments.isEmpty() || holder.closed) {
            return null
        }

        val targetSegment = segments.firstOrNull { it.contains(timestampMs) }
            ?: segments.minByOrNull { kotlin.math.abs(it.startMs - timestampMs) }
            ?: return null

        return downloadAndExtractSegmentFrame(
            segmentUrl = targetSegment.segmentUrl,
            headers = headers,
            offsetMsInSegment = timestampMs - targetSegment.startMs,
            holder = holder
        )
    }

    private fun fetchHlsSegments(
        playlistUrl: String,
        headers: Map<String, String>,
        holder: RetrieverSessionHolder
    ): List<HlsSegmentEntry> {
        if (holder.closed) return emptyList()
        return try {
            val safeHeaders = sanitizeHeaders(headers)
            val reqBuilder = Request.Builder().url(playlistUrl)
            safeHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
            val content = executeCall(reqBuilder.build(), holder)?.use { resp ->
                if (!resp.isSuccessful) return emptyList()
                resp.body?.string() ?: ""
            } ?: ""

            if (content.isBlank() || holder.closed) return emptyList()

            if (content.contains("#EXT-X-STREAM-INF")) {
                val mediaPlaylistUrl = extractLowestBitrateVariant(content, playlistUrl)
                if (mediaPlaylistUrl != null && mediaPlaylistUrl != playlistUrl) {
                    return fetchHlsSegments(mediaPlaylistUrl, headers, holder)
                }
            }

            parseMediaPlaylist(content, playlistUrl)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun extractLowestBitrateVariant(masterContent: String, baseUrl: String): String? {
        val lines = masterContent.lines()
        var lowestBandwidth = Long.MAX_VALUE
        var bestUrl: String? = null

        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val bwMatch = Regex("""BANDWIDTH=(\d+)""").find(line)
                val bw = bwMatch?.groupValues?.get(1)?.toLongOrNull() ?: Long.MAX_VALUE
                if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1].trim()
                    if (nextLine.isNotBlank() && !nextLine.startsWith("#")) {
                        if (bw < lowestBandwidth) {
                            lowestBandwidth = bw
                            bestUrl = resolveUrl(baseUrl, nextLine)
                        }
                    }
                }
            }
            i++
        }
        return bestUrl
    }

    private fun parseMediaPlaylist(content: String, baseUrl: String): List<HlsSegmentEntry> {
        val result = mutableListOf<HlsSegmentEntry>()
        val lines = content.lines()
        var currentStartMs = 0L
        var currentDurationMs = 0L

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:")) {
                val secStr = trimmed.substringAfter("#EXTINF:").substringBefore(",")
                val sec = secStr.toDoubleOrNull() ?: 0.0
                currentDurationMs = (sec * 1000.0).toLong()
            } else if (trimmed.isNotBlank() && !trimmed.startsWith("#")) {
                val segUrl = resolveUrl(baseUrl, trimmed)
                val endMs = currentStartMs + currentDurationMs.coerceAtLeast(1000L)
                result.add(HlsSegmentEntry(startMs = currentStartMs, endMs = endMs, segmentUrl = segUrl))
                currentStartMs = endMs
                currentDurationMs = 0L
            }
        }
        return result
    }

    private fun downloadAndExtractSegmentFrame(
        segmentUrl: String,
        headers: Map<String, String>,
        offsetMsInSegment: Long,
        holder: RetrieverSessionHolder
    ): Bitmap? {
        if (holder.closed) return null
        val tempDir = context?.cacheDir ?: return null
        val tempFile = File(tempDir, "hls_thumb_${holder.generation}_${segmentUrl.hashCode()}.tmp")
        val retriever = MediaMetadataRetriever()

        return try {
            val safeHeaders = sanitizeHeaders(headers).toMutableMap()
            if (!safeHeaders.containsKey("Range")) {
                safeHeaders["Range"] = "bytes=0-524287"
            }
            val reqBuilder = Request.Builder().url(segmentUrl)
            safeHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }

            val downloaded = executeCall(reqBuilder.build(), holder)?.use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (holder.closed) return null
                FileOutputStream(tempFile).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                }
                true
            } ?: false

            if (!downloaded || holder.closed) return null

            retriever.setDataSource(tempFile.absolutePath)
            if (holder.closed) return null

            val timeUs = (offsetMsInSegment.coerceAtLeast(0L)) * 1000L
            val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: (if (!holder.closed) retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST) else null)
                ?: (if (!holder.closed) retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST) else null)

            if (raw != null && !holder.closed) {
                scaleDownThumbnail(raw, 240, 135)
            } else {
                if (raw != null && !raw.isRecycled) raw.recycle()
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
            runCatching {
                if (tempFile.exists()) tempFile.delete()
            }
        }
    }

    private suspend fun extractProgressiveFrame(
        streamUrl: String,
        headers: Map<String, String>,
        timestampMs: Long,
        holder: RetrieverSessionHolder
    ): Bitmap? {
        if (holder.closed) return null
        currentCoroutineContext().ensureActive()

        val safeHeaders = sanitizeHeaders(headers)
        val finalUrl = resolveRedirectUrl(streamUrl, safeHeaders, holder)
        if (holder.closed) return null
        currentCoroutineContext().ensureActive()

        return holder.extractionSemaphore.withPermit {
            if (holder.closed) return@withPermit null
            currentCoroutineContext().ensureActive()

            withContext(Dispatchers.IO) {
                synchronized(holder.lock) {
                    if (holder.closed) {
                        runCatching { holder.retriever?.release() }
                        holder.retriever = null
                        holder.url = null
                        return@synchronized null
                    }
                    try {
                        if (holder.url != finalUrl || holder.retriever == null) {
                            runCatching { holder.retriever?.release() }
                            val newRetriever = MediaMetadataRetriever()
                            newRetriever.setDataSource(finalUrl, safeHeaders)
                            if (holder.closed) {
                                runCatching { newRetriever.release() }
                                holder.retriever = null
                                holder.url = null
                                return@synchronized null
                            }
                            holder.retriever = newRetriever
                            holder.url = finalUrl
                        }

                        val current = holder.retriever ?: return@synchronized null
                        val timeUs = timestampMs * 1000L
                        val raw = current.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: if (!holder.closed) current.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST) else null

                        if (holder.closed) {
                            if (raw != null && !raw.isRecycled) raw.recycle()
                            runCatching { holder.retriever?.release() }
                            holder.retriever = null
                            holder.url = null
                            return@synchronized null
                        }

                        if (raw != null) {
                            scaleDownThumbnail(raw, 240, 135)
                        } else {
                            null
                        }
                    } catch (_: Throwable) {
                        runCatching { holder.retriever?.release() }
                        holder.retriever = null
                        holder.url = null
                        null
                    }
                }
            }
        }
    }

    private fun resolveRedirectUrl(
        url: String,
        headers: Map<String, String>,
        holder: RetrieverSessionHolder
    ): String {
        if (holder.closed) return url
        return try {
            val reqBuilder = Request.Builder().url(url).head()
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            executeCall(reqBuilder.build(), holder)?.use { resp ->
                resp.request.url.toString()
            } ?: url
        } catch (_: Throwable) {
            url
        }
    }

    private fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> {
        val map = headers.toMutableMap()
        if (!map.containsKey("User-Agent")) {
            map["User-Agent"] = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
        }
        if (!map.containsKey("Accept")) {
            map["Accept"] = "*/*"
        }
        if (!map.containsKey("Connection")) {
            map["Connection"] = "keep-alive"
        }
        return map
    }

    private fun scaleDownThumbnail(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcW = source.width
        val srcH = source.height
        if (srcW <= targetW && srcH <= targetH) {
            return source
        }
        val aspectRatio = srcW.toFloat() / srcH.toFloat()
        val finalW = if (aspectRatio > 1f) targetW else (targetH * aspectRatio).toInt()
        val finalH = if (aspectRatio > 1f) (targetW / aspectRatio).toInt() else targetH
        val scaled = Bitmap.createScaledBitmap(source, finalW.coerceAtLeast(1), finalH.coerceAtLeast(1), true)
        if (scaled !== source && !source.isRecycled) {
            source.recycle()
        }
        return scaled
    }

    private fun loadAndCropSprite(
        cue: ThumbnailSpriteCue,
        holder: RetrieverSessionHolder
    ): Bitmap? {
        if (holder.closed) return null
        return try {
            val fullSpriteKey = "sprite_${cue.imageUrl.hashCode()}"
            var fullBitmap = cacheManager?.getBitmap(fullSpriteKey)
            if (fullBitmap == null && !holder.closed) {
                val req = Request.Builder().url(cue.imageUrl).build()
                executeCall(req, holder)?.use { resp ->
                    if (resp.isSuccessful) {
                        val bytes = resp.body?.bytes()
                        if (bytes != null && !holder.closed) {
                            fullBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (fullBitmap != null) {
                                cacheManager?.putBitmap(fullSpriteKey, fullBitmap!!)
                            }
                        }
                    }
                }
            }

            if (holder.closed) return null
            val sprite = fullBitmap ?: return null
            if (cue.width > 0 && cue.height > 0 &&
                cue.x + cue.width <= sprite.width &&
                cue.y + cue.height <= sprite.height
            ) {
                Bitmap.createBitmap(sprite, cue.x, cue.y, cue.width, cue.height)
            } else {
                sprite
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun parseWebVtt(vttContent: String, basePlaylistUrl: String): List<ThumbnailSpriteCue> {
        val cues = mutableListOf<ThumbnailSpriteCue>()
        val lines = vttContent.lines()
        var i = 0

        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.contains("-->")) {
                val timeParts = line.split("-->").map { it.trim() }
                if (timeParts.size == 2) {
                    val startMs = parseVttTimestamp(timeParts[0])
                    val endMs = parseVttTimestamp(timeParts[1])

                    if (i + 1 < lines.size) {
                        val payload = lines[i + 1].trim()
                        if (payload.isNotBlank() && !payload.contains("-->")) {
                            val cue = parseCuePayload(startMs, endMs, payload, basePlaylistUrl)
                            if (cue != null) {
                                cues.add(cue)
                            }
                            i++
                        }
                    }
                }
            }
            i++
        }
        return cues
    }

    private fun parseCuePayload(
        startMs: Long,
        endMs: Long,
        payload: String,
        basePlaylistUrl: String
    ): ThumbnailSpriteCue? {
        val parts = payload.split("#xywh=")
        val rawUrl = parts[0].trim()
        val fullUrl = resolveUrl(basePlaylistUrl, rawUrl)

        if (parts.size > 1) {
            val coords = parts[1].split(",").mapNotNull { it.trim().toIntOrNull() }
            if (coords.size == 4) {
                return ThumbnailSpriteCue(
                    startMs = startMs,
                    endMs = endMs,
                    imageUrl = fullUrl,
                    x = coords[0],
                    y = coords[1],
                    width = coords[2],
                    height = coords[3]
                )
            }
        }
        return ThumbnailSpriteCue(
            startMs = startMs,
            endMs = endMs,
            imageUrl = fullUrl
        )
    }

    private fun parseVttTimestamp(timestampStr: String): Long {
        return try {
            val parts = timestampStr.split(":")
            if (parts.size == 3) {
                val h = parts[0].toLong()
                val m = parts[1].toLong()
                val sParts = parts[2].split(".")
                val s = sParts[0].toLong()
                val ms = if (sParts.size > 1) sParts[1].padEnd(3, '0').take(3).toLong() else 0L
                (h * 3600000L) + (m * 60000L) + (s * 1000L) + ms
            } else if (parts.size == 2) {
                val m = parts[0].toLong()
                val sParts = parts[1].split(".")
                val s = sParts[0].toLong()
                val ms = if (sParts.size > 1) sParts[1].padEnd(3, '0').take(3).toLong() else 0L
                (m * 60000L) + (s * 1000L) + ms
            } else {
                0L
            }
        } catch (_: Throwable) {
            0L
        }
    }

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
        return try {
            if (relativeOrAbsolute.startsWith("http://") || relativeOrAbsolute.startsWith("https://")) {
                relativeOrAbsolute
            } else {
                URL(URL(baseUrl), relativeOrAbsolute).toString()
            }
        } catch (_: Throwable) {
            relativeOrAbsolute
        }
    }

    fun releaseSession() {
        val previous = currentSession.getAndSet(
            RetrieverSessionHolder(sessionGeneration.incrementAndGet())
        )
        previous.closed = true
        hlsSegmentsByStream.clear()
        vttCuesByStream.clear()
        activeCalls.toList().forEach { call ->
            runCatching { call.cancel() }
        }
        cleanupExecutor.execute {
            synchronized(previous.lock) {
                runCatching { previous.retriever?.release() }
                previous.retriever = null
                previous.url = null
            }
        }
    }
}
