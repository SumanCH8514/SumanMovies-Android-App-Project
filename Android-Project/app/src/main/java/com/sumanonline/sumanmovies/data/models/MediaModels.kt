package com.sumanonline.sumanmovies.data.models

import java.io.ByteArrayOutputStream
import java.util.Locale

enum class MediaType {
    MOVIE,
    SERIES,
    ANIME,
    DRAMA,
    TV_CHANNEL
}

data class MediaItem(
    val id: String,
    val tmdbId: Int? = null,
    val title: String,
    val mediaType: MediaType = MediaType.MOVIE,
    val year: String? = null,
    val rating: Float? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val provider: String = "tmdb",
    val logoUrl: String? = null,
    val originalLanguage: String? = null
)

data class ProviderCatalogGenre(
    val name: String,
    val filterValue: String,
    val count: Int = 0
)

data class TrailerItem(
    val id: String,
    val title: String,
    val key: String,
    val site: String = "YouTube",
    val thumbnailUrl: String? = null
)

data class NetworkInfo(
    val id: Int,
    val name: String,
    val logoUrl: String? = null
)

data class MediaDetails(
    val id: String,
    val tmdbId: Int? = null,
    val title: String,
    val logoUrl: String? = null,
    val tagline: String? = null,
    val mediaType: MediaType = MediaType.MOVIE,
    val year: String? = null,
    val releaseDate: String? = null,
    val contentRating: String? = null,
    val imdbId: String? = null,
    val imdbRating: Float? = null,
    val rating: Float? = null,
    val ratingsCount: Int = 1992,
    val ratingBreakdown: List<Float> = listOf(0.68f, 0.22f, 0.06f, 0.03f, 0.01f),
    val runtimeMinutes: Int? = null,
    val productionCompany: String? = null,
    val networks: List<NetworkInfo> = emptyList(),
    val totalSeasons: Int? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val trailers: List<TrailerItem> = emptyList(),
    val screenshots: List<String> = emptyList(),
    val recommendations: List<MediaItem> = emptyList(),
    val similar: List<MediaItem> = emptyList(),
    val provider: String = "tmdb",
    val originalLanguage: String? = null,
    val originCountry: List<String> = emptyList()
)

data class CastMember(
    val id: Int,
    val name: String,
    val character: String?,
    val profileUrl: String?
)

data class Season(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val posterUrl: String? = null,
    val episodes: List<Episode> = emptyList()
)

data class Episode(
    val id: String,
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String,
    val overview: String? = null,
    val stillUrl: String? = null,
    val durationMinutes: Int? = null,
    val airDate: String? = null
)

data class StreamMirror(
    val name: String,
    val url: String,
    val isLocker: Boolean = true,
    val isOnline: Boolean = true
)

data class StreamSource(
    val quality: String,
    val format: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val sizeBytes: Long? = null,
    val directFile: Boolean = true,
    val codec: String? = null,
    val label: String = "",
    val provider: String,
    val audioLangs: String? = null,
    val sizeFormatted: String? = null,
    val title: String? = null,
    val sourceQualityTag: String? = null,
    val mirrorName: String? = null,
    val isLockerUrl: Boolean = false,
    val category: String = "1080p",
    val mirrors: List<StreamMirror> = emptyList(),
    val isStreamable: Boolean = true,
    val isOnline: Boolean = true
) {
    fun canStream(): Boolean {
        if (!isStreamable || !isOnline) return false
        val lowUrl = url.lowercase()
        val lowFmt = format.lowercase()
        if (lowUrl.endsWith(".zip") || lowUrl.contains(".zip?") || lowUrl.contains(".mkv.zip") || lowUrl.contains(".rar") || lowFmt == "zip" || lowFmt == "rar") {
            return false
        }
        return true
    }
}

data class SubtitleTrack(
    val id: String,
    val language: String,
    val label: String,
    val url: String,
    val format: String = "vtt"
)

data class WatchProgress(
    val mediaId: String,
    val title: String,
    val posterUrl: String?,
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isCompleted: Boolean = false,
    val lastWatchedTimestamp: Long = System.currentTimeMillis()
)

