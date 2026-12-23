package com.sumanonline.sumanmovies.util

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import kotlin.math.abs

object MediaMatcher {
    private val stopWords = setOf(
        "the", "a", "an", "and", "of", "in", "to", "for", "with", "on", "at", "by", "from", "s"
    )

    private val releaseTags = setOf(
        "4k", "2160p", "1080p", "720p", "480p", "360p", "ds4k", "uhd", "fhd", "hd", "sd",
        "web", "dl", "webdl", "webrip", "bluray", "brrip", "hdrip", "dvdrip", "remux",
        "x264", "x265", "h264", "h265", "hevc", "avc", "av1", "10bit", "8bit", "bit",
        "hdr", "hdr10", "hdr10plus", "dv", "dovi", "dolbyvision",
        "dd5", "dd51", "dd2", "dd20", "ddp", "ddp51", "ddp20", "ddp71", "atmos", "dolby",
        "stereo", "surround", "digital", "plus", "aac", "ac3", "dts", "truehd",
        "hindi", "english", "korean", "tamil", "telugu", "malayalam", "kannada", "bengali",
        "marathi", "punjabi", "gujarati", "urdu", "japanese", "chinese", "mandarin", "cantonese",
        "spanish", "french", "german", "italian", "russian", "thai", "vietnamese", "indonesian",
        "turkish", "arabic", "dual", "audio", "multi", "multiaudio", "dualaudio", "org", "clean",
        "dub", "dubbed",
        "primevideo", "prime", "netflix", "nf", "hotstar", "disney", "hulu", "apple", "appletv",
        "appletvplus", "zee5", "sonyliv", "jiocinema", "jio", "mxplayer", "voot", "altbalaji",
        "lionsgate", "paramount", "peacock", "hbo", "max", "crunchyroll", "aha", "hoichoi",
        "ep", "eps", "episode", "episodes", "all", "complete", "pack", "added", "vol", "volume",
        "esub", "esubs", "msub", "msubs", "sub", "subs", "subtitles", "movie", "series",
        "tv", "download", "watch", "online", "rip", "extended", "unrated", "part", "proper"
    )

