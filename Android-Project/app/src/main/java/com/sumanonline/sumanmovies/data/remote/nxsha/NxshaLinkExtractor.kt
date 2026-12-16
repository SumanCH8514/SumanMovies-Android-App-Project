package com.sumanonline.sumanmovies.data.remote.nxsha

import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import org.json.JSONArray

object NxshaLinkExtractor {

    fun buildUrl(
        tmdbId: Int,
        mediaType: MediaType,
        season: Int = 1,
        episode: Int = 1
    ): String {
        val isSeries = mediaType == MediaType.SERIES ||
            mediaType == MediaType.ANIME ||
            mediaType == MediaType.DRAMA
        val baseUrl = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("Nxsha", "https://nxsha.space")
        return if (isSeries) {
            val s = if (season > 0) season else 1
            val e = if (episode > 0) episode else 1
            "$baseUrl/dl/tv/$tmdbId/$s/$e"
        } else {
            "$baseUrl/dl/movie/$tmdbId"
        }
    }

    val EXTRACTION_JS = """
        (function() {
            try {
                var anchors = Array.prototype.slice.call(document.querySelectorAll('a[href]'));
                var results = [];
                var seen = {};

                function getNonLinkText(el) {
                    if (!el) return '';
                    var clone = el.cloneNode(true);
                    var btns = clone.querySelectorAll('a, button, svg');
                    for (var b = 0; b < btns.length; b++) {
                        if (btns[b].parentNode) btns[b].parentNode.removeChild(btns[b]);
                    }
                    return (clone.innerText || clone.textContent || '').replace(/\s+/g, ' ').trim();
                }

                for (var i = 0; i < anchors.length; i++) {
                    var a = anchors[i];
                    var href = (a.getAttribute('href') || '').trim();
                    if (!href || href.indexOf('http') !== 0) continue;
                    var lower = href.toLowerCase();
                    if (lower.indexOf('nxsha.space') !== -1) continue;
                    if (lower.indexOf('t.me/') !== -1 || lower.indexOf('telegram.') !== -1) continue;
                    if (lower.indexOf('ko-fi.com') !== -1 || lower.indexOf('discord.') !== -1) continue;
                    if (lower.indexOf('twitter.com') !== -1 || lower.indexOf('x.com/') !== -1) continue;
                    if (lower.indexOf('facebook.com') !== -1 || lower.indexOf('instagram.com') !== -1) continue;
                    if (seen[href]) continue;

                    var label = '';
                    var curRow = a.parentElement;
                    for (var up = 0; up < 5 && curRow; up++) {
                        var linksInside = curRow.querySelectorAll('a[href]').length;
                        if (linksInside > 3 && label.length > 0) break;
                        var candidateText = getNonLinkText(curRow);
                        if (candidateText.length >= 3 && candidateText.toLowerCase().indexOf('security check') === -1) {
                            label = candidateText;
                            if (linksInside <= 2) break;
                        }
                        curRow = curRow.parentElement;
                    }

                    if (!label) {
                        label = (a.innerText || a.textContent || '').replace(/\s+/g, ' ').trim();
                    }
                    if (label.length > 160) {
                        label = label.substring(0, 160).trim();
                    }

                    var serverName = '';
                    var cur = a.parentElement;
                    for (var depth = 0; depth < 8 && cur; depth++) {
                        var header = cur.querySelector('h2, h3, h4, .server-name, .accordion-header, summary, [class*="header"], [class*="title"]');
                        if (header) {
                            var hText = (header.innerText || header.textContent || '').replace(/\s+/g, ' ').trim();
                            if (hText && hText.length < 60 && hText.toLowerCase().indexOf('security check') === -1) {
                                serverName = hText;
                                break;
                            }
                        }
                        cur = cur.parentElement;
                    }

                    seen[href] = true;
                    results.push({
                        server: serverName,
                        label: label,
                        url: href
                    });
                }

                return results;
            } catch (e) {
                return [];
            }
        })();
    """.trimIndent()