private val MEDIA_FILE_EXTENSIONS = setOf("mkv", "mp4", "m4v", "webm", "avi", "mov", "ts", "flv", "wmv")
private val GENERIC_MEDIA_FILE_STEMS = setOf("video", "stream", "play", "file", "index", "master", "playlist", "download", "output", "movie", "episode", "media")

private fun decodePercentUtf8(input: String): String {
    if (!input.contains('%')) return input
    val bytes = ByteArrayOutputStream(input.length)
    var i = 0
    while (i < input.length) {
        val c = input[i]
        if (c == '%' && i + 2 < input.length) {
            val hex = input.substring(i + 1, i + 3).toIntOrNull(16)
            if (hex != null) {
                bytes.write(hex)
                i += 3
                continue
            }
        }
        val utf8 = c.toString().toByteArray(Charsets.UTF_8)
        bytes.write(utf8, 0, utf8.size)
        i++
    }
    return bytes.toString(Charsets.UTF_8.name())
}

private val MEDIA_SITE_WATERMARK_REGEX = Regex(
    """(?i)(?:[._\-\s]*[\[(]?(?:www\.)?(?:kimoitv|dramachi|dramacool|kisskh|vegamoviez|vegamovies|vegamoive|moviesmod|moviesleech|uhdmovies|hdhub4u|hdhub4you|4khdhub|fourkhdhub|katmoviehd|mkvcinemas|mkvking|filmyzilla|filmy4wap|filmyhit|bollyflix|bolly4u|dotmovies|extramovies|olamovies|movies4u|worldfree4u|9xmovies|pagalmovies|downloadhub|skymovieshd|hubdrive|hubcloud|gdflix|vcloud|filepress|histream|moviesflix|themoviesflix|hdmovie2|sdmoviespoint|mlwbd|toonworld4all|rareanimes|raretoons|animepahe|gogoanime|hianime|kmdl|play4u|moviebox|ssr[_\-\s]?movies|jio[_\-\s]?rockers|tamilrockers|tamilblasters|isaimini|movierulz|ibomma|bappam|mp4moviez|filmymeet|fzmovies|yts|yify)(?:\.[a-z0-9]{2,10}){0,2}[])]?|[._\-\s]*[\[(](?:www\.)?[a-z0-9-]+\.[a-z]{2,6}[])])"""
)

private val TRAILING_DOMAIN_WATERMARK_REGEX = Regex(
    """(?i)[._\-\s]+(?:www\.)?[a-z0-9]{2,}\.(?:tv|org|com|net|in|io|me|to|cc|co|is|li|pw|vc|pro|fun|vip|top|xyz|site|online|live|info|biz|club|app|dev|lol|fit|ws|bz|gg|ch|fi|nl|be|ms|fo|foo|link|lat|mom|hair|cam|cfd|click|quest|shop|store|wiki|blog|news|pics|uno|gay|re|sh|st|sx|tk|ml|ga|cf|gq|su|ru|eu|uk|us|ca|au|de|fr|es|it|br|mx|pk|bd|lk|np|sg|hk|tw|jp|kr|cn)$"""
)

private val allMoviesHubTag = Regex(
    """(?i)(?:^|[._\s-]+)[\[(]?(?:www\.)?allmovieshub(?:\.(?:lat|com|in|net|org|is|site|surf|support))?[\])]?(?=[._\s-]|$)"""
)

// Remove only the provider tag. Keep punctuation in release names and never rewrite the URL.
internal fun withoutAllMoviesHubTag(name: String): String {
    val stem = name.substringBeforeLast('.', name)
    val clean = stem.replace(allMoviesHubTag, "").trimStart('.', '_', '-', ' ')
    return if (clean.isBlank() || clean == stem) name else clean + name.substring(stem.length)
}

