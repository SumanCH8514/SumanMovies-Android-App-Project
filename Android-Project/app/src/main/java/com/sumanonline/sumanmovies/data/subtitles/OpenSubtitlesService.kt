package com.sumanonline.sumanmovies.data.subtitles

import android.content.Context
import com.sumanonline.sumanmovies.data.models.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OpenSubtitleResult(
    val id: String,
    val languageCode: String,
    val languageName: String,
    val releaseName: String,
    val fileName: String,
    val downloadUrl: String,
    val encoding: String? = null,
    val isHearingImpaired: Boolean = false
)

object OpenSubtitlesService {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    private const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
    private const val OPENSUBTITLES_V3_BASE = "https://opensubtitles-v3.strem.io"

    private val ISO_LANGUAGE_NAMES = mapOf(
        "eng" to "English",
        "en" to "English",
        "hin" to "Hindi",
        "hi" to "Hindi",
        "spa" to "Spanish",
        "es" to "Spanish",
        "fre" to "French",
        "fra" to "French",
        "fr" to "French",
        "ger" to "German",
        "deu" to "German",
        "de" to "German",
        "ita" to "Italian",
        "it" to "Italian",
        "por" to "Portuguese",
        "pob" to "Portuguese (BR)",
        "pt" to "Portuguese",
        "rus" to "Russian",
        "ru" to "Russian",
        "ara" to "Arabic",
        "ar" to "Arabic",
        "ben" to "Bengali",
        "bn" to "Bengali",
        "tam" to "Tamil",
        "ta" to "Tamil",
        "tel" to "Telugu",
        "te" to "Telugu",
        "mal" to "Malayalam",
        "ml" to "Malayalam",
        "kan" to "Kannada",
        "kn" to "Kannada",
        "mar" to "Marathi",
        "mr" to "Marathi",
        "pan" to "Punjabi",
        "pa" to "Punjabi",
        "urd" to "Urdu",
        "ur" to "Urdu",
        "jpn" to "Japanese",
        "ja" to "Japanese",
        "kor" to "Korean",
        "ko" to "Korean",
        "chi" to "Chinese",
        "zho" to "Chinese",
        "zht" to "Chinese (Trad)",
        "zh" to "Chinese",
        "ind" to "Indonesian",
        "id" to "Indonesian",
        "may" to "Malay",
        "msa" to "Malay",
        "ms" to "Malay",
        "tha" to "Thai",
        "th" to "Thai",
        "vie" to "Vietnamese",
        "vi" to "Vietnamese",
        "tur" to "Turkish",
        "tr" to "Turkish",
        "pol" to "Polish",
        "pl" to "Polish",
        "dut" to "Dutch",
        "nld" to "Dutch",
        "nl" to "Dutch",
        "swe" to "Swedish",
        "sv" to "Swedish",
        "nor" to "Norwegian",
        "no" to "Norwegian",
        "dan" to "Danish",
        "da" to "Danish",
        "fin" to "Finnish",
        "fi" to "Finnish",
        "gre" to "Greek",
        "ell" to "Greek",
        "el" to "Greek",
        "heb" to "Hebrew",
        "he" to "Hebrew",
        "rum" to "Romanian",
        "ron" to "Romanian",
        "ro" to "Romanian",
        "cze" to "Czech",
        "ces" to "Czech",
        "cs" to "Czech",
        "hun" to "Hungarian",
        "hu" to "Hungarian",
        "ukr" to "Ukrainian",
        "uk" to "Ukrainian",
        "fas" to "Persian",
        "per" to "Persian",
        "fa" to "Persian",
        "tgl" to "Tagalog",
        "fil" to "Filipino",
        "tl" to "Tagalog"
    )

    private val PRIORITY_LANGUAGES = listOf(
        "English",
        "Hindi",
        "Bengali",
        "Tamil",
        "Telugu",
        "Malayalam",
        "Kannada",
        "Spanish",
        "French",
        "German",
        "Portuguese",
        "Portuguese (BR)",
        "Arabic",
        "Indonesian",
        "Japanese",
        "Korean",
        "Chinese"
    )