    fun parseExtractedLinks(rawEvalResult: String?): List<StreamSource> {
        if (rawEvalResult.isNullOrBlank()) return emptyList()
        var cleaned = rawEvalResult.trim()
        if (cleaned == "null" || cleaned == "undefined") return emptyList()

        if (cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
            cleaned = unescapeJsString(cleaned.substring(1, cleaned.length - 1))
        }
        if (!cleaned.startsWith("[")) return emptyList()

        val list = mutableListOf<StreamSource>()
        val seenUrls = mutableSetOf<String>()

        try {
            val array = JSONArray(cleaned)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val rawUrl = obj.optString("url", "").trim()
                if (rawUrl.isBlank()) continue

                val normalizedUrl = normalizeUrl(rawUrl) ?: continue
                if (!seenUrls.add(normalizedUrl)) continue

                val rawServer = cleanServerName(obj.optString("server", ""))
                val rawLabel = obj.optString("label", "").replace(Regex("""\s+"""), " ").trim()

                val quality = extractQuality(rawLabel, normalizedUrl)
                val fileSize = extractFileSize(rawLabel)
                val format = extractFormat(normalizedUrl, rawLabel)
                val isDirect = isDirectDownloadUrl(normalizedUrl)
                val mirrorName = identifyMirrorName(normalizedUrl, rawServer)
                val displayLabel = buildDisplayLabel(rawServer, rawLabel, quality, mirrorName)
                val qualityTag = extractQualityTag(rawLabel)

                list.add(
                    StreamSource(
                        url = normalizedUrl,
                        quality = quality,
                        format = format,
                        label = displayLabel,
                        title = displayLabel,
                        sizeFormatted = fileSize,
                        mirrorName = mirrorName,
                        sourceQualityTag = qualityTag,
                        provider = "nxsha",
                        isStreamable = true,
                        isLockerUrl = !isDirect
                    )
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return list.sortedByDescending { !it.isLockerUrl }
    }

    private fun normalizeUrl(url: String): String? {
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return null
        }

        val pdMatch = Regex("""^https?://pixeldrain\.(?:dev|com)/u/([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE).find(url)
        if (pdMatch != null) {
            return "https://pixeldrain.dev/api/file/${pdMatch.groupValues[1]}?download"
        }

        return url
    }

    private fun isDirectDownloadUrl(url: String): Boolean {
        val lower = url.lowercase()
        val pathWithoutQuery = lower.substringBefore("?")
        val isDirectHost = lower.contains("macdn.hakunaymatata.com") ||
            lower.contains("r2.cloudflarestorage.com") ||
            lower.contains(".r2.dev/") ||
            lower.contains("video-downloads.googleusercontent.com") ||
            lower.contains("pixeldrain.dev/api/file/") ||
            lower.contains("pixeldrain.com/api/file/") ||
            lower.contains("111477.xyz/")

        val isDirectExt = pathWithoutQuery.endsWith(".mp4") ||
            pathWithoutQuery.endsWith(".mkv") ||
            pathWithoutQuery.endsWith(".webm") ||
            pathWithoutQuery.endsWith(".avi") ||
            pathWithoutQuery.endsWith(".mov")

        return isDirectHost || isDirectExt
    }

    private fun unescapeJsString(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val next = s[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < s.length) {
                            val hex = s.substring(i + 2, i + 6)
                            val code = hex.toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                                continue
                            }
                        }
                        sb.append(c)
                        i++
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun cleanServerName(server: String): String {
        return server
            .replace(Regex("""\b(Auto|HD/SD/FHD|4K/FHD/HD/SD)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun extractQuality(label: String, url: String): String {
        return extractResolutionToken(label)
            ?: extractResolutionToken(url)
            ?: "1080p"
    }

    private fun extractResolutionToken(text: String): String? {
        val lower = text.lowercase()
        return when {
            Regex("""\b(?:2160p?|4k)\b""").containsMatchIn(lower) -> "4K"
            Regex("""\b(?:1080p?|fhd)\b""").containsMatchIn(lower) -> "1080p"
            Regex("""\b720p?\b""").containsMatchIn(lower) -> "720p"
            Regex("""\b480p?\b""").containsMatchIn(lower) -> "480p"
            Regex("""\b360p?\b""").containsMatchIn(lower) -> "360p"
            else -> null
        }
    }

    private fun extractFileSize(text: String): String? {
        val match = Regex("""\b(\d+(?:\.\d+)?\s*(?:GB|MB))\b""", RegexOption.IGNORE_CASE).find(text)
        return match?.groupValues?.get(1)?.uppercase()
    }

    private fun extractFormat(url: String, label: String): String {
        val lowerUrl = url.substringBefore("?").lowercase()
        val lowerLabel = label.lowercase()
        return when {
            lowerUrl.endsWith(".mkv") || lowerLabel.contains(".mkv") || lowerUrl.contains("r2.cloudflarestorage.com") -> "mkv"
            lowerUrl.endsWith(".mp4") || lowerLabel.contains(".mp4") || lowerUrl.contains("hakunaymatata") -> "mp4"
            else -> "mkv"
        }
    }

    private fun identifyMirrorName(url: String, serverName: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("r2.cloudflarestorage.com") || lower.contains(".r2.dev") -> "Cloudflare R2"
            lower.contains("googleusercontent.com") -> "Google CDN"
            lower.contains("pixeldrain") -> "Pixeldrain"
            lower.contains("hakunaymatata.com") -> "Mahalala CDN"
            lower.contains("111477.xyz") -> "MovOne CDN"
            lower.contains("hubcdn") -> "HubCDN"
            lower.contains("hubdrive") -> "HubDrive"
            lower.contains("hubcloud") -> "HubCloud"
            lower.contains("hblinks") -> "HBLinks"
            serverName.isNotBlank() -> serverName
            else -> "Nxsha Direct"
        }
    }

    private fun extractQualityTag(label: String): String? {
        val lower = label.lowercase()
        return when {
            lower.contains("imax") -> "IMAX"
            lower.contains("bluray") || lower.contains("blu-ray") -> "BluRay"
            lower.contains("hdr") -> "HDR10 / DV"
            lower.contains("web-dl") || lower.contains("webdl") -> "WEB-DL"
            lower.contains("hevc") || lower.contains("x265") -> "HEVC x265"
            else -> null
        }
    }

    private fun buildDisplayLabel(
        serverName: String,
        label: String,
        quality: String,
        mirrorName: String
    ): String {
        val cleanLabel = label
            .replace(Regex("""\bDownload\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return when {
            cleanLabel.isNotBlank() -> cleanLabel
            serverName.isNotBlank() -> "$serverName • $quality ($mirrorName)"
            else -> "$quality • $mirrorName"
        }
    }
}
