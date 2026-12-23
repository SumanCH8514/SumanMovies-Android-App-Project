package com.sumanonline.sumanmovies.data.remote.downloader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class YtdlMediaMode(val action: String, val label: String) {
    VIDEO("video", "Video (MP4)"),
    AUDIO("audio", "Audio")
}

enum class YtdlAudioExt(val ext: String, val label: String) {
    MP3("mp3", "MP3"),
    M4A("m4a", "M4A"),
    WEBM("webm", "WEBM")
}

enum class YtdlQuality(val value: String, val label: String) {
    WORST("worst", "Lowest"),
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High"),
    BEST("best", "Best")
}

data class YtdlSession(
    val csrfToken: String,
    val cookieHeader: String
)

data class YtdlFormatOption(
    val formatId: String,
    val ext: String,
    val resolution: String,
    val fps: String,
    val codec: String,
    val size: String,
    val isVideo: Boolean
)

data class YtdlCustomOptionsResult(
    val title: String,
    val videoOptions: List<YtdlFormatOption>,
    val audioOptions: List<YtdlFormatOption>,
    val session: YtdlSession
)

data class SocialPreviewMeta(
    val title: String?,
    val thumbnailUrl: String?
)

sealed class YtdlTaskUpdate {
    data class Progress(val percent: Float, val status: String) : YtdlTaskUpdate()
    data class Success(val title: String, val downloadUrl: String, val ext: String? = null) : YtdlTaskUpdate()
    data class Failure(val message: String) : YtdlTaskUpdate()
    data object Pending : YtdlTaskUpdate()
}

class YtdlLolClient {
    companion object {
        const val BASE_URL = "https://ytdl.lol"
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

        fun extractYouTubeVideoId(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return null
            val patterns = listOf(
                Regex("""(?:youtu\.be/|youtube\.com/(?:watch\?.*?v=|embed/|shorts/|live/|v/))([A-Za-z0-9_-]{11})"""),
                Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
            )
            for (pattern in patterns) {
                val match = pattern.find(trimmed)
                if (match != null) return match.groupValues[1]
            }
            return null
        }

        fun isValidUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            return trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
        }

