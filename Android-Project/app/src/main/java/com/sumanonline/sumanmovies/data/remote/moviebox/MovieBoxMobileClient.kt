package com.sumanonline.sumanmovies.data.remote.moviebox

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.MovieBoxGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.remote.backend.BackendRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MovieBoxMobileClient(
    private val backendRepository: BackendRepository? = null
) {
    companion object {
        const val CATALOG_PAGE_SIZE = 40
        const val SEARCH_MAX_PER_PAGE = 20

        private val ADULT_GENRE_TOKENS = setOf(
            "adult", "erotic", "erotica", "hentai", "ecchi", "18+",
            "nc-17", "nc17", "xxx", "porn", "pornography", "porno",
            "softcore", "hardcore", "nsfw", "jav", "r18"
        )

        private val ADULT_CONTENT_REGEX = Regex(
            """\b(digital\s*playground|brazzers|bang\s*bros|bangbros|naughty\s*america|reality\s*kings|wicked\s*pictures|evil\s*angel|jules\s*jordan|marc\s*dorcel|pure\s*taboo|passion\s*hd|adult\s*time|team\s*skeet|teamskeet|fake\s*taxi|faketaxi|girlsway|nubiles|babes\.com|twistys|vixen|tushy|blacked|mofos|penthouse|vivamax|ullu|alt\s*balaji|altbalaji|kooku|voovi|prime\s*shots|primeshots|fliz\s*movies|flizmovies|nuefliks|hotshots|hotmasti|besharams|mooodx|moodx|neonx|kangan|hitprime|desikahaniya|hentai|erotica|erotic|pornography|porno|porn|xxx|softcore|hardcore|nsfw|jav|adults?\s*only|for\s+adults)\b""",
            RegexOption.IGNORE_CASE
        )

        private val ADULT_18_PLUS_REGEX = Regex("""(?:^|\s|\(|\[|/|-)18\+(?:\s|\)|]|/|$)""")
        private val ADULT_RATING_REGEX = Regex("""^(18\+|r18|a18|nc-?17|xxx|x|adult)$""", RegexOption.IGNORE_CASE)

        private fun logD(tag: String, msg: String) {
            try {
                android.util.Log.d(tag, msg)
            } catch (_: Throwable) {
                println("[$tag] $msg")
            }
        }

        private fun logE(tag: String, msg: String, tr: Throwable? = null) {
            try {
                if (tr != null) android.util.Log.e(tag, msg, tr)
                else android.util.Log.e(tag, msg)
            } catch (_: Throwable) {
                System.err.println("[$tag] $msg" + if (tr != null) " - ${tr.message}" else "")
            }
        }

        fun safeFloat(obj: JsonObject, vararg fields: String): Float? {
            for (field in fields) {
                val elem = obj.get(field) ?: continue
                if (elem.isJsonNull) continue
                try {
                    val str = elem.asString.trim()
                    if (str.isNotEmpty()) {
                        val v = str.toFloatOrNull()
                        if (v != null) return v
                    }
                } catch (_: Exception) {}
            }
            return null
        }

        fun safeInt(obj: JsonObject, vararg fields: String, default: Int = 0): Int {
            for (field in fields) {
                val elem = obj.get(field) ?: continue
                if (elem.isJsonNull) continue
                try {
                    val str = elem.asString.trim()
                    if (str.isNotEmpty()) {
                        val v = str.toIntOrNull()
                        if (v != null) return v
                    }
                } catch (_: Exception) {}
            }
            return default
        }

        fun safeLong(obj: JsonObject, vararg fields: String, default: Long = 0L): Long {
            for (field in fields) {
                val elem = obj.get(field) ?: continue
                if (elem.isJsonNull) continue
                try {
                    val str = elem.asString.trim()
                    if (str.isNotEmpty()) {
                        val v = str.toLongOrNull()
                        if (v != null) return v
                    }
                } catch (_: Exception) {}
            }
            return default
        }
    }

    private val hostPool = listOf(
        "https://api6.aoneroom.com",
        "https://api5.aoneroom.com",
        "https://api4.aoneroom.com",
        "https://api4sg.aoneroom.com",
        "https://api3.aoneroom.com",
        "https://api6sg.aoneroom.com",
        "https://api.inmoviebox.com"
    )
    private val preferWithheldViewer = java.util.concurrent.atomic.AtomicBoolean(false)

    private val client = OkHttpClient.Builder()
        .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            if (response.code == 407) {

                response.newBuilder()
                    .code(401)
                    .message("Unauthorized (407 Signature Invalid)")
                    .build()
            } else {
                response
            }
        }
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private var activeHostIndex = 0
    private var authToken: String? = null
    @Volatile
    private var h5Token: String? = null
    private val detailPathCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun resolveH5DetailPath(subjectId: String, initial: String): String {
        if (initial.isNotBlank()) {
            detailPathCache[subjectId] = initial
            return initial
        }
        detailPathCache[subjectId]?.let { return it }
        return try {
            val url = "https://h5-api.aoneroom.com/wefeed-h5api-bff/detail?subjectId=${java.net.URLEncoder.encode(subjectId, "UTF-8")}"
            val req = Request.Builder()
                .url(url)
                .header("Referer", "https://movibox.net/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val body = resp.body?.string() ?: return ""
                val found = gson.fromJson(body, JsonObject::class.java)
                    ?.getAsJsonObject("data")
                    ?.getAsJsonObject("subject")
                    ?.get("detailPath")?.asString?.trim().orEmpty()
                if (found.isNotBlank()) {
                    detailPathCache[subjectId] = found
                }
                found
            }
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun ensureH5Token(subjectId: String, detailPath: String = ""): String? = withContext(Dispatchers.IO) {
        h5Token?.let { return@withContext it }
        try {
            val param = if (detailPath.isNotBlank()) {
                "detailPath=${java.net.URLEncoder.encode(detailPath, "UTF-8")}"
            } else {
                "subjectId=${java.net.URLEncoder.encode(subjectId, "UTF-8")}"
            }
            val url = "https://h5-api.aoneroom.com/wefeed-h5api-bff/detail?$param"
            val req = Request.Builder()
                .url(url)
                .header("Referer", "https://videodownloader.site/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/plain, */*")
                .build()
            client.newCall(req).execute().use { resp ->
                val xUser = resp.header("x-user")
                if (!xUser.isNullOrBlank()) {
                    try {
                        val parsed = gson.fromJson(xUser, JsonObject::class.java)
                        val tok = parsed?.get("token")?.asString
                        if (!tok.isNullOrBlank()) {
                            h5Token = tok
                            return@withContext tok
                        }
                    } catch (_: Exception) {}
                }
                val cookies = resp.headers("set-cookie")
                for (c in cookies) {
                    val m = Regex("token=([^;]+)").find(c)
                    val tok = m?.groupValues?.getOrNull(1)
                    if (!tok.isNullOrBlank()) {
                        h5Token = tok
                        return@withContext tok
                    }
                }
            }
        } catch (_: Exception) {}
        null
    }

    private suspend fun fetchWebDownloadsAndCaptions(
        subjectId: String,
        season: Int,
        episode: Int,
        detailPath: String,
        targetLang: String,
        supports4k: Boolean
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        val outStreams = mutableListOf<StreamSource>()
        val outSubs = mutableListOf<SubtitleTrack>()
        try {
            var token = ensureH5Token(subjectId, detailPath)

            suspend fun callDownload(se: Int, ep: Int, auth: String?, includeCodecs: Boolean = true): JsonObject? {
                val params = mutableListOf<String>()
                params.add("subjectId=${java.net.URLEncoder.encode(subjectId, "UTF-8")}")
                if (se > 0 || ep > 0) {
                    params.add("se=$se")
                    params.add("ep=$ep")
                }
                if (detailPath.isNotBlank()) {
                    params.add("detailPath=${java.net.URLEncoder.encode(detailPath, "UTF-8")}")
                }
                if (includeCodecs) {
                    params.add("supportCodecs%5Bh264%5D=1")
                    params.add("supportCodecs%5Bhevc%5D=1")
                    params.add("supportCodecs%5Bh265%5D=1")
                }
                val url = "https://h5-api.aoneroom.com/wefeed-h5api-bff/subject/download?${params.joinToString("&")}"
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Referer", "https://videodownloader.site/")
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                    .header("Accept", "application/json, text/plain, */*")
                if (!auth.isNullOrBlank()) {
                    reqBuilder.header("Cookie", "token=$auth")
                    reqBuilder.header("Authorization", "Bearer $auth")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 429) {
                        h5Token = null
                        return null
                    }
                    if (!resp.isSuccessful) return null
                    val body = resp.body?.string() ?: return null
                    val root = try { gson.fromJson(body, JsonObject::class.java) } catch (_: Exception) { null }
                    return root?.getAsJsonObject("data")
                }
            }

            var data = callDownload(season, episode, token, includeCodecs = true)
            if (data == null) {
                h5Token = null
                token = ensureH5Token(subjectId, detailPath)
                data = callDownload(season, episode, token, includeCodecs = true)
            }
            if ((data?.getAsJsonArray("downloads")?.size() ?: 0) == 0 && season == 0 && episode == 0) {
                data = callDownload(1, 1, token, includeCodecs = true) ?: data
            }

            val rawDownloadsList = mutableListOf<JsonObject>()
            data?.getAsJsonArray("downloads")?.forEach { elem ->
                if (elem.isJsonObject) rawDownloadsList.add(elem.asJsonObject)
            }
            val rawCaptionsList = mutableListOf<JsonObject>()
            data?.getAsJsonArray("captions")?.forEach { elem ->
                if (elem.isJsonObject) rawCaptionsList.add(elem.asJsonObject)
            }

            val has1080OrHigher = rawDownloadsList.any {
                val r = safeInt(it, "resolution", default = extractResolution(it.get("url")?.asString))
                r >= 1080
            }
            if (!has1080OrHigher) {
                val fallbackData = callDownload(season, episode, token, includeCodecs = false)
                fallbackData?.getAsJsonArray("downloads")?.forEach { elem ->
                    if (elem.isJsonObject) rawDownloadsList.add(elem.asJsonObject)
                }
                fallbackData?.getAsJsonArray("captions")?.forEach { elem ->
                    if (elem.isJsonObject) rawCaptionsList.add(elem.asJsonObject)
                }
            }

            val seenDlUrls = mutableSetOf<String>()
            for (dObj in rawDownloadsList) {
                val url = dObj.get("url")?.asString ?: continue
                if (isDeprecationNoticeUrl(url) || !url.startsWith("http")) continue
                val resNum = safeInt(dObj, "resolution", default = extractResolution(url))
                if (resNum > 1080 && !supports4k) continue
                val codec = dObj.get("codecName")?.asString ?: dObj.get("codec")?.asString ?: "h264"
                val dlKey = "${url.substringBefore("?")}#$resNum#$codec"
                if (!seenDlUrls.add(dlKey)) continue
                val resName = when {
                    resNum >= 2160 -> "4K"
                    resNum >= 1080 -> "1080p"
                    resNum >= 720 -> "720p"
                    resNum >= 480 -> "480p"
                    else -> "${resNum}p"
                }
                val cat = when {
                    resNum >= 2160 -> "2160p / 4K"
                    resNum >= 1080 -> "1080p"
                    resNum >= 720 -> "720p"
                    resNum >= 480 -> "480p"
                    else -> "Other"
                }
                val sizeBytes = safeLong(dObj, "size", default = 0L).takeIf { it > 0 }
                val formattedSize = sizeBytes?.let { bytes ->
                    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                    val mb = bytes / (1024.0 * 1024.0)
                    if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                    else String.format(java.util.Locale.US, "%.0f MB", mb)
                }
                val label = "MovieBox Direct $resName ($targetLang)"
                outStreams.add(
                    StreamSource(
                        quality = resName,
                        format = "MP4",
                        url = url,
                        headers = mapOf(
                            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                            "Referer" to "https://videodownloader.site/"
                        ),
                        sizeBytes = sizeBytes,
                        directFile = true,
                        codec = codec,
                        label = label,
                        provider = "moviebox",
                        audioLangs = targetLang,
                        title = label,
                        sizeFormatted = formattedSize,
                        sourceQualityTag = "Full Stream",
                        category = cat,
                        isLockerUrl = false
                    )
                )
            }

            val isMovieReq = season == 0 && episode == 0
            val effectiveDetailPath = resolveH5DetailPath(subjectId, detailPath)
            val hasFull1080 = outStreams.any {
                it.sourceQualityTag != "Preview" &&
                    (it.quality.contains("1080", true) || it.quality.contains("4K", true) || it.quality.contains("2160", true))
            }
            if (!hasFull1080 || outStreams.isEmpty()) {
                val playSe = if (season > 0) season else 0
                val playEp = if (episode > 0) episode else 0
                val playParams = mutableListOf("subjectId=$subjectId", "se=$playSe", "ep=$playEp", "streamSignType=1")
                if (effectiveDetailPath.isNotBlank()) {
                    playParams.add("detailPath=${java.net.URLEncoder.encode(effectiveDetailPath, "UTF-8")}")
                }
                val playUrl = "https://h5-api.aoneroom.com/wefeed-h5api-bff/subject/play?${playParams.joinToString("&")}"
                val tz = java.util.TimeZone.getDefault().id.ifBlank { "Asia/Calcutta" }
                val playReq = Request.Builder()
                    .url(playUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    .header("Accept", "application/json")
                    .header("Referer", "https://movibox.net/")
                    .header("X-Client-Info", "{\"timezone\":\"$tz\"}")
                    .header("X-Source", "")
                    .header("x-fetc-url", "h5sec\u00a0")
                    .header("x-fetch-thief", "everyday\u00a0")
                    .build()
                val playData = try {
                    client.newCall(playReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else {
                            val pBody = resp.body?.string() ?: return@use null
                            gson.fromJson(pBody, JsonObject::class.java)?.getAsJsonObject("data")
                        }
                    }
                } catch (_: Exception) {
                    null
                }
                playData?.getAsJsonArray("streams")?.forEach { elem ->
                    if (!elem.isJsonObject) return@forEach
                    val sObj = elem.asJsonObject
                    if (sObj.get("vipLocked")?.asBoolean == true) return@forEach
                    val url = sObj.get("url")?.asString?.trim().orEmpty()
                    if (url.isBlank() || isDeprecationNoticeUrl(url) || !url.startsWith("http")) return@forEach
                    val durationSec = safeInt(sObj, "duration", default = 0)
                    val sizeBytes = safeLong(sObj, "size", default = 0L).takeIf { it > 0 }
                    if (durationSec in 1..30 && (sizeBytes ?: 0L) < 2_000_000L) return@forEach
                    val isCappedPreview = (isMovieReq && (durationSec in 1..915 || url.contains("/preview/", true))) ||
                        (!isMovieReq && (durationSec in 1..300 || url.contains("/preview/", true)))
                    val resRaw = sObj.get("resolutions")?.asString?.trim().orEmpty()
                    val resNum = resRaw.toIntOrNull() ?: extractResolution(url)
                    if (resNum > 1080 && !supports4k) return@forEach
                    val codec = sObj.get("codecName")?.asString ?: "h264"
                    val dlKey = "${url.substringBefore("?")}#$resNum#$codec"
                    if (!seenDlUrls.add(dlKey)) return@forEach
                    val resName = when {
                        resNum >= 2160 -> "4K"
                        resNum >= 1080 -> "1080p"
                        resNum >= 720 -> "720p"
                        resNum >= 480 -> "480p"
                        resNum > 0 -> "${resNum}p"
                        else -> "HD"
                    }
                    val cat = when {
                        resNum >= 2160 -> "2160p / 4K"
                        resNum >= 1080 -> "1080p"
                        resNum >= 720 -> "720p"
                        resNum >= 480 -> "480p"
                        else -> "Other"
                    }
                    val formattedSize = sizeBytes?.let { bytes ->
                        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                        val mb = bytes / (1024.0 * 1024.0)
                        if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                        else String.format(java.util.Locale.US, "%.0f MB", mb)
                    }
                    val label = "MovieBox Direct $resName ($targetLang)"
                    val hdrs = mutableMapOf(
                        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                        "Referer" to "https://movibox.net/"
                    )
                    val signCookie = sObj.get("signCookie")?.asString?.trim().orEmpty()
                    val signKey = sObj.get("signHeaderKey")?.asString?.trim().orEmpty()
                    if (signCookie.isNotBlank() && signKey.isNotBlank()) {
                        hdrs[signKey] = signCookie
                    }
                    val streamId = sObj.get("id")?.asString?.trim().orEmpty()
                    if (streamId.isNotBlank() && streamId != "0" && rawCaptionsList.isEmpty()) {
                        try {
                            val capParams = mutableListOf(
                                "format=MP4",
                                "id=$streamId",
                                "subjectId=$subjectId"
                            )
                            if (effectiveDetailPath.isNotBlank()) {
                                capParams.add("detailPath=${java.net.URLEncoder.encode(effectiveDetailPath, "UTF-8")}")
                            }
                            val capUrl = "https://h5-api.aoneroom.com/wefeed-h5api-bff/subject/caption?${capParams.joinToString("&")}"
                            val capReq = Request.Builder()
                                .url(capUrl)
                                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                                .header("Accept", "application/json")
                                .header("Referer", "https://movibox.net/")
                                .header("X-Client-Info", "{\"timezone\":\"$tz\"}")
                                .header("X-Source", "")
                                .header("x-fetc-url", "h5sec\u00a0")
                                .header("x-fetch-thief", "everyday\u00a0")
                                .build()
                            client.newCall(capReq).execute().use { capResp ->
                                if (capResp.isSuccessful) {
                                    val capBody = capResp.body?.string()
                                    val capArr = capBody?.let {
                                        gson.fromJson(it, JsonObject::class.java)
                                            ?.getAsJsonObject("data")
                                            ?.getAsJsonArray("captions")
                                    }
                                    capArr?.forEach { ce ->
                                        if (ce.isJsonObject) rawCaptionsList.add(ce.asJsonObject)
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    outStreams.add(
                        StreamSource(
                            quality = resName,
                            format = "MP4",
                            url = url,
                            headers = hdrs,
                            sizeBytes = sizeBytes,
                            directFile = true,
                            codec = codec,
                            label = label,
                            provider = "moviebox",
                            audioLangs = targetLang,
                            title = label,
                            sizeFormatted = formattedSize,
                            sourceQualityTag = if (isCappedPreview) "Preview" else "Full Stream",
                            category = cat,
                            isLockerUrl = false
                        )
                    )
                }
                if (outStreams.none { it.quality.equals("1080p", true) || it.quality.equals("4K", true) }) {
                    playData?.getAsJsonArray("dash")?.forEach { elem ->
                        if (!elem.isJsonObject) return@forEach
                        val dObj = elem.asJsonObject
                        if (dObj.get("vipLocked")?.asBoolean == true) return@forEach
                        val rawDashUrl = dObj.get("url")?.asString?.trim().orEmpty()
                        if (rawDashUrl.isBlank() || !rawDashUrl.startsWith("http")) return@forEach
                        val signCookie = dObj.get("signCookie")?.asString?.trim().orEmpty()
                        val url = resolveMasterManifest(rawDashUrl, signCookie.takeIf { it.isNotBlank() })
                        val dashDur = safeInt(dObj, "duration", default = 0)
                        val isDashPreview = (isMovieReq && (dashDur in 1..915 || url.contains("/preview/", true))) ||
                            (!isMovieReq && (dashDur in 1..300 || url.contains("/preview/", true)))
                        val resList = dObj.get("resolutions")?.asString.orEmpty()
                        val bestRes = Regex("\\d+").findAll(resList).mapNotNull { it.value.toIntOrNull() }.maxOrNull() ?: 1080
                        if (bestRes > 1080 && !supports4k) return@forEach
                        val codec = dObj.get("codecName")?.asString ?: "hevc"
                        val dlKey = "${url.substringBefore("?")}#$bestRes#$codec"
                        if (!seenDlUrls.add(dlKey)) return@forEach
                        val sizeBytes = safeLong(dObj, "size", default = 0L).takeIf { it > 0 }
                        val formattedSize = sizeBytes?.let { bytes ->
                            val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                            val mb = bytes / (1024.0 * 1024.0)
                            if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                            else String.format(java.util.Locale.US, "%.0f MB", mb)
                        }
                        val hdrs = mutableMapOf(
                            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                            "Referer" to "https://movibox.net/"
                        )
                        val signKey = dObj.get("signHeaderKey")?.asString?.trim().orEmpty()
                        if (signCookie.isNotBlank() && signKey.isNotBlank()) {
                            hdrs[signKey] = signCookie
                        }
                        if (signCookie.contains("Edge-Cache-Cookie=")) {
                            val cleanCookie = signCookie.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString("; ")
                            hdrs["Cookie"] = cleanCookie
                            hdrs["Edge-Cache-Cookie"] = signCookie.substringAfter("Edge-Cache-Cookie=").substringBefore(";")
                        }
                        val resName = if (bestRes >= 2160) "4K" else "${bestRes}p"
                        val label = "MovieBox DASH $resName ($targetLang)"
                        val dashStreamId = dObj.get("id")?.asString?.trim().orEmpty()
                        if (dashStreamId.isNotBlank() && dashStreamId != "0" && rawCaptionsList.isEmpty()) {
                            try {
                                val capParams = mutableListOf(
                                    "format=DASH",
                                    "id=$dashStreamId",
                                    "subjectId=$subjectId"
                                )
                                if (effectiveDetailPath.isNotBlank()) {
                                    capParams.add("detailPath=${java.net.URLEncoder.encode(effectiveDetailPath, "UTF-8")}")
                                }
                                val capUrl = "https://h5-api.aoneroom.com/wefeed-h5api-bff/subject/caption?${capParams.joinToString("&")}"
                                val capReq = Request.Builder()
                                    .url(capUrl)
                                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                                    .header("Accept", "application/json")
                                    .header("Referer", "https://movibox.net/")
                                    .header("X-Client-Info", "{\"timezone\":\"$tz\"}")
                                    .header("X-Source", "")
                                    .header("x-fetc-url", "h5sec\u00a0")
                                    .header("x-fetch-thief", "everyday\u00a0")
                                    .build()
                                client.newCall(capReq).execute().use { capResp ->
                                    if (capResp.isSuccessful) {
                                        val capBody = capResp.body?.string()
                                        val capArr = capBody?.let {
                                            gson.fromJson(it, JsonObject::class.java)
                                                ?.getAsJsonObject("data")
                                                ?.getAsJsonArray("captions")
                                        }
                                        capArr?.forEach { ce ->
                                            if (ce.isJsonObject) rawCaptionsList.add(ce.asJsonObject)
                                        }
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                        outStreams.add(
                            StreamSource(
                                quality = resName,
                                format = "DASH",
                                url = url,
                                headers = hdrs,
                                sizeBytes = sizeBytes,
                                directFile = false,
                                codec = codec,
                                label = if (isDashPreview) "$label (Sample)" else label,
                                provider = "moviebox",
                                audioLangs = targetLang,
                                title = if (isDashPreview) "$label (Sample)" else label,
                                sizeFormatted = formattedSize,
                                sourceQualityTag = if (isDashPreview) "Preview" else "Adaptive DASH",
                                category = if (bestRes >= 2160) "2160p / 4K" else "${bestRes}p",
                                isLockerUrl = false
                            )
                        )
                    }
                }
            }

            for (cObj in rawCaptionsList) {
                val url = cObj.get("url")?.asString ?: continue
                if (url.isBlank() || url.contains("aa348f2541d13ffe")) continue
                val rawName = cObj.get("lanName")?.asString ?: cObj.get("lan")?.asString ?: "Unknown"
                val normalizedLang = normalizeSubtitleLanguage(rawName, cObj.get("lan")?.asString)
                val trackId = "mb_h5_sub_${outSubs.size}_${cObj.get("id")?.asString ?: ""}"
                outSubs.add(
                    SubtitleTrack(
                        id = trackId,
                        language = normalizedLang,
                        label = normalizedLang,
                        url = url,
                        format = if (url.contains(".vtt", ignoreCase = true)) "VTT" else "SRT"
                    )
                )
            }
        } catch (_: Exception) {}
        outStreams to outSubs
    }

    private suspend fun ensureSession(): String = withContext(Dispatchers.IO) {
        authToken?.let { return@withContext it }

        val path = "/wefeed-mobile-bff/user-api/visitor-login"
        val bodyStr = "{}"
        val res = requestHosts("POST", path, bodyStr, null)
        val dataObj = res.getAsJsonObject("data") ?: res
        val token = dataObj.get("token")?.asString ?: throw IllegalStateException("Missing MovieBox token")
        authToken = token
        token
    }

    private suspend fun requestHosts(
        method: String,
        pathAndQuery: String,
        body: String?,
        token: String?
    ): JsonObject = withContext(Dispatchers.IO) {
        val startIdx = activeHostIndex
        var lastErr = ""

        for (i in hostPool.indices) {
            val idx = (startIdx + i) % hostPool.size
            val base = hostPool[idx]
            val url = "$base$pathAndQuery"

            suspend fun createRequest(customHeaders: Map<String, String>? = null): Request {
                val headers = customHeaders ?: try {
                    val localSigned = MovieBoxSigner.buildSignedHeaders(method, url, body, token)
                    if (localSigned.isNotEmpty()) localSigned
                    else backendRepository?.signMoviebox(method, url, body, token) ?: emptyMap()
                } catch (_: Exception) {
                    backendRepository?.signMoviebox(method, url, body, token) ?: emptyMap()
                }

                val reqBuilder = Request.Builder().url(url)
                headers.forEach { (k, v) -> reqBuilder.header(k, v) }
                if (preferWithheldViewer.get()) {
                    reqBuilder.header("cloudfront-viewer-address", "0.0.0.0:443")
                }

                if (method.equals("POST", ignoreCase = true)) {
                    val bytes = (body ?: "{}").toByteArray(java.nio.charset.StandardCharsets.UTF_8)
                    val mediaType = "application/json".toMediaType()
                    val reqBody = bytes.toRequestBody(mediaType, 0, bytes.size)
                    reqBuilder.post(reqBody)
                } else {
                    reqBuilder.get()
                }
                return reqBuilder.build()
            }

            try {
                var response = client.newCall(createRequest()).execute()

                response.headers.getDate("Date")?.time?.let { serverMs ->
                    val offset = serverMs - System.currentTimeMillis()
                    MovieBoxSigner.serverTimeOffsetMs = offset
                }

                if (response.code == 440) {
                    response.close()
                    val retrySigned = MovieBoxSigner.buildSignedHeaders(method, url, body, token)
                    response = client.newCall(createRequest(retrySigned)).execute()
                }
                if (response.code in listOf(403, 406, 429, 451) && !preferWithheldViewer.get()) {
                    response.close()
                    preferWithheldViewer.set(true)
                    val retrySigned = MovieBoxSigner.buildSignedHeaders(method, url, body, token)
                    response = client.newCall(createRequest(retrySigned)).execute()
                    if (!response.isSuccessful) {
                        preferWithheldViewer.set(false)
                    }
                }

                response.use { resp ->
                    resp.header("x-user")?.let { xUser ->
                        try {
                            val parsed = gson.fromJson(xUser, JsonObject::class.java)
                            parsed.get("token")?.asString?.let { t -> if (t.isNotBlank()) authToken = t }
                        } catch (_: Exception) {}
                    }

                    if (resp.isSuccessful) {
                        activeHostIndex = idx
                        val text = resp.body?.string() ?: "{}"
                        logD("MovieBox", "Success on $url: ${text.take(100)}")
                        return@withContext gson.fromJson(text, JsonObject::class.java)
                    } else {
                        val errBody = resp.body?.string() ?: ""
                        logE("MovieBox", "Host $base failed with code ${resp.code}: $errBody")
                        if (resp.code == 401) {
                            authToken = null
                        }
                        lastErr = "HTTP ${resp.code} $errBody"
                    }
                }
            } catch (e: Exception) {
                logE("MovieBox", "Exception on $url", e)
                lastErr = e.message ?: "Unknown fetch error"
            }
        }
        logE("MovieBox", "All hosts failed. Last: $lastErr")
        throw IllegalStateException("All MovieBox hosts failed. Last error: $lastErr")
    }

    private sealed class CatalogStage {
        abstract val maxPages: Int

        data class TabStage(
            val tabId: Int,
            val requiredSubjectType: Int = 0,
            override val maxPages: Int = 4
        ) : CatalogStage()

        data class SearchStage(
            val keyword: String,
            val subjectType: Int = 0,
            val strictGenre: String? = null,
            val adultOnly: Boolean = false,
            override val maxPages: Int = 8
        ) : CatalogStage()
    }

    private data class CatalogCursor(
        val stages: List<CatalogStage>,
        var stageIndex: Int = 0,
        var stagePage: Int = 1,
        var exhausted: Boolean = false,
        var deliveredCount: Int = 0,
        val seenIds: MutableSet<String> = HashSet(),
        val buffer: MutableList<MediaItem> = ArrayList()
    )

    private data class SearchRawResult(
        val objects: List<JsonObject>,
        val hasMore: Boolean,
        val totalCount: Int
    )

    private data class ParsedSubject(
        val item: MediaItem,
        val isAdult: Boolean,
        val subjectType: Int,
        val country: String,
        val language: String
    )

    private val catalogCursors = ConcurrentHashMap<String, CatalogCursor>()
    private val catalogMutexes = ConcurrentHashMap<String, Mutex>()

    fun getGenres(): List<MovieBoxGenre> = listOf(
        MovieBoxGenre("Action", "action"),
        MovieBoxGenre("Adventure", "adventure"),
        MovieBoxGenre("Animation", "animation"),
        MovieBoxGenre("Anime", "anime"),
        MovieBoxGenre("Biography", "biography"),
        MovieBoxGenre("Comedy", "comedy"),
        MovieBoxGenre("Crime", "crime"),
        MovieBoxGenre("Documentary", "documentary"),
        MovieBoxGenre("Drama", "drama"),
        MovieBoxGenre("Family", "family"),
        MovieBoxGenre("Fantasy", "fantasy"),
        MovieBoxGenre("History", "history"),
        MovieBoxGenre("Horror", "horror"),
        MovieBoxGenre("K-Drama", "k-drama"),
        MovieBoxGenre("Mystery", "mystery"),
        MovieBoxGenre("Romance", "romance"),
        MovieBoxGenre("Sci-Fi", "sci-fi"),
        MovieBoxGenre("Sport", "sport"),
        MovieBoxGenre("Thriller", "thriller"),
        MovieBoxGenre("War", "war"),
        MovieBoxGenre("Western", "western"),
        MovieBoxGenre("18+", "18+", isAdult = true)
    )

    fun isAdultMediaItem(item: MediaItem): Boolean {
        if (item.genres.any { isAdultGenreToken(it) }) return true
        val combined = buildString {
            append(item.title)
            if (!item.overview.isNullOrBlank()) {
                append(' ')
                append(item.overview)
            }
            if (!item.posterUrl.isNullOrBlank()) {
                append(' ')
                append(item.posterUrl)
            }
        }
        return containsAdultTextSignal(combined)
    }

    private fun isAdultGenreToken(token: String): Boolean {
        val norm = token.trim().lowercase()
        if (norm.isEmpty() || norm == "young adult") return false
        return norm in ADULT_GENRE_TOKENS || ADULT_18_PLUS_REGEX.containsMatchIn(norm)
    }

    private fun containsAdultTextSignal(text: String): Boolean {
        if (text.isBlank()) return false
        val cleaned = text.replace(Regex("young\\s+adult", RegexOption.IGNORE_CASE), " ")
        return ADULT_CONTENT_REGEX.containsMatchIn(cleaned) || ADULT_18_PLUS_REGEX.containsMatchIn(cleaned)
    }

    private fun safeBoolean(obj: JsonObject, vararg fields: String): Boolean {
        for (field in fields) {
            val elem = obj.get(field) ?: continue
            if (elem.isJsonNull || !elem.isJsonPrimitive) continue
            try {
                val p = elem.asJsonPrimitive
                if (p.isBoolean && p.asBoolean) return true
                if (p.isNumber && p.asInt == 1) return true
                val s = p.asString.trim().lowercase()
                if (s == "true" || s == "1") return true
            } catch (_: Exception) {}
        }
        return false
    }

    private fun isAdultSubject(
        obj: JsonObject,
        title: String,
        description: String?,
        genres: List<String>
    ): Boolean {
        if (safeBoolean(obj, "isAdult", "adult", "is18Plus", "restrict", "isRestrict", "porn")) {
            return true
        }
        val limitAge = safeInt(obj, "limitAge", "ageLimit", "minAge", default = 0)
        if (limitAge >= 18) return true

        val ratingFields = listOf("ageRating", "contentRating", "certification", "ratingLevel", "ageLevel")
        for (f in ratingFields) {
            val valStr = obj.get(f)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim() ?: continue
            if (ADULT_RATING_REGEX.matches(valStr)) return true
        }

        if (genres.any { isAdultGenreToken(it) }) return true

        val extraFields = listOf("tag", "tags", "label", "labels", "categoryName", "studio", "company", "subTitle", "subtitle")
        val extraText = buildString {
            append(title)
            if (!description.isNullOrBlank()) {
                append(' ')
                append(description)
            }
            for (f in extraFields) {
                val elem = obj.get(f) ?: continue
                if (elem.isJsonNull) continue
                if (elem.isJsonPrimitive) {
                    append(' ')
                    append(elem.asString)
                } else if (elem.isJsonArray) {
                    elem.asJsonArray.forEach { el ->
                        if (!el.isJsonNull && el.isJsonPrimitive) {
                            append(' ')
                            append(el.asString)
                        }
                    }
                }
            }
        }
        return containsAdultTextSignal(extraText)
    }

    private fun extractGenres(obj: JsonObject): List<String> {
        val result = mutableListOf<String>()
        val seen = HashSet<String>()
        fun addToken(raw: String) {
            raw.split(",", "/", "|", ";").forEach { part ->
                val clean = part.trim()
                if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                    result.add(clean)
                }
            }
        }
        for (field in listOf("genre", "genres")) {
            val gElem = obj.get(field) ?: continue
            if (gElem.isJsonNull) continue
            if (gElem.isJsonArray) {
                gElem.asJsonArray.forEach { g ->
                    if (!g.isJsonNull && g.isJsonPrimitive) addToken(g.asString)
                }
            } else if (gElem.isJsonPrimitive) {
                addToken(gElem.asString)
            }
        }
        return result
    }

    private fun parseSubject(obj: JsonObject): ParsedSubject? {
        val hasResource = obj.get("hasResource")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean ?: true
        if (!hasResource) {
            return null
        }
        val id = obj.get("subjectId")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()
            ?: obj.get("id")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()
            ?: return null
        if (id.isBlank() || id == "0") return null

        val sType = safeInt(obj, "subjectType", "stype", default = 1)
        if (sType != 1 && sType != 2 && sType != 7) return null

        val seNum = safeInt(obj, "season", "se", default = 0).takeIf { it > 0 }
        val uniqueId = if (seNum != null && seNum > 0) "$id:s$seNum" else id
        val title = obj.get("title")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()
            ?: obj.get("name")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()
            ?: obj.get("subjectName")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()
            ?: return null
        if (title.isBlank()) return null

        val isSeries = sType == 2 || sType == 7
        val rawYear = obj.get("releaseDate")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
            ?: obj.get("releaseTime")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
            ?: obj.get("year")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
            ?: ""
        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawYear)?.value ?: rawYear.take(4).takeIf { it.all(Char::isDigit) && it.length == 4 }
        val cover = extractCoverUrl(obj)
        val score = safeFloat(obj, "score", "imdbRatingValue", "imdbRate")
        val description = obj.get("description")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
            ?: obj.get("intro")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
        val genresList = extractGenres(obj)
        val country = obj.get("countryName")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString ?: ""
        val language = obj.get("language")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString ?: ""
        val isAdult = isAdultSubject(obj, title, description, genresList)

        val mediaItem = MediaItem(
            id = "moviebox:$uniqueId",
            title = title,
            mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
            year = year,
            rating = score,
            posterUrl = cover,
            overview = description,
            genres = genresList,
            provider = "moviebox"
        )
        return ParsedSubject(
            item = mediaItem,
            isAdult = isAdult,
            subjectType = sType,
            country = country,
            language = language
        )
    }

    private suspend fun searchRaw(
        query: String,
        page: Int = 1,
        subjectType: Int = 0,
        perPage: Int = SEARCH_MAX_PER_PAGE,
        probeTracker: ProviderProbeTracker? = null
    ): SearchRawResult = withContext(Dispatchers.IO) {
        try {
            val token = ensureSession()
            val safePerPage = perPage.coerceIn(1, SEARCH_MAX_PER_PAGE)
            var anySearchSucceeded = false
            var lastSearchEx: Exception? = null
            var pagerHasMore: Boolean? = null
            var pagerTotalCount = 0

            val payloadV2 = JsonObject().apply {
                addProperty("keyword", query)
                addProperty("page", page)
                addProperty("perPage", safePerPage)
                addProperty("subjectType", subjectType)
            }
            var res = try {
                requestHosts("POST", "/wefeed-mobile-bff/subject-api/search/v2", gson.toJson(payloadV2), token).also {
                    anySearchSucceeded = true
                }
            } catch (e: Exception) {
                lastSearchEx = e
                null
            }

            val subjectElements = mutableListOf<JsonObject>()
            if (res != null) {
                val dataObj = res.getAsJsonObject("data") ?: res
                val pagerObj = dataObj.getAsJsonObject("pager") ?: res.getAsJsonObject("pager")
                if (pagerObj != null) {
                    pagerHasMore = pagerObj.get("hasMore")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean
                    pagerTotalCount = safeInt(pagerObj, "totalCount", "total", default = 0)
                }
                val resultsArr = dataObj.getAsJsonArray("results")
                if (resultsArr != null && resultsArr.size() > 0) {
                    for (elem in resultsArr) {
                        if (!elem.isJsonObject) continue
                        val subs = elem.asJsonObject.getAsJsonArray("subjects")
                        if (subs != null) {
                            for (s in subs) {
                                if (s.isJsonObject) subjectElements.add(s.asJsonObject)
                            }
                        }
                    }
                }
                if (subjectElements.isEmpty()) {
                    val fallback = dataObj.getAsJsonArray("items") ?: dataObj.getAsJsonArray("list")
                    fallback?.forEach { if (it.isJsonObject) subjectElements.add(it.asJsonObject) }
                }
            }

            if (subjectElements.isEmpty()) {
                val payloadV1 = JsonObject().apply {
                    addProperty("keyword", query)
                    addProperty("page", page)
                    addProperty("perPage", safePerPage)
                    if (subjectType != 0) addProperty("subjectType", subjectType)
                }
                res = try {
                    requestHosts("POST", "/wefeed-mobile-bff/subject-api/search", gson.toJson(payloadV1), token).also {
                        anySearchSucceeded = true
                    }
                } catch (e: Exception) {
                    if (lastSearchEx == null) lastSearchEx = e
                    null
                }
                if (res != null) {
                    val dataObj = res.getAsJsonObject("data") ?: res
                    val pagerObj = dataObj.getAsJsonObject("pager") ?: res.getAsJsonObject("pager")
                    if (pagerObj != null) {
                        pagerHasMore = pagerObj.get("hasMore")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean
                        pagerTotalCount = safeInt(pagerObj, "totalCount", "total", default = 0)
                    }
                    val fallback = dataObj.getAsJsonArray("items")
                        ?: dataObj.getAsJsonArray("list")
                        ?: res.getAsJsonArray("items")
                    fallback?.forEach { if (it.isJsonObject) subjectElements.add(it.asJsonObject) }
                }
            }

            if (anySearchSucceeded) {
                probeTracker?.recordSearchResponse(200)
            } else if (lastSearchEx != null) {
                probeTracker?.recordSearchException(lastSearchEx)
            }

            val computedHasMore = pagerHasMore ?: (subjectElements.size >= (safePerPage / 2).coerceAtLeast(10))
            SearchRawResult(
                objects = subjectElements,
                hasMore = computedHasMore && subjectElements.isNotEmpty(),
                totalCount = pagerTotalCount
            )
        } catch (e: Exception) {
            logE("MovieBox", "search failed for '$query'", e)
            probeTracker?.recordSearchException(e)
            SearchRawResult(emptyList(), hasMore = false, totalCount = 0)
        }
    }

    suspend fun search(
        query: String,
        page: Int = 1,
        subjectType: Int = 0,
        probeTracker: ProviderProbeTracker? = null,
        perPage: Int = SEARCH_MAX_PER_PAGE,
        includeAdult: Boolean = false
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val raw = searchRaw(query, page, subjectType, perPage, probeTracker)
        val items = mutableListOf<MediaItem>()
        val seenIds = HashSet<String>()
        for (obj in raw.objects) {
            val parsed = parseSubject(obj) ?: continue
            if (!includeAdult && parsed.isAdult) continue
            if (seenIds.add(parsed.item.id)) {
                items.add(parsed.item)
            }
        }
        items
    }

    private fun extractCoverUrl(obj: JsonObject): String? {
        val coverElem = obj.get("cover")
        if (coverElem != null && !coverElem.isJsonNull) {
            if (coverElem.isJsonObject) {
                val u = coverElem.asJsonObject.get("url")?.takeIf { !it.isJsonNull }?.asString
                if (!u.isNullOrBlank()) return u
            } else if (coverElem.isJsonPrimitive) {
                val u = coverElem.asString
                if (!u.isNullOrBlank()) return u
            }
        }
        val posterElem = obj.get("poster")
        if (posterElem != null && !posterElem.isJsonNull) {
            if (posterElem.isJsonObject) {
                val u = posterElem.asJsonObject.get("url")?.takeIf { !it.isJsonNull }?.asString
                if (!u.isNullOrBlank()) return u
            } else if (posterElem.isJsonPrimitive) {
                val u = posterElem.asString
                if (!u.isNullOrBlank()) return u
            }
        }
        return obj.get("coverUrl")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("posterUrl")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("cover_url")?.takeIf { !it.isJsonNull }?.asString
    }

    private fun extractSubjectsFromContainer(
        elem: JsonElement?,
        out: MutableList<JsonObject>,
        depth: Int = 0
    ) {
        if (elem == null || elem.isJsonNull || depth > 7) return
        if (elem.isJsonArray) {
            elem.asJsonArray.forEach { child ->
                extractSubjectsFromContainer(child, out, depth + 1)
            }
            return
        }
        if (!elem.isJsonObject) return
        val obj = elem.asJsonObject

        val nestedSubject = obj.get("subject")?.takeIf { it.isJsonObject }?.asJsonObject
        if (nestedSubject != null) {
            out.add(nestedSubject)
        } else if ((obj.has("subjectId") || obj.has("id")) && (obj.has("title") || obj.has("name"))) {
            val sType = safeInt(obj, "subjectType", "stype", default = 1)
            if (sType == 1 || sType == 2 || sType == 7) {
                out.add(obj)
            }
        }

        val containerKeys = listOf("list", "items", "subjects", "movieList", "operatingList", "customData", "data", "results")
        for (key in containerKeys) {
            if (obj.has(key)) {
                extractSubjectsFromContainer(obj.get(key), out, depth + 1)
            }
        }
    }

    private suspend fun fetchTabOperatingSubjects(
        tabId: Int,
        page: Int,
        pageSize: Int = CATALOG_PAGE_SIZE
    ): Pair<List<JsonObject>, Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = ensureSession()
            val res = try {
                requestHosts(
                    "GET",
                    "/wefeed-mobile-bff/tab-operating?tabId=$tabId&page=$page&pageSize=$pageSize",
                    null,
                    token
                )
            } catch (e: Exception) {
                if (pageSize > SEARCH_MAX_PER_PAGE &&
                    (e.message?.contains("400") == true || e.message?.contains("LIMIT_EXCEED") == true)
                ) {
                    requestHosts(
                        "GET",
                        "/wefeed-mobile-bff/tab-operating?tabId=$tabId&page=$page&pageSize=$SEARCH_MAX_PER_PAGE",
                        null,
                        token
                    )
                } else {
                    throw e
                }
            }
            val dataObj = res.getAsJsonObject("data") ?: res
            val extracted = mutableListOf<JsonObject>()
            extractSubjectsFromContainer(dataObj, extracted)
            val pagerObj = dataObj.getAsJsonObject("pager") ?: res.getAsJsonObject("pager")
            val hasMore = pagerObj?.get("hasMore")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean
                ?: (extracted.size >= 12)
            Pair(extracted, hasMore && extracted.isNotEmpty())
        } catch (_: Exception) {
            Pair(emptyList(), false)
        }
    }

    private fun matchesGenreFilter(parsed: ParsedSubject, targetGenre: String): Boolean {
        val target = targetGenre.trim().lowercase()
        val itemGenres = parsed.item.genres.map { it.trim().lowercase() }
        return when (target) {
            "sci-fi" -> itemGenres.any { it.contains("sci-fi") || it.contains("science fiction") || it == "scifi" }
            "k-drama" -> {
                val isKorean = parsed.country.contains("korea", ignoreCase = true) ||
                    parsed.language.contains("korean", ignoreCase = true)
                itemGenres.any { it.contains("k-drama") || it.contains("korean") } ||
                    (isKorean && (itemGenres.any { it.contains("drama") } || parsed.item.mediaType == MediaType.SERIES))
            }
            "anime" -> itemGenres.any { it.contains("anime") || it.contains("animation") }
            else -> itemGenres.any { it.contains(target) }
        }
    }

    fun getLanguages(): List<String> = listOf(
        "Hindi",
        "English",
        "Tamil",
        "Telugu",
        "Bengali",
        "Malayalam",
        "Kannada",
        "Punjabi",
        "Marathi",
        "Korean",
        "Japanese",
        "Chinese",
        "Spanish",
        "French",
        "Arabic"
    )

    private fun matchesLanguageFilter(parsed: ParsedSubject, targetLanguage: String): Boolean {
        val target = targetLanguage.trim().lowercase()
        val lang = parsed.language.lowercase()
        val country = parsed.country.lowercase()
        val title = parsed.item.title.lowercase()
        return when (target) {
            "hindi" -> lang.contains("hindi") || title.contains("[hindi") || title.contains("hindi") || country.contains("india")
            "english" -> lang.contains("english") || title.contains("[english") || country.contains("united states") || country.contains("usa") || country.contains("uk")
            "tamil" -> lang.contains("tamil") || title.contains("[tamil") || title.contains("tamil")
            "telugu" -> lang.contains("telugu") || title.contains("[telugu") || title.contains("telugu")
            "bengali" -> lang.contains("bengali") || lang.contains("bangla") || title.contains("[bengali") || title.contains("[bangla")
            "malayalam" -> lang.contains("malayalam") || title.contains("[malayalam") || title.contains("malayalam")
            "kannada" -> lang.contains("kannada") || title.contains("[kannada") || title.contains("kannada")
            "punjabi" -> lang.contains("punjabi") || title.contains("[punjabi") || title.contains("punjabi")
            "marathi" -> lang.contains("marathi") || title.contains("[marathi") || title.contains("marathi")
            "korean" -> lang.contains("korean") || title.contains("[korean") || country.contains("korea")
            "japanese" -> lang.contains("japanese") || title.contains("[japanese") || country.contains("japan")
            "chinese" -> lang.contains("chinese") || lang.contains("mandarin") || title.contains("[chinese") || country.contains("china")
            "spanish" -> lang.contains("spanish") || title.contains("[spanish") || country.contains("spain") || country.contains("mexico")
            "french" -> lang.contains("french") || title.contains("[french") || country.contains("france")
            "arabic" -> lang.contains("arabic") || title.contains("[arabic")
            else -> lang.contains(target) || title.contains("[$target") || title.contains(target)
        }
    }

    private fun buildCatalogStages(type: String?, genre: String?, language: String? = null): List<CatalogStage> {
        val stype = when (type?.lowercase()) {
            "movie", "movies" -> 1
            "series", "tv" -> 2
            else -> 0
        }
        val cleanGenre = genre?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val cleanLang = language?.trim()?.takeIf { it.isNotEmpty() }

        if (cleanLang != null) {
            val langLower = cleanLang.lowercase()
            val seedQueries = when (langLower) {
                "hindi" -> listOf("[Hindi]", "Hindi", "2026 Hindi", "2025 Hindi", "2024 Hindi", "Bollywood", "Hindi Dubbed")
                "english" -> listOf("2026", "2025", "2024", "The", "Hollywood", "Action")
                "korean" -> listOf("Korean", "[Korean]", "K-Drama", "2026 Korean", "2025 Korean", "Seoul")
                "japanese" -> listOf("Japanese", "[Japanese]", "Anime", "2026 Japanese", "Tokyo")
                "chinese" -> listOf("Chinese", "[Chinese]", "C-Drama", "Donghua", "2026 Chinese")
                "spanish" -> listOf("Spanish", "[Spanish]", "2025 Spanish", "Mexico", "Spain")
                "french" -> listOf("French", "[French]", "2025 French", "Paris")
                "bengali" -> listOf("Bengali", "Bangla", "[Bengali]", "Kolkata")
                else -> listOf("[$cleanLang]", cleanLang, "2026 $cleanLang", "2025 $cleanLang", "2024 $cleanLang")
            }
            val strictGenre = cleanGenre?.takeUnless { it == "trending" || it == "18+" || it == "adult" }
            return seedQueries.map { q ->
                CatalogStage.SearchStage(
                    keyword = if (strictGenre != null) "$q $strictGenre" else q,
                    subjectType = stype,
                    strictGenre = strictGenre,
                    maxPages = 6
                )
            }
        }

        if (cleanGenre == "18+" || cleanGenre == "adult") {
            return listOf(
                CatalogStage.TabStage(tabId = 9, requiredSubjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("Vivamax", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("Ullu", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("Hentai", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("Digital Playground", subjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("Brazzers", subjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("Erotic", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("18+", subjectType = stype, adultOnly = true, maxPages = 6),
                CatalogStage.SearchStage("Adult", subjectType = stype, adultOnly = true, maxPages = 6)
            )
        }

        if (cleanGenre == "trending") {
            return listOf(
                CatalogStage.TabStage(tabId = 1, requiredSubjectType = stype, maxPages = 4),
                CatalogStage.SearchStage("2026", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("2025", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("2024", subjectType = stype, maxPages = 6),
                CatalogStage.SearchStage("Popular", subjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("Top", subjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("Season", subjectType = stype, maxPages = 5),
                CatalogStage.SearchStage("The", subjectType = stype, maxPages = 5)
            )
        }

        if (cleanGenre != null) {
            val stages = mutableListOf<CatalogStage>()
            if (cleanGenre == "anime") {
                stages.add(CatalogStage.TabStage(tabId = 8, requiredSubjectType = stype, maxPages = 4))
            } else if (cleanGenre == "k-drama") {
                stages.add(CatalogStage.TabStage(tabId = 18, requiredSubjectType = stype, maxPages = 4))
            }

            val primaryKeywords = when (cleanGenre) {
                "k-drama" -> listOf("Korean", "K-Drama", "Seoul")
                "sci-fi" -> listOf("Sci-Fi", "Science Fiction")
                "anime" -> listOf("Anime", "Donghua")
                else -> listOf(genre.trim())
            }
            for (kw in primaryKeywords) {
                stages.add(
                    CatalogStage.SearchStage(
                        keyword = kw,
                        subjectType = stype,
                        strictGenre = null,
                        maxPages = 8
                    )
                )
            }

            val expansionKeywords = listOf(
                "2026", "2025", "2024", "2023", "2022",
                "The", "Love", "Dark", "Man", "Night", "World", "Last", "Dead", "Star", "House"
            )
            for (kw in expansionKeywords) {
                stages.add(
                    CatalogStage.SearchStage(
                        keyword = kw,
                        subjectType = stype,
                        strictGenre = cleanGenre,
                        maxPages = 6
                    )
                )
            }
            return stages
        }

        return when (stype) {
            1 -> {
                val movieKeywords = listOf(
                    "2026", "2025", "2024", "2023", "2022", "2021", "2020",
                    "The", "Love", "Dark", "Man", "Night", "World", "Last",
                    "Dead", "Star", "King", "House", "City", "Blood", "Secret", "Game"
                )
                listOf(CatalogStage.TabStage(tabId = 2, requiredSubjectType = 1, maxPages = 4)) +
                    movieKeywords.map { CatalogStage.SearchStage(it, subjectType = 1, maxPages = 6) }
            }
            2 -> {
                val seriesKeywords = listOf(
                    "Season", "2026", "2025", "2024", "2023", "2022",
                    "The", "Love", "House", "Dark", "Law", "Crime", "Star",
                    "King", "Life", "City", "Game", "Blood", "World", "Night"
                )
                listOf(
                    CatalogStage.TabStage(tabId = 19, requiredSubjectType = 2, maxPages = 4),
                    CatalogStage.TabStage(tabId = 5, requiredSubjectType = 2, maxPages = 4)
                ) + seriesKeywords.map { CatalogStage.SearchStage(it, subjectType = 2, maxPages = 6) }
            }
            else -> {
                val allKeywords = listOf(
                    "2026", "2025", "2024", "2023", "Season", "The",
                    "Love", "Dark", "Action", "Night", "World", "Last",
                    "Dead", "Star", "King", "House", "City", "Secret", "Game", "Fire", "Shadow", "Life", "Blood"
                )
                listOf(
                    CatalogStage.TabStage(tabId = 1, maxPages = 4),
                    CatalogStage.TabStage(tabId = 2, maxPages = 4),
                    CatalogStage.TabStage(tabId = 19, maxPages = 4),
                    CatalogStage.TabStage(tabId = 18, maxPages = 4)
                ) + allKeywords.map { CatalogStage.SearchStage(it, subjectType = 0, maxPages = 6) }
            }
        }
    }

    suspend fun getCatalog(
        type: String? = null,
        genre: String? = null,
        page: Int = 1,
        language: String? = null
    ): Pair<List<MediaItem>, Int> = withContext(Dispatchers.IO) {
        val cleanGenre = genre?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val cleanLang = language?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val isAdultMode = cleanGenre == "18+" || cleanGenre == "adult"
        val filterKey = "${type.orEmpty().lowercase()}|${cleanGenre.orEmpty()}|${cleanLang.orEmpty()}"
        val mutex = catalogMutexes.getOrPut(filterKey) { Mutex() }

        mutex.withLock {
            val cursor = if (page <= 1 || !catalogCursors.containsKey(filterKey)) {
                CatalogCursor(stages = buildCatalogStages(type, genre, language)).also {
                    catalogCursors[filterKey] = it
                }
            } else {
                catalogCursors.getValue(filterKey)
            }

            var fetchAttempts = 0
            val maxFetchAttempts = 18
            while (cursor.buffer.size < CATALOG_PAGE_SIZE &&
                !cursor.exhausted &&
                cursor.stageIndex < cursor.stages.size &&
                fetchAttempts < maxFetchAttempts
            ) {
                fetchAttempts++
                val stage = cursor.stages[cursor.stageIndex]
                var addedThisStep = 0
                val upstreamHasMore: Boolean

                when (stage) {
                    is CatalogStage.TabStage -> {
                        val (rawObjects, hasMore) = fetchTabOperatingSubjects(
                            tabId = stage.tabId,
                            page = cursor.stagePage,
                            pageSize = CATALOG_PAGE_SIZE
                        )
                        upstreamHasMore = hasMore
                        for (obj in rawObjects) {
                            val parsed = parseSubject(obj) ?: continue
                            if (stage.requiredSubjectType != 0 && parsed.subjectType != stage.requiredSubjectType) {
                                continue
                            }
                            if (!isAdultMode && parsed.isAdult) continue
                            if (cursor.seenIds.add(parsed.item.id)) {
                                cursor.buffer.add(parsed.item)
                                addedThisStep++
                            }
                        }
                    }

                    is CatalogStage.SearchStage -> {
                        val raw = searchRaw(
                            query = stage.keyword,
                            page = cursor.stagePage,
                            subjectType = stage.subjectType,
                            perPage = SEARCH_MAX_PER_PAGE
                        )
                        upstreamHasMore = raw.hasMore
                        for (obj in raw.objects) {
                            val parsed = parseSubject(obj) ?: continue
                            if (isAdultMode) {
                                if (stage.adultOnly && !parsed.isAdult) continue
                            } else {
                                if (parsed.isAdult) continue
                            }
                            if (stage.strictGenre != null && !matchesGenreFilter(parsed, stage.strictGenre)) {
                                continue
                            }
                            if (cleanLang != null && !matchesLanguageFilter(parsed, cleanLang)) {
                                continue
                            }
                            if (cursor.seenIds.add(parsed.item.id)) {
                                cursor.buffer.add(parsed.item)
                                addedThisStep++
                            }
                        }
                    }
                }

                if (!upstreamHasMore || addedThisStep == 0 || cursor.stagePage >= stage.maxPages) {
                    cursor.stageIndex++
                    cursor.stagePage = 1
                } else {
                    cursor.stagePage++
                }

                if (cursor.stageIndex >= cursor.stages.size) {
                    cursor.exhausted = true
                }
            }

            val batchCount = cursor.buffer.size.coerceAtMost(CATALOG_PAGE_SIZE)
            val batch = if (batchCount > 0) {
                ArrayList(cursor.buffer.subList(0, batchCount)).also {
                    cursor.buffer.subList(0, batchCount).clear()
                }
            } else {
                emptyList()
            }
            cursor.deliveredCount += batch.size

            val moreAvailable = cursor.buffer.isNotEmpty() || (!cursor.exhausted && cursor.stageIndex < cursor.stages.size)
            val estimatedTotal = if (moreAvailable) {
                cursor.deliveredCount + CATALOG_PAGE_SIZE
            } else {
                cursor.deliveredCount
            }
            Pair(batch, estimatedTotal)
        }
    }

    suspend fun getDetails(subjectId: String): MediaDetails? = withContext(Dispatchers.IO) {
        try {
            val token = ensureSession()
            val cleanId = subjectId.removePrefix("moviebox:").substringBefore(":").trim()
            val detailsRes = requestHosts("GET", "/wefeed-mobile-bff/subject-api/get?subjectId=$cleanId", null, token)
            val subject = detailsRes.getAsJsonObject("data")?.getAsJsonObject("subject")
                ?: detailsRes.getAsJsonObject("subject")
                ?: detailsRes.getAsJsonObject("data")
                ?: detailsRes

            val idStr = subject.get("subjectId")?.asString ?: subject.get("id")?.asString ?: cleanId
            val title = subject.get("title")?.asString ?: subject.get("name")?.asString ?: "Untitled"
            val sType = safeInt(subject, "subjectType", "stype", default = 1)
            val mediaType = if (sType == 2 || sType == 7) MediaType.SERIES else MediaType.MOVIE

            val rawYear = subject.get("releaseDate")?.asString ?: subject.get("year")?.asString ?: ""
            val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawYear)?.value
            val description = subject.get("description")?.asString ?: subject.get("intro")?.asString
            val cover = extractCoverUrl(subject)
            val rating = safeFloat(subject, "score", "imdbRatingValue")

            val genresList = extractGenres(subject)

            val seasonsList = if (mediaType == MediaType.SERIES) {
                getSeasonInfo(cleanId)
            } else emptyList()

            MediaDetails(
                id = "moviebox:$idStr",
                title = title,
                mediaType = mediaType,
                year = year,
                rating = rating,
                posterUrl = cover,
                backdropUrl = cover,
                overview = description,
                genres = genresList,
                seasons = seasonsList
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getSeasonInfo(subjectId: String): List<Season> = withContext(Dispatchers.IO) {
        try {
            val token = ensureSession()
            val cleanId = subjectId.removePrefix("moviebox:").substringBefore(":").trim()
            val res = requestHosts("GET", "/wefeed-mobile-bff/subject-api/season-info?subjectId=$cleanId", null, token)
            val dataObj = res.getAsJsonObject("data") ?: res
            val seasonsArr = dataObj.getAsJsonArray("seasons") ?: return@withContext emptyList()
            val list = mutableListOf<Season>()
            for (elem in seasonsArr) {
                if (!elem.isJsonObject) continue
                val obj = elem.asJsonObject
                val se = obj.get("se")?.asInt ?: continue
                val maxEp = obj.get("maxEp")?.asInt?.coerceAtLeast(1) ?: 1
                val eps = (1..maxEp).map { ep ->
                    Episode(
                        id = "moviebox:$cleanId:s${se}e${ep}",
                        episodeNumber = ep,
                        seasonNumber = se,
                        title = "Episode $ep"
                    )
                }
                list.add(
                    Season(
                        seasonNumber = se,
                        name = "Season $se",
                        episodeCount = maxEp,
                        episodes = eps
                    )
                )
            }
            list.sortedBy { it.seasonNumber }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun toPlayableManifestUrl(urlStr: String): String? {
        val clean = urlStr.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return null
        if (clean.endsWith(".mpd", ignoreCase = true) || clean.endsWith(".m3u8", ignoreCase = true)) {
            return clean.trimEnd('*', '/')
        }
        val base = clean.replace(Regex("""[*\/]+$"""), "")
        if (base.isEmpty()) return null
        return when {
            base.contains("/hls/") -> "$base/index.m3u8"
            else -> "$base/index.mpd"
        }
    }

    private fun decodeCloudFrontPolicy(rawPolicy: String): String? {
        return try {
            val trimmed = rawPolicy.trim()
            val mapped = buildString {
                for (ch in trimmed) {
                    append(
                        when (ch) {
                            '-' -> '+'
                            '_' -> '='
                            '~' -> '/'
                            else -> ch
                        }
                    )
                }
            }
            val pad = (4 - (mapped.length % 4)) % 4
            val padded = if (pad in 1..3) mapped + "=".repeat(pad) else mapped
            val bytes = java.util.Base64.getDecoder().decode(padded)
            val jsonStr = String(bytes, Charsets.UTF_8)
            val json = gson.fromJson(jsonStr, JsonObject::class.java)
            val statements = json.getAsJsonArray("Statement")
            val resource = statements?.firstOrNull()?.asJsonObject?.get("Resource")?.asString
            if (resource != null) {
                toPlayableManifestUrl(resource)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeUrlPrefix(rawPrefix: String): String? {
        return try {
            val decoded = try {
                java.net.URLDecoder.decode(rawPrefix, "UTF-8")
            } catch (_: Exception) {
                rawPrefix
            }
            val token = decoded.substringBefore(':').trim()
            var clean = token.replace('-', '+').replace('_', '/')
            val pad = (4 - (clean.length % 4)) % 4
            if (pad in 1..3) clean += "=".repeat(pad)
            val bytes = java.util.Base64.getDecoder().decode(clean)
            val urlStr = String(bytes, Charsets.UTF_8)
            toPlayableManifestUrl(urlStr)
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDashManifestFromPolicy(signCookie: String): String? {
        for (part in signCookie.split(';')) {
            val trimmed = part.trim()
            if (trimmed.contains("urlprefix=")) {
                val idx = trimmed.indexOf("urlprefix=")
                val prefixPart = trimmed.substring(idx + "urlprefix=".length)
                val resolved = decodeUrlPrefix(prefixPart)
                if (resolved != null) return resolved
            }
            if (trimmed.startsWith("CloudFront-Policy=")) {
                val policyRaw = trimmed.substring("CloudFront-Policy=".length)
                val resolved = decodeCloudFrontPolicy(policyRaw)
                if (resolved != null) return resolved
            }
        }
        return null
    }

    private fun resolveMasterManifest(streamUrl: String, rawCookie: String?): String {
        if (streamUrl.isNotBlank() && !isDeprecationNoticeUrl(streamUrl)) {
            val cookieRequiresPreview = rawCookie?.contains("/preview/") == true ||
                rawCookie?.contains("urlprefix=") == true
            if (streamUrl.contains("/preview/") && !cookieRequiresPreview) {
                val dePreviewed = streamUrl
                    .replace("/preview/index.mpd", "/index.mpd")
                    .replace("/preview/index.m3u8", "/index.m3u8")
                    .replace("/preview/", "/")
                if (dePreviewed.startsWith("http") && !isDeprecationNoticeUrl(dePreviewed)) {
                    return dePreviewed
                }
            }
            return streamUrl
        }

        if (!rawCookie.isNullOrBlank()) {
            val resolved = resolveDashManifestFromPolicy(rawCookie)
            if (!resolved.isNullOrBlank() && !isDeprecationNoticeUrl(resolved)) {
                return resolved
            }
        }

        return streamUrl
    }

    private fun normalizeAudioLanguage(name: String, lanCode: String? = null, fallback: String = "English"): String {
        val lower = name.trim().lowercase()
        val code = lanCode?.trim()?.lowercase()
        return when {
            lower.contains("hindi") || lower.contains("हिन्दी") || code == "hi" || code == "hin" -> "Hindi"
            lower.contains("tamil") || lower.contains("தமிழ்") || code == "ta" || code == "tam" -> "Tamil"
            lower.contains("telugu") || lower.contains("తెలుగు") || code == "te" || code == "tel" -> "Telugu"
            lower.contains("malayalam") || lower.contains("മലയാളം") || code == "ml" || code == "mal" -> "Malayalam"
            lower.contains("kannada") || lower.contains("ಕನ್ನಡ") || code == "kn" || code == "kan" -> "Kannada"
            lower.contains("bengali") || lower.contains("বাংলা") || code == "bn" || code == "ben" -> "Bengali"
            lower.contains("marathi") || lower.contains("मराठी") || code == "mr" || code == "mar" -> "Marathi"
            lower.contains("punjabi") || lower.contains("ਪੰਜਾਬੀ") || code == "pa" || code == "pan" -> "Punjabi"
            lower.contains("urdu") || lower.contains("اردو") || code == "ur" || code == "urd" -> "Urdu"
            lower.contains("gujarati") || code == "gu" || code == "guj" -> "Gujarati"
            lower.contains("spanish") || lower.contains("español") || lower.contains("esla") || code == "es" || code == "spa" -> "Spanish"
            lower.contains("portuguese") || lower.contains("português") || lower.contains("ptbr") || code == "pt" || code == "por" -> "Portuguese"
            lower.contains("korean") || lower.contains("한국어") || code == "ko" || code == "kor" -> "Korean"
            lower.contains("japanese") || lower.contains("日本語") || code == "ja" || code == "jpn" -> "Japanese"
            lower.contains("chinese") || lower.contains("中文") || code == "zh" || code == "chi" -> "Chinese"
            lower.contains("french") || lower.contains("français") || code == "fr" || code == "fre" -> "French"
            lower.contains("german") || lower.contains("deutsch") || code == "de" || code == "ger" -> "German"
            lower.contains("russian") || lower.contains("русский") || code == "ru" || code == "rus" -> "Russian"
            lower.contains("arabic") || lower.contains("عربي") || code == "ar" || code == "ara" -> "Arabic"
            lower.contains("indonesian") || code == "id" || code == "ind" -> "Indonesian"
            lower.contains("thai") || code == "th" || code == "tha" -> "Thai"
            lower.contains("vietnamese") || code == "vi" || code == "vie" -> "Vietnamese"
            lower.contains("english") || code == "en" || code == "eng" -> "English"
            name.isNotBlank() && !lower.contains("original") && !lower.contains("dub") && name != "Unknown" -> name.trim()
            else -> fallback
        }
    }

    private fun isDeprecationNoticeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("1c7de0bd3393702d9191801f15f88f8d") ||
                lower.contains("9a0461bc39da389663bf3dbb17091d3f") ||
                lower.contains("b164fbfb4347792950bdfbfb563d39d9") ||
                lower.contains("/notice.mp4") ||
                (lower.contains("macdn.aoneroom.com") && lower.contains("/other/"))
    }

    private fun normalizeSubtitleLanguage(name: String, lanCode: String?): String {
        val lower = name.trim().lowercase()
        val code = lanCode?.trim()?.lowercase()
        return when {
            lower.contains("english") || code == "en" || code == "eng" -> "English"
            lower.contains("hindi") || lower.contains("हिन्दी") || code == "hi" || code == "hin" -> "Hindi"
            lower.contains("bengali") || lower.contains("বাংলা") || code == "bn" || code == "ben" -> "Bengali"
            lower.contains("spanish") || lower.contains("español") || code == "es" || code == "spa" -> "Spanish"
            lower.contains("french") || lower.contains("français") || code == "fr" || code == "fre" -> "French"
            lower.contains("arabic") || lower.contains("عربي") || code == "ar" || code == "ara" -> "Arabic"
            lower.contains("tamil") || lower.contains("தமிழ்") || code == "ta" || code == "tam" -> "Tamil"
            lower.contains("telugu") || lower.contains("తెలుగు") || code == "te" || code == "tel" -> "Telugu"
            lower.contains("portuguese") || lower.contains("português") || code == "pt" || code == "por" -> "Portuguese"
            lower.contains("indonesian") || code == "id" || code == "ind" -> "Indonesian"
            lower.contains("malay") || code == "ms" || code == "may" -> "Malay"
            lower.contains("filipino") || lower.contains("tagalog") || code == "fil" || code == "tgl" -> "Filipino"
            lower.contains("german") || lower.contains("deutsch") || code == "de" || code == "ger" -> "German"
            lower.contains("russian") || lower.contains("русский") || code == "ru" || code == "rus" -> "Russian"
            lower.contains("japanese") || lower.contains("日本語") || code == "ja" || code == "jpn" -> "Japanese"
            lower.contains("korean") || lower.contains("한국어") || code == "ko" || code == "kor" -> "Korean"
            lower.contains("chinese") || lower.contains("中文") || code == "zh" || code == "chi" -> "Chinese"
            lower.contains("urdu") || lower.contains("اردو") || code == "ur" || code == "urd" -> "Urdu"
            lower.contains("punjabi") || lower.contains("ਪੰਜਾਬੀ") || code == "pa" || code == "pan" -> "Punjabi"
            name.isNotBlank() && name != "Unknown" -> name
            !lanCode.isNullOrBlank() -> lanCode.uppercase()
            else -> "English"
        }
    }

    private suspend fun getCaptions(subjectId: String, resourceId: String?, token: String): List<SubtitleTrack> {
        val result = mutableListOf<SubtitleTrack>()
        val seen = mutableSetOf<String>()
        val endpoints = mutableListOf<String>()
        if (!resourceId.isNullOrBlank() && resourceId != "0") {
            endpoints.add("/wefeed-mobile-bff/subject-api/get-ext-captions?subjectId=$subjectId&resourceId=$resourceId")
        }
        endpoints.add("/wefeed-mobile-bff/subject-api/get-ext-captions?subjectId=$subjectId&resourceId=0")

        for (path in endpoints) {
            try {
                val res = requestHosts("GET", path, null, token)
                val dataObj = res.getAsJsonObject("data") ?: res
                val captions = dataObj.getAsJsonArray("extCaptions") ?: res.getAsJsonArray("extCaptions")
                if (captions != null) {
                    for (cap in captions) {
                        val cObj = cap.asJsonObject
                        val url = cObj.get("url")?.asString ?: continue
                        if (url.contains("aa348f2541d13ffe") || !seen.add(url)) continue
                        val rawName = cObj.get("lanName")?.asString ?: cObj.get("lan")?.asString ?: "Unknown"
                        val normalizedLang = normalizeSubtitleLanguage(rawName, cObj.get("lan")?.asString)
                        val trackId = "mb_sub_${result.size}_${cObj.get("id")?.asString ?: ""}"
                        result.add(
                            SubtitleTrack(
                                id = trackId,
                                language = normalizedLang,
                                label = normalizedLang,
                                url = url,
                                format = if (url.endsWith(".vtt", ignoreCase = true) || url.contains(".vtt")) "VTT" else "SRT"
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        return result
    }

    private fun extractResolution(s: String?): Int {
        if (s.isNullOrBlank()) return 720
        val upper = s.uppercase()
        return when {
            upper.contains("2160") || upper.contains("4K") -> 2160
            upper.contains("1080") -> 1080
            upper.contains("720") -> 720
            upper.contains("540") -> 540
            upper.contains("480") -> 480
            upper.contains("360") -> 360
            upper.contains("240") -> 240
            else -> 720
        }
    }

    suspend fun resolveStreams(
        subjectId: String,
        season: Int = 0,
        episode: Int = 0,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        try {
            val token = ensureSession()
            val cleanId = subjectId.removePrefix("moviebox:").substringBefore(":").trim()

            val streams = mutableListOf<StreamSource>()
            val seenUrls = mutableSetOf<String>()
            var isMovie = (season == 0 && episode == 0)
            var anyApiSucceeded = false
            var lastStreamEx: Exception? = null
            val supports4k = com.sumanonline.sumanmovies.util.DeviceCapabilities.supports4KHevc()

            var originalAudioSubjectId: String? = null
            data class DubTarget(val id: String, val langName: String, val isOriginal: Boolean)
            val dubTargets = mutableListOf<DubTarget>()

            var detectedOrigLang = "Original"
            var primaryDetailPath = ""
            var cachedPrimaryDetData: JsonObject? = null

            try {
                val detailsRes = requestHosts("GET", "/wefeed-mobile-bff/subject-api/get?subjectId=$cleanId", null, token)
                anyApiSucceeded = true
                val detData = detailsRes.getAsJsonObject("data") ?: detailsRes
                cachedPrimaryDetData = detData
                val subjectObj = detData.getAsJsonObject("subject") ?: detData
                primaryDetailPath = subjectObj.get("detailPath")?.asString
                    ?: detData.get("detailPath")?.asString
                    ?: ""
                val sType = subjectObj.get("subjectType")?.asInt ?: subjectObj.get("stype")?.asInt
                if (sType != null) {
                    isMovie = (sType != 2 && sType != 7)
                }

                val origLangRaw = subjectObj.get("originalLanguage")?.asString
                    ?: subjectObj.get("language")?.asString
                    ?: subjectObj.get("lanName")?.asString
                    ?: detData.get("language")?.asString
                if (!origLangRaw.isNullOrBlank()) {
                    detectedOrigLang = normalizeAudioLanguage(origLangRaw, origLangRaw, fallback = "Original")
                }

                val dubsArr = detData.getAsJsonArray("dubs") ?: subjectObj.getAsJsonArray("dubs")
                if (dubsArr != null && dubsArr.size() > 0) {
                    for (elem in dubsArr) {
                        val dObj = elem.asJsonObject
                        val dubId = dObj.get("subjectId")?.asString ?: dObj.get("id")?.asString ?: continue
                        val rawName = dObj.get("lanName")?.asString ?: dObj.get("language")?.asString ?: dObj.get("lang")?.asString ?: "Unknown"
                        val isOrig = dObj.get("original")?.asBoolean ?: false
                        val cleanLang = when {
                            rawName.contains("Original", ignoreCase = true) || isOrig -> {
                                val specific = normalizeAudioLanguage(rawName, dObj.get("lan")?.asString, fallback = detectedOrigLang)
                                if (specific == "Original" || specific == "English") {
                                    if (detectedOrigLang != "Original") detectedOrigLang else "English"
                                } else specific
                            }
                            else -> normalizeAudioLanguage(rawName, dObj.get("lan")?.asString, fallback = "Dub")
                        }
                        if (isOrig || originalAudioSubjectId == null) {
                            originalAudioSubjectId = dubId
                        }
                        dubTargets.add(DubTarget(dubId, cleanLang, isOrig))
                    }
                }
            } catch (_: Exception) {}

            val defaultCleanLang = if (detectedOrigLang != "Original") detectedOrigLang else "English"
            if (dubTargets.none { it.id == cleanId }) {
                dubTargets.add(0, DubTarget(cleanId, defaultCleanLang, true))
            }

            val primaryTargetLang = dubTargets.firstOrNull { it.id == cleanId }?.langName ?: defaultCleanLang

            val queryTargets = mutableListOf<DubTarget>()
            dubTargets.firstOrNull { it.id == cleanId }?.let { queryTargets.add(it) }
            for (t in dubTargets) {
                if (queryTargets.none { it.id == t.id } && queryTargets.size < 6) {
                    queryTargets.add(t)
                }
            }

            val collectedResourcePairs = mutableListOf<Pair<String, String>>()
            val collectedSubs = mutableListOf<SubtitleTrack>()

            val h5WebResults = coroutineScope {
                queryTargets.map { target ->
                    async {
                        fetchWebDownloadsAndCaptions(
                            subjectId = target.id,
                            season = if (isMovie) 0 else if (season > 0) season else 1,
                            episode = if (isMovie) 0 else if (episode > 0) episode else 1,
                            detailPath = if (target.id == cleanId) primaryDetailPath else "",
                            targetLang = target.langName,
                            supports4k = supports4k
                        )
                    }
                }.awaitAll()
            }

            for ((h5Streams, h5Subs) in h5WebResults) {
                for (st in h5Streams) {
                    val key = "${st.url.substringBefore("?")}#${st.quality}#${st.codec}#${st.audioLangs}"
                    if (seenUrls.add(key)) {
                        streams.add(st)
                    }
                }
                collectedSubs.addAll(h5Subs)
            }

            for (target in queryTargets) {
                val targetId = target.id
                val targetLang = target.langName

                val pathsToTry = mutableListOf<String>()
                val seNum = if (season > 0) season else 1
                val epNum = if (episode > 0) episode else 1
                if (!isMovie) {
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId&se=$seNum&ep=$epNum&isVip=true&X-Play-Mode=2")
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId&se=$seNum&ep=$epNum")
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId&se=$seNum&ep=$epNum&download=true")
                } else {
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId&isVip=true&X-Play-Mode=2")
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId")
                    pathsToTry.add("/wefeed-mobile-bff/subject-api/play-info/v2?subjectId=$targetId&download=true")
                }

                for (playInfoPath in pathsToTry) {
                    try {
                        val res = requestHosts("GET", playInfoPath, null, token)
                        anyApiSucceeded = true
                        val data = res.getAsJsonObject("data") ?: res

                        val streamsArr = data.getAsJsonArray("streams")
                        if (streamsArr != null && streamsArr.size() > 0) {
                            for (s in streamsArr) {
                                val sObj = s.asJsonObject
                                val streamUrl = sObj.get("url")?.asString ?: continue
                                val streamDuration = safeLong(sObj, "duration", default = 0L)
                                val streamResourceId = sObj.get("id")?.asString ?: sObj.get("resourceId")?.asString
                                if (!streamResourceId.isNullOrBlank()) {
                                    collectedResourcePairs.add(Pair(targetId, streamResourceId))
                                }

                                val rawCookie = sObj.get("signCookie")?.asString
                                    ?: sObj.get("cookie")?.asString
                                    ?: sObj.get("sign_cookie")?.asString

                                val effectiveUrl = resolveMasterManifest(streamUrl, rawCookie)
                                if (isDeprecationNoticeUrl(effectiveUrl) || !effectiveUrl.startsWith("http")) continue

                                val is15MinCapped = (isMovie && (streamDuration in 1..915 || effectiveUrl.contains("/preview/"))) ||
                                        (!isMovie && (streamDuration in 1..300 || effectiveUrl.contains("/preview/")))

                                val isDash = effectiveUrl.contains(".mpd") || effectiveUrl.contains("/dash/")
                                val format = if (isDash) "DASH" else "HLS"
                                val codec = sObj.get("codecName")?.asString ?: sObj.get("codec")?.asString ?: "h264"
                                val totalSizeBytes = safeLong(sObj, "size", default = 0L)

                                val headers = mutableMapOf(
                                    "Referer" to "https://sportslive.wine",
                                    "User-Agent" to "com.community.oneroom/50020126 (Linux; U; Android 12; en_US; 22101316G; Build/QP1A.191005.007.A3; Cronet/135.0.7012.3)"
                                )
                                rawCookie?.let { c ->
                                    val cleanCookie = c.split(';')
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() }
                                        .joinToString("; ")
                                    headers["Cookie"] = cleanCookie

                                    if (c.contains("Edge-Cache-Cookie=")) {
                                        val edgeVal = c.substringAfter("Edge-Cache-Cookie=").substringBefore(";")
                                        headers["Edge-Cache-Cookie"] = edgeVal
                                    }
                                }

                                val resStr = sObj.get("resolutions")?.asString
                                    ?: data.get("displayResolutions")?.asString
                                    ?: sObj.get("resolution")?.asString
                                    ?: "1080,720,480"

                                val resList = resStr.split(",")
                                    .mapNotNull { it.trim().filter { ch -> ch.isDigit() }.toIntOrNull() }
                                    .filter { it > 0 }
                                    .filter { it <= 1080 || supports4k }
                                    .distinct()
                                    .sortedDescending()
                                    .ifEmpty { listOf(1080, 720, 480) }

                                val highestRes = resList.first().toDouble()

                                for (res in resList) {
                                    val qualityName = when {
                                        res >= 2160 -> "4K Ultra HD"
                                        res >= 1080 -> "1080p Full HD"
                                        res >= 720 -> "720p HD"
                                        res >= 480 -> "480p SD"
                                        else -> "${res}p"
                                    }
                                    val cat = when {
                                        res >= 2160 -> "2160p / 4K"
                                        res >= 1080 -> "1080p"
                                        res >= 720 -> "720p"
                                        res >= 480 -> "480p"
                                        else -> "Other"
                                    }

                                    val streamKey = "$effectiveUrl#$res#$codec#$targetLang"
                                    if (!seenUrls.add(streamKey)) continue

                                    val scaledSize = if (totalSizeBytes > 0) {
                                        val scale = (res / highestRes).let { r -> Math.pow(r, 1.5) }.coerceIn(0.15, 1.0)
                                        (totalSizeBytes * scale).toLong()
                                    } else 0L

                                    val formattedSize = if (scaledSize > 0) {
                                        val gb = scaledSize / (1024.0 * 1024.0 * 1024.0)
                                        val mb = scaledSize / (1024.0 * 1024.0)
                                        if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                                        else String.format(java.util.Locale.US, "%.0f MB", mb)
                                    } else null

                                    val baseLabel = "MovieBox $format $qualityName ($targetLang)"
                                    val finalLabel = if (is15MinCapped) "$baseLabel (Sample)" else baseLabel

                                    streams.add(
                                        StreamSource(
                                            quality = qualityName,
                                            format = format,
                                            url = effectiveUrl,
                                            headers = headers,
                                            directFile = false,
                                            codec = codec,
                                            label = finalLabel,
                                            provider = "moviebox",
                                            audioLangs = targetLang,
                                            title = finalLabel,
                                            sizeBytes = if (scaledSize > 0) scaledSize else null,
                                            sizeFormatted = formattedSize,
                                            sourceQualityTag = if (is15MinCapped) "Preview" else "Full Stream",
                                            category = cat,
                                            isLockerUrl = false
                                        )
                                    )
                                }
                            }
                        }

                        val downloads = data.getAsJsonArray("downloads")
                        if (downloads != null) {
                            for (d in downloads) {
                                val dObj = d.asJsonObject
                                val url = dObj.get("url")?.asString ?: continue
                                if (isDeprecationNoticeUrl(url) || !seenUrls.add(url.substringBefore("?") + "#" + targetLang)) continue

                                val resNum = safeInt(dObj, "resolution", default = 1080)
                                if (resNum > 1080 && !supports4k) continue
                                val resName = "${resNum}p"
                                val size = safeLong(dObj, "size", default = 0L).takeIf { it > 0 }
                                val cat = when {
                                    resNum >= 2160 -> "2160p / 4K"
                                    resNum >= 1080 -> "1080p"
                                    resNum >= 720 -> "720p"
                                    resNum >= 480 -> "480p"
                                    else -> "Other"
                                }
                                val formattedSize = size?.let { bytes ->
                                    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                                    val mb = bytes / (1024.0 * 1024.0)
                                    if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                                    else String.format(java.util.Locale.US, "%.0f MB", mb)
                                }

                                val dlTitle = "MovieBox Direct $resName ($targetLang)"
                                streams.add(
                                    StreamSource(
                                        quality = "$resName Download",
                                        format = "MP4",
                                        url = url,
                                        headers = mapOf(
                                            "User-Agent" to "com.community.oneroom/50020126 (Linux; U; Android 12; en_US; 22101316G; Build/QP1A.191005.007.A3; Cronet/135.0.7012.3)"
                                        ),
                                        sizeBytes = size,
                                        directFile = true,
                                        codec = "h264",
                                        label = dlTitle,
                                        provider = "moviebox",
                                        audioLangs = targetLang,
                                        title = dlTitle,
                                        sizeFormatted = formattedSize,
                                        sourceQualityTag = "Full Stream",
                                        category = cat,
                                        isLockerUrl = false
                                    )
                                )
                            }
                        }

                        if (streams.any { it.audioLangs == targetLang && it.sourceQualityTag == "Full Stream" }) break
                    } catch (e: Exception) {
                        if (lastStreamEx == null) lastStreamEx = e
                    }
                }
            }

            for (target in queryTargets) {
                val targetId = target.id
                val targetLang = target.langName

                try {
                    val detData = if (targetId == cleanId && cachedPrimaryDetData != null) {
                        cachedPrimaryDetData
                    } else {
                        val detailsRes = requestHosts("GET", "/wefeed-mobile-bff/subject-api/get?subjectId=$targetId", null, token)
                        detailsRes.getAsJsonObject("data") ?: detailsRes
                    }
                    val detectors = detData.getAsJsonArray("resourceDetectors")
                    if (detectors != null && detectors.size() > 0) {
                        for (dElem in detectors) {
                            val detector = dElem.asJsonObject
                            val resList = detector.getAsJsonArray("resolutionList")
                            val items = mutableListOf<JsonObject>()
                            if (resList != null && resList.size() > 0) {
                                for (r in resList) items.add(r.asJsonObject)
                            } else {
                                val dlUrl = detector.get("downloadUrl")?.asString
                                if (!dlUrl.isNullOrBlank() && !isDeprecationNoticeUrl(dlUrl)) {
                                    items.add(detector)
                                }
                            }

                            for (item in items) {
                                val directUrl = item.get("downloadUrl")?.asString
                                    ?: item.get("resourceLink")?.asString
                                    ?: item.get("url")?.asString
                                    ?: continue

                                if (isDeprecationNoticeUrl(directUrl) || !directUrl.startsWith("http")) continue
                                val base = directUrl.substringBefore("?")
                                if (!seenUrls.add(base + "#" + targetLang)) continue

                                val resNum = safeInt(item, "resolution", default = extractResolution(directUrl))
                                if (resNum > 1080 && !supports4k) continue
                                val resName = when {
                                    resNum >= 2160 -> "4K Ultra HD"
                                    resNum >= 1080 -> "1080p Full HD"
                                    resNum >= 720 -> "720p HD"
                                    resNum >= 480 -> "480p SD"
                                    else -> "${resNum}p"
                                }
                                val cat = when {
                                    resNum >= 2160 -> "2160p / 4K"
                                    resNum >= 1080 -> "1080p"
                                    resNum >= 720 -> "720p"
                                    resNum >= 480 -> "480p"
                                    else -> "Other"
                                }
                                val sizeBytes = safeLong(item, "size", default = safeLong(item, "firstSize", default = 0L)).takeIf { it > 0 }
                                val formattedSize = sizeBytes?.let { bytes ->
                                    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                                    val mb = bytes / (1024.0 * 1024.0)
                                    if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                                    else String.format(java.util.Locale.US, "%.0f MB", mb)
                                }
                                val codec = item.get("codecName")?.asString ?: item.get("codec")?.asString ?: "h264"

                                val directHeaders = mapOf(
                                    "User-Agent" to "com.community.oneroom/50020126 (Linux; U; Android 12; en_US; 22101316G; Build/QP1A.191005.007.A3; Cronet/135.0.7012.3)"
                                )

                                val itemDuration = safeLong(item, "duration", "firstDuration", "playDuration", default = 0L)
                                val isTrailerOrSample = item.get("isTrailer")?.asBoolean == true ||
                                        item.get("trailer")?.asBoolean == true ||
                                        (isMovie && itemDuration in 1..90) ||
                                        (!isMovie && itemDuration in 1..45)

                                val label = if (isTrailerOrSample) "MovieBox Direct $resName ($targetLang) (Trailer)"
                                            else "MovieBox Direct $resName ($targetLang)"

                                streams.add(
                                    StreamSource(
                                        quality = resName,
                                        format = "MP4",
                                        url = directUrl,
                                        headers = directHeaders,
                                        directFile = true,
                                        codec = codec,
                                        label = label,
                                        provider = "moviebox",
                                        audioLangs = targetLang,
                                        title = label,
                                        sizeBytes = sizeBytes,
                                        sizeFormatted = formattedSize,
                                        sourceQualityTag = if (isTrailerOrSample) "Preview" else "Full Stream",
                                        category = cat,
                                        isLockerUrl = false
                                    )
                                )
                            }
                        }
                    }
                } catch (_: Exception) {}

                val seVal = if (isMovie) 0 else if (season > 0) season else 1
                val epVal = if (isMovie) 0 else if (episode > 0) episode else 1
                val resourcePath = "/wefeed-mobile-bff/subject-api/resource/v2?subjectId=$targetId&page=1&perPage=20&all=0&startPosition=1&endPosition=1&pagerMode=2&resolution=0&se=$seVal&epFrom=$epVal&epTo=$epVal&isVip=true"
                val legacyResourcePath = if (isMovie) {
                    "/wefeed-mobile-bff/subject-api/resource?subjectId=$targetId&page=1&perPage=20"
                } else {
                    "/wefeed-mobile-bff/subject-api/resource?subjectId=$targetId&se=$seVal&ep=$epVal&page=1&perPage=20"
                }
                try {
                    var resObj = try {
                        requestHosts("GET", resourcePath, null, token)
                    } catch (_: Exception) {
                        requestHosts("GET", legacyResourcePath, null, token)
                    }
                    var resData = resObj.getAsJsonObject("data") ?: resObj
                    var listArr = resData.getAsJsonArray("list")
                    if (listArr == null || listArr.size() == 0) {
                        try {
                            resObj = requestHosts("GET", legacyResourcePath, null, token)
                            resData = resObj.getAsJsonObject("data") ?: resObj
                            listArr = resData.getAsJsonArray("list")
                        } catch (_: Exception) {}
                    }
                    if (listArr != null && listArr.size() > 0) {
                        for (elem in listArr) {
                            if (!elem.isJsonObject) continue
                            val item = elem.asJsonObject
                            val rSe = safeInt(item, "se", default = 0)
                            val rEp = safeInt(item, "ep", default = 0)
                            if (!isMovie && season > 0 && episode > 0 && (rSe != season || rEp != episode)) {
                                continue
                            }
                            var link = item.get("resourceLink")?.asString ?: item.get("url")?.asString ?: continue
                            if (isDeprecationNoticeUrl(link)) {
                                val resId = item.get("resourceId")?.asString ?: item.get("id")?.asString
                                if (!resId.isNullOrBlank()) {
                                    val encFail = java.net.URLEncoder.encode(link, "UTF-8")
                                    val posPath = "/wefeed-mobile-bff/subject-api/resource-position/v2?subjectId=$targetId&resourceId=$resId&failUrl=$encFail&failCode=404&resourceNum=0&isVip=true"
                                    val recoveredUrl = try {
                                        val posObj = requestHosts("GET", posPath, null, token)
                                        val posList = (posObj.getAsJsonObject("data") ?: posObj).getAsJsonArray("list")
                                        posList?.firstOrNull { pe ->
                                            if (!pe.isJsonObject) return@firstOrNull false
                                            val pObj = pe.asJsonObject
                                            val pId = pObj.get("resourceId")?.asString ?: pObj.get("id")?.asString
                                            val pSe = safeInt(pObj, "se", default = 0)
                                            val pEp = safeInt(pObj, "ep", default = 0)
                                            (pId == resId) && (isMovie || (pSe == rSe && pEp == rEp))
                                        }?.asJsonObject?.let { pObj ->
                                            pObj.get("resourceLink")?.asString ?: pObj.get("url")?.asString
                                        }
                                    } catch (_: Exception) {
                                        null
                                    }
                                    if (!recoveredUrl.isNullOrBlank() && recoveredUrl.startsWith("http") && !isDeprecationNoticeUrl(recoveredUrl)) {
                                        link = recoveredUrl
                                    } else {
                                        continue
                                    }
                                } else {
                                    continue
                                }
                            }
                            if (!link.startsWith("http")) continue
                            val base = link.substringBefore("?")
                            if (!seenUrls.add(base + "#" + targetLang)) continue
                            val resNum = safeInt(item, "resolution", default = extractResolution(link))
                            if (resNum > 1080 && !supports4k) continue
                            val resName = when {
                                resNum >= 2160 -> "4K Ultra HD"
                                resNum >= 1080 -> "1080p Full HD"
                                resNum >= 720 -> "720p HD"
                                resNum >= 480 -> "480p SD"
                                else -> "${resNum}p"
                            }
                            val cat = when {
                                resNum >= 2160 -> "2160p / 4K"
                                resNum >= 1080 -> "1080p"
                                resNum >= 720 -> "720p"
                                resNum >= 480 -> "480p"
                                else -> "Other"
                            }
                            val sizeBytes = safeLong(item, "size", default = 0L).takeIf { it > 0 }
                            val formattedSize = sizeBytes?.let { bytes ->
                                val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                                val mb = bytes / (1024.0 * 1024.0)
                                if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
                                else String.format(java.util.Locale.US, "%.0f MB", mb)
                            }
                            val codec = item.get("codecName")?.asString ?: item.get("codec")?.asString ?: "h264"

                            val resHeaders = mapOf(
                                "User-Agent" to "com.community.oneroom/50020126 (Linux; U; Android 12; en_US; 22101316G; Build/QP1A.191005.007.A3; Cronet/135.0.7012.3)"
                            )

                            val itemDuration = safeLong(item, "duration", "firstDuration", "playDuration", default = 0L)
                            val isTrailerOrSample = item.get("isTrailer")?.asBoolean == true ||
                                    item.get("trailer")?.asBoolean == true ||
                                    (isMovie && itemDuration in 1..90) ||
                                    (!isMovie && itemDuration in 1..45)

                            val dlTitle = if (isTrailerOrSample) "MovieBox Direct $resName ($targetLang) (Trailer)"
                                          else "MovieBox Direct $resName ($targetLang)"

                            streams.add(
                                StreamSource(
                                    quality = resName,
                                    format = "MP4",
                                    url = link,
                                    headers = resHeaders,
                                    sizeBytes = sizeBytes,
                                    directFile = true,
                                    codec = codec,
                                    label = dlTitle,
                                    provider = "moviebox",
                                    audioLangs = targetLang,
                                    title = dlTitle,
                                    sizeFormatted = formattedSize,
                                    sourceQualityTag = if (isTrailerOrSample) "Preview" else "Full Stream",
                                    category = cat,
                                    isLockerUrl = false
                                )
                            )
                        }
                    }
                } catch (_: Exception) {}
            }

            val queriedResourceKeys = mutableSetOf<String>()

            for ((subId, rId) in collectedResourcePairs) {
                val key = "$subId#$rId"
                if (queriedResourceKeys.add(key)) {
                    val sList = getCaptions(subId, rId, token)
                    collectedSubs.addAll(sList)
                }
            }

            for (target in queryTargets) {
                val targetKey = "${target.id}#0"
                if (queriedResourceKeys.add(targetKey)) {
                    val sList = getCaptions(target.id, "0", token)
                    collectedSubs.addAll(sList)
                }
            }

            if (originalAudioSubjectId != null && originalAudioSubjectId != cleanId) {
                val origKey = "$originalAudioSubjectId#0"
                if (queriedResourceKeys.add(origKey)) {
                    val sList = getCaptions(originalAudioSubjectId, "0", token)
                    collectedSubs.addAll(sList)
                }
            }

            if (queriedResourceKeys.add("$cleanId#0")) {
                val defaultSubs = getCaptions(cleanId, "0", token)
                collectedSubs.addAll(defaultSubs)
            }

            val prioritySubLangs = listOf("English", "Hindi", "Bengali", "Tamil", "Telugu", "Malayalam", "Kannada", "Spanish", "French", "Arabic")
            val subtitles = collectedSubs
                .filter { it.url.isNotBlank() && !it.url.contains("aa348f2541d13ffe") }
                .distinctBy { it.language.lowercase() to it.url.substringBefore("?") }
                .sortedWith(
                    compareBy<SubtitleTrack> {
                        val idx = prioritySubLangs.indexOfFirst { p -> p.equals(it.language, ignoreCase = true) }
                        if (idx >= 0) idx else prioritySubLangs.size
                    }.thenBy { it.language.lowercase() }
                )

            val hasFullStream = streams.any { it.sourceQualityTag != "Preview" }
            if (hasFullStream) {
                streams.removeAll { it.sourceQualityTag == "Preview" }
            }

            if (streams.isEmpty()) {
                try {
                    val detailsRes = requestHosts("GET", "/wefeed-mobile-bff/subject-api/get?subjectId=$cleanId", null, token)
                    val detData = detailsRes.getAsJsonObject("data") ?: detailsRes
                    val preVideo = detData.get("preVideoAddress")?.asString
                    if (!preVideo.isNullOrBlank() && !isDeprecationNoticeUrl(preVideo) && seenUrls.add(preVideo.substringBefore("?"))) {
                        streams.add(
                            StreamSource(
                                quality = "720p HD",
                                format = "MP4",
                                url = preVideo,
                                headers = mapOf(
                                    "User-Agent" to "com.community.oneroom/50020126 (Linux; U; Android 12; en_US; 22101316G; Build/QP1A.191005.007.A3; Cronet/135.0.7012.3)"
                                ),
                                directFile = true,
                                codec = "h264",
                                label = "MovieBox Preview (720p)",
                                provider = "moviebox",
                                audioLangs = primaryTargetLang,
                                title = "MovieBox Preview Stream",
                                sourceQualityTag = "Preview",
                                category = "720p",
                                isLockerUrl = false
                            )
                        )
                    }
                } catch (_: Exception) {}
            }

            val max720Bytes = streams
                .filter { it.sourceQualityTag != "Preview" && it.quality.contains("720") && (it.sizeBytes ?: 0L) > 0L }
                .maxOfOrNull { it.sizeBytes ?: 0L } ?: 0L

            streams.sortWith(
                compareByDescending<StreamSource> {
                    if (it.sourceQualityTag != "Preview") 1 else 0
                }.thenByDescending {
                    if (it.audioLangs.equals(primaryTargetLang, ignoreCase = true)) 1 else 0
                }.thenByDescending {
                    if (it.directFile && it.format.equals("MP4", ignoreCase = true)) 2
                    else if (it.format.equals("HLS", ignoreCase = true)) 1
                    else 0
                }.thenByDescending {
                    val isFake1080 = it.quality.contains("1080") &&
                        max720Bytes > 0L &&
                        (it.sizeBytes ?: 0L) in 1L..((max720Bytes * 65L) / 100L)
                    when {
                        isFake1080 -> 600
                        it.quality.contains("2160") || it.quality.contains("4k", ignoreCase = true) -> 2160
                        it.quality.contains("1080") -> 1080
                        it.quality.contains("720") -> 720
                        it.quality.contains("480") -> 480
                        else -> 0
                    }
                }.thenByDescending {
                    val c = it.codec?.lowercase().orEmpty()
                    if (c.contains("264") || c.contains("avc")) 2
                    else if (c.contains("265") || c.contains("hevc")) 1
                    else 0
                }.thenByDescending {
                    it.sizeBytes ?: 0L
                }
            )

            logD("MovieBox", "resolveStreams: total ${streams.size} streams and ${subtitles.size} subs found")
            if (streams.isNotEmpty()) {
                probeTracker?.recordRawStreamsFound(streams.size)
            } else if (anyApiSucceeded) {
                probeTracker?.recordStreamResponse(200)
            } else if (lastStreamEx != null) {
                probeTracker?.recordStreamException(lastStreamEx)
            }
            Pair(streams, subtitles)
        } catch (e: Exception) {
            logE("MovieBox", "resolveStreams error", e)
            probeTracker?.recordStreamException(e)
            Pair(emptyList(), emptyList())
        }
    }
}