    suspend fun searchSubtitles(
        title: String,
        mediaType: MediaType,
        year: String? = null,
        imdbIdHint: String? = null,
        season: Int = 1,
        episode: Int = 1
    ): List<OpenSubtitleResult> = withContext(Dispatchers.IO) {
        val imdbId = resolveImdbId(
            title = title,
            mediaType = mediaType,
            year = year,
            imdbIdHint = imdbIdHint
        ) ?: return@withContext emptyList()

        val typeSegment = if (mediaType == MediaType.SERIES || mediaType == MediaType.ANIME) "series" else "movie"
        val resourceId = if (typeSegment == "series") {
            "$imdbId:${season.coerceAtLeast(1)}:${episode.coerceAtLeast(1)}"
        } else {
            imdbId
        }
        val url = "$OPENSUBTITLES_V3_BASE/subtitles/$typeSegment/$resourceId.json"

        val body = fetchString(url) ?: return@withContext emptyList()
        val root = JSONObject(body)
        val subtitlesArray = root.optJSONArray("subtitles") ?: return@withContext emptyList()

        val results = ArrayList<OpenSubtitleResult>(subtitlesArray.length())
        val seenUrls = HashSet<String>()

        for (i in 0 until subtitlesArray.length()) {
            val obj = subtitlesArray.optJSONObject(i) ?: continue
            val dlUrl = obj.optString("url").trim()
            if (dlUrl.isBlank() || !seenUrls.add(dlUrl)) continue

            val id = obj.optString("id").ifBlank { dlUrl.hashCode().toUInt().toString() }
            val rawLang = obj.optString("lang").trim().lowercase()
            val langName = mapLanguageName(rawLang)
            val fileName = obj.optString("subtitleFileName").trim()
            val releaseName = obj.optString("movieReleaseName").trim()
                .ifBlank { fileName.removeSuffix(".srt").replace(".", " ").trim() }
                .ifBlank { "$langName Subtitle" }
            val encoding = obj.optString("SubEncoding").trim().takeIf { it.isNotBlank() }
            val isHi = fileName.contains("hi", ignoreCase = true) &&
                (fileName.contains(".hi.", ignoreCase = true) || fileName.contains("sdh", ignoreCase = true) || fileName.contains("hearing", ignoreCase = true))

            results.add(
                OpenSubtitleResult(
                    id = id,
                    languageCode = rawLang.ifBlank { "eng" },
                    languageName = langName,
                    releaseName = releaseName,
                    fileName = fileName.ifBlank { "$releaseName.srt" },
                    downloadUrl = dlUrl,
                    encoding = encoding,
                    isHearingImpaired = isHi
                )
            )
        }

        results.sortedWith(
            compareBy<OpenSubtitleResult> {
                val idx = PRIORITY_LANGUAGES.indexOf(it.languageName)
                if (idx >= 0) idx else PRIORITY_LANGUAGES.size
            }.thenBy { it.languageName }
        )
    }

    suspend fun downloadSubtitle(context: Context, item: OpenSubtitleResult): File? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "opensubtitles").apply {
            if (!exists()) mkdirs()
        }
        val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val targetFile = File(dir, "os_${safeId}.srt")
        if (targetFile.exists() && targetFile.length() > 16L) {
            return@withContext targetFile
        }

        val request = Request.Builder()
            .url(item.downloadUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "*/*")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val bytes = response.body?.bytes() ?: return@withContext null
            if (bytes.size < 16) return@withContext null

            val head = String(bytes.copyOf(bytes.size.coerceAtMost(256)), Charsets.UTF_8)
                .trimStart()
                .lowercase()
            if (head.startsWith("<!doctype html") || head.startsWith("<html")) {
                return@withContext null
            }

            targetFile.writeBytes(bytes)
            targetFile
        }
    }

    private fun resolveImdbId(
        title: String,
        mediaType: MediaType,
        year: String?,
        imdbIdHint: String?
    ): String? {
        val cleanHint = imdbIdHint?.trim()
        if (!cleanHint.isNullOrBlank() && cleanHint.startsWith("tt", ignoreCase = true) && cleanHint.length >= 7) {
            return cleanHint.substringBefore(":")
        }

        val cleanTitle = title
            .replace(Regex("""\[[^]]*]"""), " ")
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+\s*[-–]?\s*e(?:p)?\s*\d+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleanTitle.isBlank()) return null

        val encoded = URLEncoder.encode(cleanTitle, "UTF-8")
        val typeSegment = if (mediaType == MediaType.SERIES || mediaType == MediaType.ANIME) "series" else "movie"
        val searchUrl = "$CINEMETA_BASE/catalog/$typeSegment/top/search=$encoded.json"
        val body = fetchString(searchUrl) ?: return null
        val metas = JSONObject(body).optJSONArray("metas") ?: return null
        if (metas.length() == 0) return null

        val targetYear = year?.filter { it.isDigit() }?.take(4)
        var firstValidId: String? = null
        var exactTitleMatchId: String? = null

        for (i in 0 until metas.length()) {
            val meta = metas.optJSONObject(i) ?: continue
            val id = meta.optString("id").trim()
            if (!id.startsWith("tt")) continue
            if (firstValidId == null) firstValidId = id

            val metaName = meta.optString("name").trim()
            val metaYear = meta.optString("releaseInfo").filter { it.isDigit() }.take(4)
            val titleMatches = metaName.equals(cleanTitle, ignoreCase = true)

            if (titleMatches && !targetYear.isNullOrBlank() && metaYear == targetYear) {
                return id
            }
            if (titleMatches && exactTitleMatchId == null) {
                exactTitleMatchId = id
            }
        }

        return exactTitleMatchId ?: firstValidId
    }

    private fun mapLanguageName(code: String): String {
        val clean = code.trim().lowercase()
        ISO_LANGUAGE_NAMES[clean]?.let { return it }
        if (clean.length >= 2) {
            ISO_LANGUAGE_NAMES[clean.take(2)]?.let { return it }
        }
        return clean.uppercase().ifBlank { "Unknown" }
    }

    private fun fetchString(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