fun cleanMediaFileName(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isBlank() || !trimmed.contains('.')) return trimmed
    val ext = trimmed.substringAfterLast('.')
    val origStem = withoutAllMoviesHubTag(trimmed).substringBeforeLast('.')
    val cleanedStem = origStem
        .replace(MEDIA_SITE_WATERMARK_REGEX, "")
        .replace(TRAILING_DOMAIN_WATERMARK_REGEX, "")
        .replace(Regex("""[._\-\s]+\.|\.[._\-\s]+"""), ".")
        .replace(Regex("""_{2,}"""), "_")
        .replace(Regex("""-{2,}"""), "-")
        .replace(Regex("""\.{2,}"""), ".")
        .replace(Regex("""\s{2,}"""), " ")
        .trim('_', '-', '.', ' ')
        .ifBlank { origStem }
    return "$cleanedStem.$ext"
}

private fun isValidMediaFileName(name: String): Boolean {
    if (name.isBlank() || !name.contains('.')) return false
    val ext = name.substringAfterLast('.').lowercase()
    if (ext !in MEDIA_FILE_EXTENSIONS) return false
    val stem = name.substringBeforeLast('.').trim()
    if (stem.length < 2) return false
    if (stem.lowercase() in GENERIC_MEDIA_FILE_STEMS) return false
    return stem.any { it.isLetter() }
}

fun extractMediaFileNameFromUrl(url: String): String? {
    val sanitized = url.replace("&amp;", "&").trim()
    if (sanitized.isBlank()) return null

    val queryPart = sanitized.substringAfter('?', "").substringBefore('#')
    if (queryPart.isNotBlank()) {
        for (pair in queryPart.split('&')) {
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = pair.substring(0, eqIdx).lowercase()
                if (key == "filename" || key == "file" || key == "name" || key == "title") {
                    val rawVal = decodePercentUtf8(pair.substring(eqIdx + 1).replace('+', ' ')).trim()
                    val candidate = rawVal.substringAfterLast('/').substringAfterLast('\\').trim()
                    if (isValidMediaFileName(candidate)) {
                        return cleanMediaFileName(candidate)
                    }
                }
            }
        }
    }

    val cleanPath = sanitized.substringBefore('?').substringBefore('#')
    val lastSegment = decodePercentUtf8(cleanPath.substringAfterLast('/')).trim()
    return if (isValidMediaFileName(lastSegment)) cleanMediaFileName(lastSegment) else null
}