    fun toAsciiSearchTitle(text: String): String {
        if (text.isBlank()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                'ş' -> sb.append('s')
                'Ş' -> sb.append('S')
                'ğ' -> sb.append('g')
                'Ğ' -> sb.append('G')
                'ı' -> sb.append('i')
                'İ' -> sb.append('I')
                'ç' -> sb.append('c')
                'Ç' -> sb.append('C')
                'ö' -> sb.append('o')
                'Ö' -> sb.append('O')
                'ü' -> sb.append('u')
                'Ü' -> sb.append('U')
                'ø' -> sb.append('o')
                'Ø' -> sb.append('O')
                'ł' -> sb.append('l')
                'Ł' -> sb.append('L')
                'đ' -> sb.append('d')
                'Đ' -> sb.append('D')
                'ß' -> sb.append("ss")
                in '\u00C0'..'\u024F', in '\u1E00'..'\u1EFF' -> {
                    val decomposed = java.text.Normalizer.normalize(ch.toString(), java.text.Normalizer.Form.NFD)
                    for (d in decomposed) {
                        if (Character.getType(d) != Character.NON_SPACING_MARK.toInt()) {
                            sb.append(d)
                        }
                    }
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun normalizeForMatching(text: String): String {
        val stripped = toAsciiSearchTitle(text)
        return stripped.lowercase()
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\(season\s*\d+\)"""), " ")
            .replace(Regex("""(?i)\[season\s*\d+\]"""), " ")
            .replace(Regex("""(?i)\bseason\s*\d+\s*[-–]\s*\d+\b"""), " ")
            .replace(Regex("""(?i)\bseason\s*\d+\b"""), " ")
            .replace(Regex("""(?i)\bs\d{1,2}\s*[-–]\s*s?\d{1,2}\b"""), " ")
            .replace(Regex("""(?i)\bs\d{1,2}\b"""), " ")
            .replace(Regex("""(?i)\[?\s*ep\s*[-–]?\s*\d+\s*(?:added)?\s*\]?"""), " ")
            .replace(Regex("""(?i)\[?\s*all\s+episodes\s*\]?"""), " ")
            .replace(Regex("""(?i)\[\s*(?:nf|primevideo|netflix|hotstar|disney|zee5|sonyliv)\s+series\s*\]"""), " ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun buildSearchQueries(title: String): List<String> {
        val stripped = toAsciiSearchTitle(title)
        val cleanFull = stripped
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .trim()

        val noPunctuation = cleanFull
            .replace(Regex("""[:\-/]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val baseOnly = cleanFull
            .replace(Regex("""[:\-/].*"""), "")
            .trim()

        val list = mutableListOf<String>()
        if (cleanFull.isNotBlank()) list.add(cleanFull)
        if (noPunctuation.isNotBlank() && noPunctuation != cleanFull) list.add(noPunctuation)
        if (baseOnly.isNotBlank() && baseOnly != cleanFull && baseOnly != noPunctuation) list.add(baseOnly)

        val firstWord = cleanFull.split(" ").firstOrNull()?.trim()
        if (!firstWord.isNullOrBlank() && firstWord.length >= 4 && firstWord != cleanFull && firstWord != baseOnly) {
            list.add(firstWord)
        }

        return list
    }

    private fun isReleaseTitleProvider(candidate: MediaItem): Boolean {
        val idLow = candidate.id.lowercase()
        val provLow = candidate.provider.lowercase()
        return idLow.startsWith("hdhub4u:") ||
            idLow.startsWith("fourkhdhub:") ||
            idLow.startsWith("4khdhub:") ||
            idLow.startsWith("kmdl:") ||
            provLow.contains("hdhub") ||
            provLow == "kmdl"
    }

    private fun isAnimeCatalogProvider(candidate: MediaItem): Boolean {
        val idLow = candidate.id.lowercase()
        val provLow = candidate.provider.lowercase()
        return idLow.startsWith("reanime:") ||
            idLow.startsWith("animexin:") ||
            provLow == "reanime" ||
            provLow == "animexin"
    }

    fun scoreCandidate(
        candidate: MediaItem,
        targetTitle: String,
        targetYear: String? = null,
        season: Int = 0,
        isSeries: Boolean = false,
        targetTmdbId: Int? = null
    ): Int {
        if (targetTmdbId != null && targetTmdbId > 0 && candidate.tmdbId != null && candidate.tmdbId > 0) {
            if (candidate.tmdbId != targetTmdbId) {
                return 0
            }
        }

        val normTarget = normalizeForMatching(targetTitle)
        val normCandidate = normalizeForMatching(candidate.title)
        if (normTarget.isBlank() || normCandidate.isBlank()) return 0

        val targetTokens = normTarget.split(" ")
            .filter { it.isNotBlank() && it !in stopWords && !it.all { ch -> ch.isDigit() } }
            .toSet()
        val candidateTokens = normCandidate.split(" ")
            .filter { it.isNotBlank() && it !in stopWords && it !in releaseTags && !it.all { ch -> ch.isDigit() } }
            .toSet()

        val isReleaseProvider = isReleaseTitleProvider(candidate)
        val isAnimeProvider = isAnimeCatalogProvider(candidate)
        val isGeneralCatalog = !isReleaseProvider && !isAnimeProvider

        val commonTokens = targetTokens.intersect(candidateTokens)
        val missingFromCandidate = targetTokens - candidateTokens
        val extraInCandidate = candidateTokens - targetTokens

        if (targetTokens.isNotEmpty()) {
            if (commonTokens.isEmpty() && !normCandidate.contains(normTarget) && !normTarget.contains(normCandidate)) {
                return 0
            }
            val targetCoverage = commonTokens.size.toDouble() / targetTokens.size.toDouble()
            if (targetCoverage < 0.5 && !normCandidate.contains(normTarget)) {
                return 0
            }
            if (isGeneralCatalog && candidateTokens.isNotEmpty() && extraInCandidate.isNotEmpty()) {
                val candidateCoverage = commonTokens.size.toDouble() / candidateTokens.size.toDouble()
                if (candidateCoverage < 0.5) {
                    return 0
                }
            }
        } else {
            if (normTarget != normCandidate && !normCandidate.contains(normTarget) && !normTarget.contains(normCandidate)) {
                return 0
            }
        }

        var score = 0

        if (targetTmdbId != null && targetTmdbId > 0 && candidate.tmdbId == targetTmdbId) {
            score += 2000
        }

        if (normTarget == normCandidate) {
            score += 2500
        } else {
            if (missingFromCandidate.isNotEmpty()) {
                score -= missingFromCandidate.size * 250
            } else {
                score += 400
                if (isReleaseProvider) {
                    score += 400
                }
            }

            if (missingFromCandidate.isEmpty()) {
                if (isGeneralCatalog) {
                    score -= minOf(extraInCandidate.size * 220, 900)
                } else if (isAnimeProvider) {
                    score -= minOf(extraInCandidate.size * 60, 240)
                }
            } else {
                if (isReleaseProvider) {
                    score -= minOf(extraInCandidate.size * 25, 100)
                } else {
                    score -= extraInCandidate.size * 200
                }
            }

            score += commonTokens.size * 100

            if (normCandidate.contains(normTarget)) {
                if (isReleaseProvider || extraInCandidate.isEmpty()) {
                    score += 250
                }
            } else if (normTarget.contains(normCandidate)) {
                score += 50
            }
        }

        val candidateIsSeries = candidate.mediaType == MediaType.SERIES ||
            candidate.title.contains("Season", ignoreCase = true) ||
            candidate.title.contains("S0", ignoreCase = true) ||
            Regex("""(?i)\bs\d{1,2}\b""").containsMatchIn(candidate.title)

        val exactSeasonMatch = if (season > 0) {
            val exactSeasonRegex = Regex("""\b(?:Season\s*0?|S0?)$season\b""", RegexOption.IGNORE_CASE)
            val rangeRegex = Regex("""\b(?:Season\s*0?|S0?)(\d{1,2})\s*[-–]\s*(?:Season\s*0?|S0?)?(\d{1,2})\b""", RegexOption.IGNORE_CASE)
            val rangeMatch = rangeRegex.find(candidate.title)
            val inRange = rangeMatch?.let {
                val sStart = it.groupValues[1].toIntOrNull() ?: 0
                val sEnd = it.groupValues[2].toIntOrNull() ?: 0
                season in sStart..sEnd
            } ?: false
            inRange || exactSeasonRegex.containsMatchIn(candidate.title)
        } else {
            false
        }

        val parsedTargetYear = targetYear?.toIntOrNull()
        val parsedCandidateYear = candidate.year?.toIntOrNull()
            ?: Regex("""\b(19\d{2}|20\d{2})\b""").find(candidate.title)?.value?.toIntOrNull()

        if (parsedTargetYear != null && parsedCandidateYear != null) {
            val isTvContext = isSeries || season > 0 || candidateIsSeries
            if (isTvContext) {
                val diff = parsedCandidateYear - parsedTargetYear
                val absDiff = abs(diff)
                when {
                    diff == 0 -> score += 500
                    absDiff == 1 -> score += 200
                    diff in 2..12 -> {
                        if (isReleaseProvider || exactSeasonMatch || (season > 1 && normTarget == normCandidate)) {
                            score += 200
                        } else if (isGeneralCatalog && extraInCandidate.isNotEmpty()) {
                            return 0
                        } else {
                            score -= 200
                        }
                    }
                    diff > 12 -> {
                        if (season > 1 && normTarget == normCandidate) {
                            score += 50
                        } else {
                            score -= 900
                        }
                    }
                    else -> {
                        score -= 900
                    }
                }
            } else {
                val diff = abs(parsedTargetYear - parsedCandidateYear)
                when {
                    diff == 0 -> score += 500
                    diff == 1 -> score += 150
                    diff == 2 -> score -= 250
                    else -> {
                        if (isReleaseProvider && normTarget == normCandidate) {
                            score -= 350
                        } else {
                            score -= 900
                        }
                    }
                }
            }
        }

        if (isSeries || season > 0) {
            if (candidateIsSeries) {
                score += 200
            } else {
                score -= 400
            }
            if (season > 0) {
                if (exactSeasonMatch) {
                    score += 400
                } else if (candidate.provider.contains("moviebox", ignoreCase = true) || candidate.id.startsWith("moviebox:", ignoreCase = true)) {
                    score += 250
                }
            }
        } else {
            if (!candidateIsSeries) {
                score += 200
            } else {
                score -= 400
            }
        }

        return score
    }

    const val MIN_MATCH_SCORE = 300

    fun findBestMatch(
        candidates: List<MediaItem>,
        targetTitle: String,
        targetYear: String? = null,
        season: Int = 0,
        isSeries: Boolean = false,
        targetTmdbId: Int? = null
    ): MediaItem? {
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) {
            val single = candidates.first()
            val sc = scoreCandidate(single, targetTitle, targetYear, season, isSeries, targetTmdbId)
            return if (sc >= MIN_MATCH_SCORE) single else null
        }

        val scored = candidates.map { candidate ->
            candidate to scoreCandidate(candidate, targetTitle, targetYear, season, isSeries, targetTmdbId)
        }

        val sorted = scored.sortedByDescending { it.second }
        val best = sorted.firstOrNull()

        return if (best != null && best.second >= MIN_MATCH_SCORE) {
            best.first
        } else {
            null
        }
    }
}