        fun cleanMediaTitle(raw: String?, fallback: String = "Media"): String {
            var s = raw.orEmpty()
                .replace(Regex("""[\r\n\t]+"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (s.isBlank()) return fallback

            s = s.replace(
                Regex("""(?i)^\s*[\d.,]+[kmb]?\s*views?(?:\s*[·•|,]\s*[\d.,]+[kmb]?\s*(?:reactions?|likes?|comments?|shares?))*\s*[|•·\-:]\s*"""),
                ""
            ).trim()

            val cutoffMarkers = listOf(
                Regex("""(?i)\s+(?:disclaimer|credits|copyright|audio courtesy|fair use)\s*:"""),
                Regex("""(?i)\s+track\s*1\s*:"""),
                Regex("""(?i)\s*\|\|\s*"""),
                Regex("""\s+#\S+""")
            )
            for (marker in cutoffMarkers) {
                val m = marker.find(s)
                if (m != null && m.range.first >= 12) {
                    s = s.substring(0, m.range.first).trim()
                }
            }

            s = s.replace(Regex("""[<>:"/\\|?*\u0000-\u001F]"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .trim('.', ',', ';', ':', '-', '|', '•', '·')

            val maxChars = 70
            if (s.length > maxChars) {
                val cut = s.substring(0, maxChars)
                val lastSpace = cut.lastIndexOf(' ')
                s = (if (lastSpace >= 24) cut.substring(0, lastSpace) else cut)
                    .trim()
                    .trim('.', ',', ';', ':', '-', '|', '•', '·')
            }

            return s.ifBlank { fallback }
        }

        fun detectPlatformId(rawUrl: String): String {
            val u = rawUrl.trim().lowercase()
            return when {
                u.contains("youtube.com/shorts/") -> "youtube_shorts"
                u.contains("youtube.com") || u.contains("youtu.be") -> "youtube"
                u.contains("instagram.com") || u.contains("instagr.am") -> "instagram"
                u.contains("facebook.com") || u.contains("fb.watch") || u.contains("fb.com") -> "facebook"
                u.contains("twitter.com") || u.contains("x.com") || u.contains("t.co/") -> "twitter"
                u.contains("linkedin.com") || u.contains("lnkd.in") -> "linkedin"
                else -> "youtube"
            }
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val noRedirectClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun fetchSocialPreview(rawUrl: String): SocialPreviewMeta? = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!isValidUrl(url)) return@withContext null
        val ytId = extractYouTubeVideoId(url)
        if (ytId != null) {
            return@withContext SocialPreviewMeta(
                title = null,
                thumbnailUrl = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg"
            )
        }

        val lower = url.lowercase()
        if (lower.contains("twitter.com") || lower.contains("x.com")) {
            val tweetMatch = Regex("""(?:twitter|x)\.com/[^/]+/status/(\d+)""", RegexOption.IGNORE_CASE).find(url)
            if (tweetMatch != null) {
                val tweetId = tweetMatch.groupValues[1]
                try {
                    val req = Request.Builder()
                        .url("https://api.fxtwitter.com/status/$tweetId")
                        .header("User-Agent", USER_AGENT)
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val json = JSONObject(resp.body?.string().orEmpty())
                            val tweet = json.optJSONObject("tweet")
                            if (tweet != null) {
                                val text = tweet.optString("text").takeIf { it.isNotBlank() }
                                val media = tweet.optJSONObject("media")
                                val videos = media?.optJSONArray("videos")
                                val photos = media?.optJSONArray("photos")
                                val thumb = videos?.optJSONObject(0)?.optString("thumbnail_url")?.takeIf { it.isNotBlank() }
                                    ?: photos?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }
                                    ?: tweet.optJSONObject("author")?.optString("avatar_url")?.takeIf { it.isNotBlank() }
                                if (thumb != null || text != null) {
                                    return@withContext SocialPreviewMeta(title = text, thumbnailUrl = thumb)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        val isMetaSocial = lower.contains("facebook.com") ||
            lower.contains("fb.watch") ||
            lower.contains("fb.com") ||
            lower.contains("instagram.com") ||
            lower.contains("instagr.am")

        val uaCandidates = if (isMetaSocial) {
            listOf(
                "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)",
                "WhatsApp/2.23.20.0 A",
                USER_AGENT
            )
        } else {
            listOf(USER_AGENT)
        }

        for (ua in uaCandidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", ua)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty().take(350_000)
                        val meta = extractOpenGraphMeta(html)
                        if (meta?.thumbnailUrl != null || meta?.title != null) {
                            if (meta.thumbnailUrl != null) {
                                return@withContext meta
                            }
                            if (ua == uaCandidates.last()) {
                                return@withContext meta
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        null
    }

    private fun extractOpenGraphMeta(html: String): SocialPreviewMeta? {
        val ogImage = Regex(
            """<meta[^>]+(?:property|name)=["'](?:og:image(?::secure_url)?|twitter:image(?::src)?)["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)
            ?: Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image(?::secure_url)?|twitter:image(?::src)?)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)
            ?: Regex(
                """<link[^>]+rel=["']image_src["'][^>]+href=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)
            ?: Regex(
                """"(?:thumbnail_url|preferred_thumbnail)"\s*:\s*"(https?:[^"]+)"""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.replace("\\/", "/")

        val ogTitle = Regex(
            """<meta[^>]+(?:property|name)=["'](?:og:title|twitter:title)["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)
            ?: Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:title|twitter:title)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)

        val cleanImg = ogImage?.let { decodeHtml(it).replace("\\u0025", "%").replace("\\u0026", "&").trim() }
            ?.takeIf { it.startsWith("http") && !it.contains("static.xx.fbcdn.net/rsrc.php", ignoreCase = true) }
        val cleanTitle = ogTitle?.let { decodeHtml(it).trim() }
            ?.takeIf { it.isNotBlank() && !it.equals("Facebook", ignoreCase = true) && !it.equals("Log into Facebook", ignoreCase = true) }
            ?.let { cleanMediaTitle(it, "") }
            ?.takeIf { it.isNotBlank() }
        return if (cleanImg != null || cleanTitle != null) {
            SocialPreviewMeta(title = cleanTitle, thumbnailUrl = cleanImg)
        } else {
            null
        }
    }

    data class LinkedInImagesResult(
        val title: String,
        val imageUrls: List<String>,
        val documentPdfUrl: String? = null
    )

    data class LnkdExtractorMedia(
        val url: String,
        val type: String,
        val quality: String,
        val ext: String
    )

    data class LnkdExtractorResult(
        val title: String,
        val author: String,
        val postType: String,
        val thumbnail: String?,
        val documentPdfUrl: String?,
        val videos: List<LnkdExtractorMedia>,
        val images: List<LnkdExtractorMedia>
    )

    data class LinkedInPostDetection(
        val hasVideo: Boolean,
        val imagesResult: LinkedInImagesResult?,
        val directVideoUrl: String? = null,
        val directVideoTitle: String? = null
    )

    suspend fun extractViaLnkdDownloader(rawUrl: String): Result<LnkdExtractorResult> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!isValidUrl(url)) {
            return@withContext Result.failure(Exception("Invalid LinkedIn URL"))
        }
        try {
            val payload = JSONObject().put("url", url).toString()
            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://lnkddownloader.com/api/media/extract/")
                .post(body)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .header("Origin", "https://lnkddownloader.com")
                .header("Referer", "https://lnkddownloader.com/")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("LinkedIn extractor HTTP ${resp.code}"))
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                if (!root.optBoolean("success", false)) {
                    val errMsg = root.optString("error").ifBlank { root.optString("message") }
                    return@withContext Result.failure(Exception(errMsg.ifBlank { "Extraction failed" }))
                }
                val data = root.optJSONObject("data")
                    ?: return@withContext Result.failure(Exception("Empty LinkedIn extractor response"))
                val title = cleanMediaTitle(data.optString("title"), "LinkedIn Post")
                val author = data.optString("author").trim()
                val postType = data.optString("postType").trim().lowercase()
                val thumb = data.optString("thumbnail").takeIf { it.isNotBlank() && it != "null" }
                val docPdf = data.optString("documentPdfUrl").takeIf { it.isNotBlank() && it != "null" }
                val mediasArr = data.optJSONArray("medias")
                val videos = mutableListOf<LnkdExtractorMedia>()
                val images = mutableListOf<LnkdExtractorMedia>()
                if (mediasArr != null) {
                    for (i in 0 until mediasArr.length()) {
                        val m = mediasArr.optJSONObject(i) ?: continue
                        val mUrl = m.optString("url").trim()
                        if (!mUrl.startsWith("http")) continue
                        val mType = m.optString("type").trim().lowercase()
                        val mQuality = m.optString("quality").trim()
                        val mExt = m.optString("ext").trim().lowercase()
                        val entry = LnkdExtractorMedia(url = mUrl, type = mType, quality = mQuality, ext = mExt)
                        if (mType == "video" || mExt == "mp4") videos.add(entry)
                        else if (mType == "image" || mExt in setOf("jpg", "jpeg", "png", "webp")) images.add(entry)
                    }
                }
                Result.success(
                    LnkdExtractorResult(
                        title = title,
                        author = author,
                        postType = postType,
                        thumbnail = thumb,
                        documentPdfUrl = docPdf,
                        videos = videos,
                        images = images
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun detectLinkedInPostMedia(rawUrl: String): LinkedInPostDetection = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!isValidUrl(url)) return@withContext LinkedInPostDetection(hasVideo = false, imagesResult = null)

        val primary = extractViaLnkdDownloader(url).getOrNull()
        if (primary != null) {
            val imgs = filterAndOrderMainPostImages(primary.images.map { it.url })
            val imagesResult = if (imgs.isNotEmpty()) {
                LinkedInImagesResult(
                    title = primary.title,
                    imageUrls = imgs,
                    documentPdfUrl = primary.documentPdfUrl
                )
            } else null
            val pt = primary.postType.lowercase()
            val isExplicitImageOrCarousel = pt == "carousel" || pt == "image" || pt == "document" || pt == "images"
            val hasVid = when {
                isExplicitImageOrCarousel -> false
                pt == "video" -> true
                primary.videos.isNotEmpty() && imagesResult == null -> true
                else -> false
            }
            if (hasVid || imagesResult != null) {
                return@withContext LinkedInPostDetection(
                    hasVideo = hasVid,
                    imagesResult = imagesResult,
                    directVideoUrl = if (hasVid) primary.videos.firstOrNull()?.url else null,
                    directVideoTitle = if (hasVid) primary.title else null
                )
            }
        }

        val uaCandidates = listOf(
            "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)",
            USER_AGENT
        )
        var hasVideo = false
        val collected = LinkedHashSet<String>()
        var foundTitle: String? = null

        for (ua in uaCandidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", ua)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val rawHtml = resp.body?.string().orEmpty()
                    if (rawHtml.isBlank()) return@use
                    val html = decodeHtml(rawHtml)
                    val lower = html.lowercase()

                    if (
                        lower.contains("dms.licdn.com/playlist/video") ||
                        lower.contains("dms.licdn.com/video") ||
                        lower.contains("feedshare-video") ||
                        lower.contains("property=\"og:video") ||
                        lower.contains("content=\"video.other\"") ||
                        lower.contains("\"@type\":\"videoobject\"") ||
                        lower.contains("data-sources=") && lower.contains(".mp4")
                    ) {
                        hasVideo = true
                    }

                    if (foundTitle.isNullOrBlank()) {
                        val og = extractOpenGraphMeta(rawHtml)
                        if (!og?.title.isNullOrBlank()) {
                            foundTitle = og?.title
                        }
                        if (!og?.thumbnailUrl.isNullOrBlank()) {
                            val tUrl = og!!.thumbnailUrl!!
                            if (!isLinkedInIgnoredImage(tUrl)) {
                                collected.add(tUrl)
                            }
                        }
                    }

                    val licdnRegex = Regex(
                        """https?://media\.licdn\.com/dms/image/[^"'\\\s<>,)]+""",
                        RegexOption.IGNORE_CASE
                    )
                    for (m in licdnRegex.findAll(html)) {
                        val candidate = m.value
                            .replace("\\u0025", "%")
                            .replace("\\u0026", "&")
                            .replace("\\/", "/")
                            .substringBefore("&quot;")
                            .trimEnd('.', ',', ';', '"', '\'')
                        if (!isLinkedInIgnoredImage(candidate) && candidate.contains("?e=")) {
                            collected.add(candidate)
                        }
                    }
                }
                if (hasVideo || collected.isNotEmpty()) break
            } catch (_: Exception) {}
        }

        val finalImages = filterAndOrderMainPostImages(collected.toList())
        val imagesResult = if (finalImages.isNotEmpty()) {
            LinkedInImagesResult(
                title = cleanMediaTitle(foundTitle.orEmpty(), "LinkedIn Post"),
                imageUrls = finalImages
            )
        } else null
        LinkedInPostDetection(hasVideo = hasVideo, imagesResult = imagesResult)
    }

    suspend fun fetchLinkedInPostImages(rawUrl: String): Result<LinkedInImagesResult> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!isValidUrl(url)) {
            return@withContext Result.failure(Exception("Please enter a valid LinkedIn post URL"))
        }

        val primary = extractViaLnkdDownloader(url).getOrNull()
        if (primary != null && primary.images.isNotEmpty()) {
            val filtered = filterAndOrderMainPostImages(primary.images.map { it.url })
            if (filtered.isNotEmpty()) {
                return@withContext Result.success(
                    LinkedInImagesResult(
                        title = primary.title,
                        imageUrls = filtered,
                        documentPdfUrl = primary.documentPdfUrl
                    )
                )
            }
        }

        val uaCandidates = listOf(
            "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)",
            USER_AGENT
        )
        val collected = LinkedHashSet<String>()
        var foundTitle: String? = null

        for (ua in uaCandidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", ua)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val rawHtml = resp.body?.string().orEmpty()
                    if (rawHtml.isBlank()) return@use
                    val html = decodeHtml(rawHtml)

                    if (foundTitle.isNullOrBlank()) {
                        val og = extractOpenGraphMeta(rawHtml)
                        if (!og?.title.isNullOrBlank()) {
                            foundTitle = og?.title
                        }
                        if (!og?.thumbnailUrl.isNullOrBlank()) {
                            val tUrl = og!!.thumbnailUrl!!
                            if (!isLinkedInIgnoredImage(tUrl)) {
                                collected.add(tUrl)
                            }
                        }
                    }

                    val licdnRegex = Regex(
                        """https?://media\.licdn\.com/dms/image/[^"'\\\s<>,)]+""",
                        RegexOption.IGNORE_CASE
                    )
                    for (m in licdnRegex.findAll(html)) {
                        val candidate = m.value
                            .replace("\\u0025", "%")
                            .replace("\\u0026", "&")
                            .replace("\\/", "/")
                            .substringBefore("&quot;")
                            .trimEnd('.', ',', ';', '"', '\'')
                        if (!isLinkedInIgnoredImage(candidate) && candidate.contains("?e=")) {
                            collected.add(candidate)
                        }
                    }
                }
                if (collected.isNotEmpty()) break
            } catch (_: Exception) {}
        }

        val finalImages = filterAndOrderMainPostImages(collected.toList())
        if (finalImages.isEmpty()) {
            return@withContext Result.failure(
                Exception("No public images found in this LinkedIn post. Make sure the post is public.")
            )
        }
        val cleanTitle = cleanMediaTitle(foundTitle.orEmpty(), "LinkedIn Post")
        Result.success(LinkedInImagesResult(title = cleanTitle, imageUrls = finalImages))
    }

    private fun filterAndOrderMainPostImages(rawUrls: List<String>): List<String> {
        val clean = rawUrls
            .filter { !isLinkedInIgnoredImage(it) }
            .distinct()
        val feedShare = clean.filter { it.contains("feedshare", ignoreCase = true) }
        if (feedShare.isEmpty()) return clean

        val groupRegex = Regex("""/feedshare-[^/]+/([^/]+)/(\d+)/\d+""", RegexOption.IGNORE_CASE)
        val parsed = feedShare.mapNotNull { u ->
            val m = groupRegex.find(u) ?: return@mapNotNull null
            val resMatch = Regex("""_(\d{3,4})/""").find(u)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            Triple(u, m.groupValues[1], (m.groupValues[2].toIntOrNull() ?: 0) to resMatch)
        }
        if (parsed.isEmpty()) return feedShare

        val primaryGroupId = parsed.first().second
        val samePost = parsed.filter { it.second == primaryGroupId }
        val bySlide = LinkedHashMap<Int, Pair<String, Int>>()
        for ((url, _, slideAndRes) in samePost) {
            val (slideIdx, res) = slideAndRes
            val existing = bySlide[slideIdx]
            if (existing == null || res > existing.second) {
                bySlide[slideIdx] = url to res
            }
        }
        return bySlide.entries
            .sortedBy { it.key }
            .map { it.value.first }
    }

    private fun isLinkedInIgnoredImage(url: String): Boolean {
        val l = url.lowercase()
        return l.contains("profile-displayphoto") ||
            l.contains("company-logo") ||
            l.contains("group-logo") ||
            l.contains("comment-image") ||
            l.contains("static.licdn.com") ||
            l.contains("100_100") ||
            l.contains("200_200") ||
            l.contains("shrink_100") ||
            l.contains("shrink_200") ||
            l.contains("favicon")
    }

    suspend fun fetchSession(): Result<YtdlSession> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$BASE_URL/")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Server returned HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                val formToken = Regex(
                    """name=["']csrfmiddlewaretoken["'][^>]*value=["']([^"']+)["']""",
                    RegexOption.IGNORE_CASE
                ).find(body)?.groupValues?.get(1)

                val cookies = resp.headers("Set-Cookie").mapNotNull { header ->
                    header.substringBefore(";").trim().takeIf { it.contains("=") }
                }
                val cookieCsrf = cookies.firstOrNull { it.startsWith("csrftoken=") }
                    ?.substringAfter("csrftoken=")

                val token = formToken?.takeIf { it.isNotBlank() } ?: cookieCsrf?.takeIf { it.isNotBlank() }
                if (token.isNullOrBlank()) {
                    return@withContext Result.failure(Exception("Could not establish download session"))
                }
                val cookieHeader = if (cookies.isNotEmpty()) cookies.joinToString("; ") else "csrftoken=$token"
                Result.success(YtdlSession(csrfToken = token, cookieHeader = cookieHeader))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Unable to connect to ytdl"))
        }
    }

    suspend fun fetchCustomOptions(
        url: String,
        session: YtdlSession
    ): Result<YtdlCustomOptionsResult> = withContext(Dispatchers.IO) {
        try {
            val formBody = FormBody.Builder()
                .add("csrfmiddlewaretoken", session.csrfToken)
                .add("yt_link", url.trim())
                .add("action", "info")
                .add("theme_val", "0")
                .add("video_quality", "high")
                .add("audio_quality", "high")
                .build()

            val req = Request.Builder()
                .url("$BASE_URL/")
                .post(formBody)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("X-CSRFToken", session.csrfToken)
                .header("Cookie", session.cookieHeader)
                .header("Origin", BASE_URL)
                .header("Referer", "$BASE_URL/")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Pull options failed (HTTP ${resp.code})"))
                }
                val html = resp.body?.string().orEmpty()
                val newCsrf = Regex(
                    """name=["']csrfmiddlewaretoken["'][^>]*value=["']([^"']+)["']""",
                    RegexOption.IGNORE_CASE
                ).find(html)?.groupValues?.get(1) ?: session.csrfToken
                val setCookies = resp.headers("Set-Cookie").mapNotNull { h ->
                    h.substringBefore(";").trim().takeIf { it.contains("=") }
                }
                val mergedCookie = if (setCookies.isNotEmpty()) setCookies.joinToString("; ") else session.cookieHeader
                val updatedSession = YtdlSession(csrfToken = newCsrf, cookieHeader = mergedCookie)

                val titleMatch = Regex("""<h3>([\s\S]*?)</h3>""", RegexOption.IGNORE_CASE).find(html)
                val title = cleanMediaTitle(
                    decodeHtml(titleMatch?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), " ")?.trim().orEmpty()),
                    fallback = "Media"
                )

                val videoOptions = mutableListOf<YtdlFormatOption>()
                val audioOptions = mutableListOf<YtdlFormatOption>()

                val trRegex = Regex("""<tr[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
                val tdRegex = Regex("""<td[^>]*>([\s\S]*?)</td>""", RegexOption.IGNORE_CASE)
                val valRegex = Regex("""value=["']([^"']+\s*-\s*https?://[^"']+\s*-\s*[^"']+)["']""", RegexOption.IGNORE_CASE)
                val vCheckRegex = Regex("""id=["']([^"']+)_vcheck["']""", RegexOption.IGNORE_CASE)
                val aCheckRegex = Regex("""id=["']([^"']+)_acheck["']""", RegexOption.IGNORE_CASE)

                for (tr in trRegex.findAll(html)) {
                    val rowHtml = tr.groupValues[1]
                    val cells = tdRegex.findAll(rowHtml).map { m ->
                        decodeHtml(m.groupValues[1].replace(Regex("<[^>]+>"), " "))
                            .replace(Regex("\\s+"), " ")
                            .trim()
                    }.toList()

                    val isVideoRow = vCheckRegex.containsMatchIn(rowHtml)
                    val isAudioRow = aCheckRegex.containsMatchIn(rowHtml)
                    if (!isVideoRow && !isAudioRow) continue

                    val formatId = if (isVideoRow) {
                        vCheckRegex.find(rowHtml)?.groupValues?.get(1)
                    } else {
                        aCheckRegex.find(rowHtml)?.groupValues?.get(1)
                    } ?: valRegex.find(rowHtml)?.groupValues?.get(1)?.substringBefore(" -")?.trim()
                        ?: continue

                    if (isVideoRow && cells.size >= 5) {
                        val ext = cells[0].lowercase()
                        if (ext == "mhtml" || ext.isBlank()) continue
                        videoOptions.add(
                            YtdlFormatOption(
                                formatId = formatId,
                                ext = ext,
                                resolution = cells[1].ifBlank { "Unknown" },
                                fps = cells[2].ifBlank { "-" },
                                codec = cells[3].ifBlank { "-" },
                                size = cells[4].ifBlank { "N/A" },
                                isVideo = true
                            )
                        )
                    } else if (isAudioRow && cells.size >= 3) {
                        val ext = cells[0].lowercase()
                        val codec = cells[1].lowercase()
                        if (ext == "mhtml" || codec == "none" || formatId.startsWith("sb")) continue
                        audioOptions.add(
                            YtdlFormatOption(
                                formatId = formatId,
                                ext = ext,
                                resolution = "Audio",
                                fps = "-",
                                codec = cells[1].ifBlank { ext.uppercase() },
                                size = cells[2].ifBlank { "N/A" },
                                isVideo = false
                            )
                        )
                    }
                }

                Result.success(
                    YtdlCustomOptionsResult(
                        title = title,
                        videoOptions = videoOptions.reversed(),
                        audioOptions = audioOptions.reversed(),
                        session = updatedSession
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Unable to fetch custom options"))
        }
    }

    suspend fun initiateDownload(
        url: String,
        mode: YtdlMediaMode,
        quality: YtdlQuality,
        session: YtdlSession
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val formBody = FormBody.Builder()
                .add("csrfmiddlewaretoken", session.csrfToken)
                .add("yt_link", url.trim())
                .add("action", mode.action)
                .add("video_quality", quality.value)
                .add("audio_quality", quality.value)
                .build()

            val req = Request.Builder()
                .url("$BASE_URL/initiate_download/")
                .post(formBody)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("X-CSRFToken", session.csrfToken)
                .header("Cookie", session.cookieHeader)
                .header("Origin", BASE_URL)
                .header("Referer", "$BASE_URL/")
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Failed to start job (HTTP ${resp.code})"))
                }
                val json = JSONObject(raw)
                val taskId = json.optString("task_id").trim()
                if (taskId.isNotBlank()) {
                    Result.success(taskId)
                } else {
                    Result.failure(Exception(json.optString("error").ifBlank { "Worker rejected the URL" }))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to initiate download"))
        }
    }

    suspend fun startMixDownload(
        url: String,
        videoOption: YtdlFormatOption,
        audioOption: YtdlFormatOption,
        session: YtdlSession
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val formBody = FormBody.Builder()
                .add("csrfmiddlewaretoken", session.csrfToken)
                .add("yt_link", url.trim())
                .add("${videoOption.formatId}_vcheck", "on")
                .add("${audioOption.formatId}_acheck", "on")
                .build()

            val req = Request.Builder()
                .url("$BASE_URL/mix_av/")
                .post(formBody)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/html, */*")
                .header("X-CSRFToken", session.csrfToken)
                .header("Cookie", session.cookieHeader)
                .header("Origin", BASE_URL)
                .header("Referer", "$BASE_URL/")
                .build()

            noRedirectClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location")?.trim()
                if (resp.code in 300..399 && !location.isNullOrBlank()) {
                    val resolved = if (location.startsWith("http")) location else "$BASE_URL$location"
                    return@withContext Result.success(resolved)
                }
                val body = resp.body?.string().orEmpty()
                if (body.trim().startsWith("{")) {
                    val json = JSONObject(body)
                    val taskId = json.optString("task_id").trim()
                    if (taskId.isNotBlank()) {
                        return@withContext Result.success("TASK:$taskId")
                    }
                    val dlUrl = json.optString("download_url").trim()
                    if (dlUrl.isNotBlank()) {
                        return@withContext Result.success(dlUrl)
                    }
                }
                val readyLink = Regex("""/download_ready/[A-Za-z0-9\-_]+/""").find(body)?.value
                if (!readyLink.isNullOrBlank()) {
                    return@withContext Result.success("$BASE_URL$readyLink")
                }
                Result.failure(Exception("Server did not return a mixed download link"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to mix selected streams"))
        }
    }

    suspend fun requestSingleFormatUrl(
        url: String,
        option: YtdlFormatOption,
        session: YtdlSession
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val actionValue = "${option.formatId} - ${url.trim()} - ${option.ext}"
            val formBody = FormBody.Builder()
                .add("csrfmiddlewaretoken", session.csrfToken)
                .add("action", actionValue)
                .build()

            val req = Request.Builder()
                .url("$BASE_URL/dl_from_opt/")
                .post(formBody)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/html, */*")
                .header("X-CSRFToken", session.csrfToken)
                .header("Cookie", session.cookieHeader)
                .header("Origin", BASE_URL)
                .header("Referer", "$BASE_URL/")
                .build()

            noRedirectClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location")?.trim()
                if (resp.code in 300..399 && !location.isNullOrBlank()) {
                    val resolved = if (location.startsWith("http")) location else "$BASE_URL$location"
                    return@withContext Result.success(resolved)
                }
                val body = resp.body?.string().orEmpty()
                if (body.trim().startsWith("{")) {
                    val json = JSONObject(body)
                    val taskId = json.optString("task_id").trim()
                    if (taskId.isNotBlank()) {
                        return@withContext Result.success("TASK:$taskId")
                    }
                    val direct = json.optString("download_url").ifBlank { json.optString("url") }.trim()
                    if (direct.isNotBlank()) {
                        return@withContext Result.success(direct)
                    }
                }
                val readyLink = Regex("""/download_ready/[A-Za-z0-9\-_]+/""").find(body)?.value
                if (!readyLink.isNullOrBlank()) {
                    return@withContext Result.success("$BASE_URL$readyLink")
                }
                Result.failure(Exception("Server did not return a download URL"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to fetch selected format"))
        }
    }

    suspend fun pollTaskStatus(
        taskId: String,
        session: YtdlSession
    ): YtdlTaskUpdate = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$BASE_URL/task_status/$taskId/")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Cookie", session.cookieHeader)
                .header("Referer", "$BASE_URL/")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext YtdlTaskUpdate.Pending
                }
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val state = json.optString("state").uppercase()
                when (state) {
                    "PROGRESS" -> {
                        val percent = json.optDouble("percent", 0.0).toFloat().coerceIn(0f, 100f)
                        val status = json.optString("status").ifBlank { "Processing media..." }
                        YtdlTaskUpdate.Progress(percent = percent, status = status)
                    }
                    "SUCCESS" -> {
                        val resultObj = json.optJSONObject("result")
                        val title = cleanMediaTitle(resultObj?.optString("title"), fallback = "Media")
                        val ext = resultObj?.optString("ext")?.takeIf { it.isNotBlank() }
                        YtdlTaskUpdate.Success(
                            title = title,
                            downloadUrl = "$BASE_URL/download_ready/$taskId/",
                            ext = ext
                        )
                    }
                    "FAILURE" -> {
                        val err = json.optString("error").ifBlank { "Processing failed on server" }
                        YtdlTaskUpdate.Failure(err)
                    }
                    else -> YtdlTaskUpdate.Pending
                }
            }
        } catch (_: Exception) {
            YtdlTaskUpdate.Pending
        }
    }

    suspend fun cancelTask(taskId: String, session: YtdlSession) = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$BASE_URL/cancel_task/$taskId/")
                .header("User-Agent", USER_AGENT)
                .header("Cookie", session.cookieHeader)
                .header("Referer", "$BASE_URL/")
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {}
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