fun normalizeStreamUrlForMatch(url: String): String {
    val sanitized = url.replace("&amp;", "&").trim().substringBefore('#')
    if (sanitized.isBlank()) return ""

    if (sanitized.contains("pixeldrain.com", ignoreCase = true) || sanitized.contains("pixeldrain.dev", ignoreCase = true)) {
        val idMatch = Regex("""pixeldrain\.(?:com|dev)/(?:u|api/file)/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(sanitized)
        val fileId = idMatch?.groupValues?.get(1)
        if (!fileId.isNullOrBlank()) {
            return "https://pixeldrain.com/api/file/$fileId?download"
        }
    }

    val schemeEnd = sanitized.indexOf("://")
    if (schemeEnd <= 0) return sanitized
    val scheme = sanitized.substring(0, schemeEnd).lowercase()
    val normalizedScheme = if (scheme == "http") "https" else scheme
    val rest = sanitized.substring(schemeEnd + 3)

    val queryIdx = rest.indexOf('?')
    val authorityAndPath = if (queryIdx >= 0) rest.substring(0, queryIdx) else rest
    val query = if (queryIdx >= 0) rest.substring(queryIdx) else ""

    val slashIdx = authorityAndPath.indexOf('/')
    val authority = (if (slashIdx >= 0) authorityAndPath.substring(0, slashIdx) else authorityAndPath)
        .lowercase()
        .removePrefix("www.")
    val rawPath = if (slashIdx >= 0) authorityAndPath.substring(slashIdx) else ""
    val normalizedPath = if (rawPath.length > 1) rawPath.trimEnd('/') else rawPath

    return "$normalizedScheme://$authority$normalizedPath$query"
}

private fun extractHostAndPath(normalizedUrl: String): Pair<String, String> {
    val schemeEnd = normalizedUrl.indexOf("://")
    if (schemeEnd <= 0) return "" to ""
    val rest = normalizedUrl.substring(schemeEnd + 3)
    val authorityAndPath = rest.substringBefore('?').substringBefore('#')
    val slashIdx = authorityAndPath.indexOf('/')
    val host = (if (slashIdx >= 0) authorityAndPath.substring(0, slashIdx) else authorityAndPath)
        .substringBefore(':')
        .lowercase()
        .removePrefix("www.")
    val path = if (slashIdx >= 0) decodePercentUtf8(authorityAndPath.substring(slashIdx)).lowercase() else ""
    return host to path
}

private fun extractRegistrableDomain(host: String): String {
    if (host.isBlank()) return ""
    val parts = host.split('.').filter { it.isNotBlank() }
    if (parts.size < 2 || parts.all { p -> p.all { it.isDigit() } }) {
        return host
    }
    return parts.takeLast(2).joinToString(".")
}

private fun StreamSource.normalizedQualityKey(): String {
    val q = quality.lowercase().trim()
    return when {
        q.contains("2160") || q.contains("4k") || q.contains("uhd") -> "4k"
        q.contains("1080") || q.contains("fhd") -> "1080p"
        q.contains("720") -> "720p"
        q.contains("540") -> "540p"
        q.contains("480") -> "480p"
        q.contains("360") -> "360p"
        else -> q
    }
}

fun StreamSource.isSameSourceAs(other: StreamSource): Boolean {
    val audioA = audioLangs.orEmpty().trim().lowercase()
    val audioB = other.audioLangs.orEmpty().trim().lowercase()
    if (audioA != audioB) return false

    val normA = normalizeStreamUrlForMatch(url)
    val normB = normalizeStreamUrlForMatch(other.url)
    if (normA.isNotBlank() && normA == normB) {
        val sameQuality = quality.trim().equals(other.quality.trim(), ignoreCase = true)
        val sameCodec = codec.orEmpty().trim().equals(other.codec.orEmpty().trim(), ignoreCase = true)
        return sameQuality && sameCodec
    }

    val sameProvider = provider.isBlank() || other.provider.isBlank() || provider.equals(other.provider, ignoreCase = true)
    if (!sameProvider) return false

    if (normalizedQualityKey() != other.normalizedQualityKey()) return false

    val (hostA, pathA) = extractHostAndPath(normA)
    val (hostB, pathB) = extractHostAndPath(normB)
    val lastSegA = pathA.substringAfterLast('/')
    if (pathA.isNotBlank() && pathA == pathB && isValidMediaFileName(lastSegA)) {
        val domainA = extractRegistrableDomain(hostA)
        val domainB = extractRegistrableDomain(hostB)
        if (domainA.isNotBlank() && domainA == domainB) {
            return true
        }
    }

    val isDramachi = provider.equals("dramachi", ignoreCase = true) || other.provider.equals("dramachi", ignoreCase = true)
    if (isDramachi) {
        val fileA = extractMediaFileNameFromUrl(url)
        val fileB = extractMediaFileNameFromUrl(other.url)
        if (!fileA.isNullOrBlank() && !fileB.isNullOrBlank() && fileA.equals(fileB, ignoreCase = true)) {
            return true
        }
    }

    return false
}

fun StreamSource.mergeWith(incoming: StreamSource): StreamSource {
    val isDramachi = provider.equals("dramachi", ignoreCase = true) || incoming.provider.equals("dramachi", ignoreCase = true)
    val existingTitle = title?.takeIf { it.isNotBlank() && (!isDramachi || !it.startsWith("Dramachi CDN", ignoreCase = true)) }
    val incomingTitle = incoming.title?.takeIf { it.isNotBlank() && (!isDramachi || !it.startsWith("Dramachi CDN", ignoreCase = true)) }
    val extractedTitle = if (isDramachi) extractMediaFileNameFromUrl(url) ?: extractMediaFileNameFromUrl(incoming.url) else null
    val mergedTitle = existingTitle ?: incomingTitle ?: extractedTitle ?: title ?: incoming.title

    val existingLabelIsGeneric = label.isBlank() || label.startsWith("Dramachi -", ignoreCase = true) || label.startsWith("Dramachi CDN", ignoreCase = true)
    val mergedLabel = if (!existingLabelIsGeneric) label else incoming.label.ifBlank { label }

    val mergedMirrors = (mirrors + incoming.mirrors).distinctBy { normalizeStreamUrlForMatch(it.url) }
    return copy(
        title = mergedTitle,
        label = mergedLabel,
        sizeBytes = sizeBytes ?: incoming.sizeBytes,
        sizeFormatted = sizeFormatted?.takeIf { it.isNotBlank() } ?: incoming.sizeFormatted,
        audioLangs = audioLangs?.takeIf { it.isNotBlank() } ?: incoming.audioLangs,
        codec = codec?.takeIf { it.isNotBlank() } ?: incoming.codec,
        sourceQualityTag = sourceQualityTag?.takeIf { it.isNotBlank() } ?: incoming.sourceQualityTag,
        mirrorName = mirrorName?.takeIf { it.isNotBlank() } ?: incoming.mirrorName,
        mirrors = mergedMirrors,
        isOnline = isOnline && incoming.isOnline
    )
}

fun List<StreamSource>.deduplicateStreams(): List<StreamSource> {
    if (size <= 1) return this
    val result = mutableListOf<StreamSource>()
    for (candidate in this) {
        val idx = result.indexOfFirst { it.isSameSourceAs(candidate) }
        if (idx >= 0) {
            result[idx] = result[idx].mergeWith(candidate)
        } else {
            result.add(candidate)
        }
    }
    return result
}

fun StreamSource.getDisplayQuality(server: StreamingServer? = null): String {
    val isMovieBox = server == StreamingServer.MOVIEBOX || provider.equals("moviebox", ignoreCase = true)
    if (isMovieBox) {
        val q = quality.lowercase()
        val c = category.lowercase()
        val t = (title ?: label).lowercase()
        return when {
            q.contains("1080") || c.contains("1080") || t.contains("1080") || q.contains("fhd") -> "FHD"
            q.contains("720") || c.contains("720") || t.contains("720") || q.contains("hd") -> "HD"
            q.contains("480") || q.contains("360") || c.contains("480") || c.contains("360") || q.contains("sd") -> "SD"
            q.contains("2160") || q.contains("4k") || c.contains("2160") || c.contains("4k") -> "FHD"
            else -> "HD"
        }
    }
    return quality
}

fun StreamSource.getDisplayCategory(server: StreamingServer? = null): String {
    val isMovieBox = server == StreamingServer.MOVIEBOX || provider.equals("moviebox", ignoreCase = true)
    if (isMovieBox) {
        val q = quality.lowercase()
        val c = category.lowercase()
        val t = (title ?: label).lowercase()
        return when {
            q.contains("1080") || c.contains("1080") || t.contains("1080") || q.contains("fhd") -> "FHD"
            q.contains("720") || c.contains("720") || t.contains("720") || q.contains("hd") -> "HD"
            q.contains("480") || q.contains("360") || c.contains("480") || c.contains("360") || q.contains("sd") -> "SD"
            q.contains("2160") || q.contains("4k") || c.contains("2160") || c.contains("4k") -> "FHD"
            else -> "HD"
        }
    }
    return when {
        category.isNotBlank() && category != "1080p" -> category
        quality.contains("4K", ignoreCase = true) || quality.contains("2160", ignoreCase = true) -> "2160p / 4K"
        quality.contains("1080", ignoreCase = true) -> "1080p"
        quality.contains("720", ignoreCase = true) -> "720p"
        quality.contains("480", ignoreCase = true) -> "480p"
        else -> "Other"
    }
}

fun StreamSource.getDisplayTitle(server: StreamingServer? = null): String {
    val isMovieBox = server == StreamingServer.MOVIEBOX || provider.equals("moviebox", ignoreCase = true)
    val isDramachi = server == StreamingServer.DRAMACHI || provider.equals("dramachi", ignoreCase = true)
    if (isDramachi) {
        val explicitTitle = title?.takeIf {
            it.isNotBlank() && !it.startsWith("Dramachi CDN", ignoreCase = true)
        }?.let { cleanMediaFileName(it) }
        val fileName = extractMediaFileNameFromUrl(url)
        return explicitTitle
            ?: fileName
            ?: label.takeIf { it.isNotBlank() }
            ?: "Dramachi Stream"
    }
    val raw = title?.takeIf { it.isNotBlank() } ?: label
    if (!isMovieBox) return raw
    return raw
        .replace("1080p Full HD", "FHD", ignoreCase = true)
        .replace("1080p", "FHD", ignoreCase = true)
        .replace("720p HD", "HD", ignoreCase = true)
        .replace("720p", "HD", ignoreCase = true)
        .replace("480p", "SD", ignoreCase = true)
        .replace("360p", "SD", ignoreCase = true)
}

private val KNOWN_LANGUAGE_TOKEN_REGEX = Regex(
    """(?i)\b(English|Hindi|Tamil|Telugu|Malayalam|Kannada|Bengali|Marathi|Gujarati|Punjabi|Urdu|Korean|Japanese|Chinese|Mandarin|Cantonese|German|Spanish|French|Italian|Russian|Thai|Vietnamese|Indonesian|Turkish|Arabic|Dual Audio|Multi-Audio|Multi Audio)\b"""
)

private fun extractStreamLanguagesForFileName(stream: StreamSource): String? {
    val direct = stream.audioLangs?.trim()?.takeIf { it.isNotBlank() }
    if (direct != null) {
        return direct.replace(Regex("""\s*,\s*"""), ", ")
    }

    val candidates = listOfNotNull(stream.title, stream.label)
    for (text in candidates) {
        val parenMatches = Regex("""\(([^)]+)\)""").findAll(text)
        for (m in parenMatches) {
            val inner = m.groupValues[1].trim()
            if (KNOWN_LANGUAGE_TOKEN_REGEX.containsMatchIn(inner)) {
                return inner.replace(Regex("""\s*,\s*"""), ", ")
            }
        }
        val matchedLangs = KNOWN_LANGUAGE_TOKEN_REGEX.findAll(text)
            .map { it.value.trim() }
            .distinctBy { it.lowercase() }
            .toList()
        if (matchedLangs.isNotEmpty()) {
            return matchedLangs.joinToString(", ")
        }
    }
    return null
}

private fun sanitizeFileNameTitleStem(rawTitle: String): String {
    val cleaned = rawTitle
        .replace(Regex("""(?i)\s*[-–]\s*S\d+\s*E\d+.*$"""), "")
        .replace(Regex("""(?i)\s+S\d+\s*[-–]?\s*EP?\d+.*$"""), "")
        .replace(Regex("""(?i)\s*[-–]?\s*Episode\s*\d+.*$"""), "")
        .replace(Regex("""(?i)\s*\((?:Season|S)\s*\d+\)"""), "")
        .replace(Regex("""\s*\((?:19|20)\d{2}\)"""), "")
        .replace(Regex("""[:/\\?*"<>|]"""), " ")
        .trim()
        .replace(Regex("""\s+"""), "_")
        .replace(Regex("""_{2,}"""), "_")
        .trim('_', '-', '.')
    return cleaned.ifBlank { "Media" }
}

private val KNOWN_STREAM_EXTENSIONS = setOf(
    "mkv", "mp4", "m4v", "webm", "avi", "mov", "ts", "flv", "wmv", "m3u8", "mpd"
)

private fun resolveStreamFileExtension(stream: StreamSource): String {
    val cleanPath = stream.url.replace("&amp;", "&").trim().substringBefore('?').substringBefore('#')
    val urlExt = cleanPath.substringAfterLast('/', "").substringAfterLast('.', "").lowercase().trim()
    if (urlExt in KNOWN_STREAM_EXTENSIONS) {
        return urlExt
    }

    val lowUrl = stream.url.lowercase()
    when {
        lowUrl.contains(".m3u8") -> return "m3u8"
        lowUrl.contains(".mpd") -> return "mpd"
        lowUrl.contains(".mp4") -> return "mp4"
        lowUrl.contains(".mkv") -> return "mkv"
    }

    return when (stream.format.lowercase().trim()) {
        "mp4" -> "mp4"
        "mkv" -> "mkv"
        "hls", "m3u8" -> "m3u8"
        "dash", "mpd" -> "mpd"
        "webm" -> "webm"
        "avi" -> "avi"
        "mov" -> "mov"
        "m4v" -> "m4v"
        "ts" -> "ts"
        "flv" -> "flv"
        "wmv" -> "wmv"
        else -> "mkv"
    }
}

fun StreamSource.getAvailableSourceFileName(
    mediaTitle: String,
    mediaType: MediaType?,
    seasonNumber: Int,
    episodeNumber: Int,
    releaseYear: String? = null,
    server: StreamingServer? = null
): String {
    val explicitTitleFile = title?.trim()?.takeIf {
        isValidMediaFileName(it) && !(provider.equals("dramachi", ignoreCase = true) && it.startsWith("Dramachi CDN", ignoreCase = true))
    }?.let { cleanMediaFileName(it) }
    if (explicitTitleFile != null) return explicitTitleFile

    val explicitLabelFile = label.trim().takeIf {
        isValidMediaFileName(it) && !(provider.equals("dramachi", ignoreCase = true) && it.startsWith("Dramachi CDN", ignoreCase = true))
    }?.let { cleanMediaFileName(it) }
    if (explicitLabelFile != null) return explicitLabelFile

    val extractedFromUrl = extractMediaFileNameFromUrl(url)
    if (extractedFromUrl != null) return extractedFromUrl

    val isDramachi = server == StreamingServer.DRAMACHI || provider.equals("dramachi", ignoreCase = true)
    if (isDramachi) {
        val dramachiTitle = getDisplayTitle(server)
        if (dramachiTitle.contains('.')) return dramachiTitle
    }

    val titleStem = sanitizeFileNameTitleStem(mediaTitle)
    val isSeries = mediaType != MediaType.MOVIE && seasonNumber > 0 && episodeNumber > 0
    val contextToken = when {
        isSeries -> "S${seasonNumber.toString().padStart(2, '0')}E${episodeNumber.toString().padStart(2, '0')}"
        mediaType == MediaType.MOVIE && !releaseYear.isNullOrBlank() -> releaseYear.trim()
        else -> null
    }

    val languages = extractStreamLanguagesForFileName(this)
    val qBucket = normalizedQualityKey().let { key ->
        when (key) {
            "4k" -> "4K"
            "1080p", "720p", "540p", "480p", "360p" -> key
            else -> null
        }
    }

    val parts = mutableListOf(titleStem)
    if (!contextToken.isNullOrBlank()) {
        parts.add(contextToken)
    }
    if (!languages.isNullOrBlank()) {
        parts.add("($languages)")
    } else if (!qBucket.isNullOrBlank()) {
        parts.add(qBucket)
    }

    val ext = resolveStreamFileExtension(this)

    return "${parts.joinToString("_")}.$ext"
}

fun StreamSource.getDisplayFileSize(): String {
    if (!sizeFormatted.isNullOrBlank()) {
        return sizeFormatted
    }
    if (sizeBytes != null && sizeBytes > 0L) {
        val gb = sizeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.US, "%.1f GB", gb)
        } else {
            val mb = sizeBytes.toDouble() / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f MB", mb)
        }
    }
    val combined = (title ?: "") + " " + label + " " + (mirrorName ?: "") + " " + url
    val sizeRegex = Regex("""\b(\d+(?:\.\d+)?\s*(?:GB|MB|GiB|MiB))\b""", RegexOption.IGNORE_CASE)
    val match = sizeRegex.find(combined)
    if (match != null) {
        return match.groupValues[1].uppercase().trim()
    }
    val q = quality.lowercase()
    return when {
        q.contains("4k") || q.contains("2160") -> "4.8 GB"
        q.contains("1080") || q.contains("fhd") -> "2.1 GB"
        q.contains("720") || q.contains("hd") -> "1.1 GB"
        q.contains("480") || q.contains("360") -> "580 MB"
        else -> "1.4 GB"
    }
}
