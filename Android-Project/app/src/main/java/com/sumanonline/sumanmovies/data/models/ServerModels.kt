package com.sumanonline.sumanmovies.data.models

enum class StreamingServer(
    val id: String,
    val displayName: String,
    val tag: String
) {
    PLAY4U("play4u", "Play4U", "1080p HLS"),
    MOVIEBOX("moviebox", "MovieBox", "Default"),
    HDHUB4U("hdhub4u", "HDHub4u", "1080p / 4K"),
    FOURKHDHUB("fourkhdhub", "4KHDHub", "4K / 1080p"),
    DRAMACHI("dramachi", "Dramachi", "Dramas & Series"),
    REANIME("reanime", "SumanAnime", "Anime HD"),
    XANIME("xanime", "Xanime", "1080p HLS"),
    GOOJAM("goojam", "GoojaM", "Wootly MP4"),
    KMDL("kmdl", "KMDL", "Cloud Drive"),
    ANIMEXIN("animexin", "AnimeXin", "Donghua & Anime"),
    HISTREAM("histream", "HiStream", "Direct MKV / HD"),
    NXSHA("nxsha", "Nxsha", "Direct DL"),
    XPRIMEHUB("xprimehub", "XPrimeHub", "18+ Direct"),
    JAPANJAV("japanjav", "Japan JAV", "18+ JAV"),
    KISSJAV("kissjav", "KoreaJAV", "18+ MP4"),
    XMELA("xmela", "Xmela", "18+ MP4"),
    KANTOTERO("kantotero", "Kantotero", "18+ HLS"),
    HENTAIMAMA("hentaimama", "HentaiMama", "18+ 1080p MP4"),
    MMSBUNNY("mmsbunny", "MMSBunny", "18+ MP4"),
    VEGAMOVIEZ("vegamoviez", "VegaMoviez", "Dual Audio / R2"),
    ALLMOVIESHUB("allmovieshub", "AllMoviesHub", "R2 / PixelDrain"),
    VEGAMOVIES9("vegamovies9", "VegaMovies9", "GDFlix / Direct"),
    MICROTV("microtv", "MicroTV", "Short Stories"),
    GOODSHORT("goodshort", "GoodShort", "Short Dramas HLS"),
    YOTURKISH("yoturkish", "YoTurkish", "HLS / MP4");

    companion object {
        fun fromId(id: String?): StreamingServer {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MOVIEBOX
        }

        fun getAvailableServers(isAnime: Boolean = false, hasReAnime: Boolean = false): List<StreamingServer> {
            return getAvailableServers(
                category = if (isAnime) ContentCategory.ANIME else ContentCategory.STANDARD,
                hasReAnime = hasReAnime
            )
        }

        fun getAvailableServers(category: ContentCategory, hasReAnime: Boolean = false): List<StreamingServer> {
            return when (category) {
                ContentCategory.ANIME -> listOf(
                    REANIME,
                    XANIME,
                    MOVIEBOX,
                    ANIMEXIN,
                    PLAY4U,
                    HDHUB4U,
                    FOURKHDHUB,
                    HISTREAM,
                    VEGAMOVIEZ,
                    ALLMOVIESHUB,
                    DRAMACHI
                )
                ContentCategory.K_DRAMA -> {
                    val base = listOf(
                        PLAY4U,
                        KMDL,
                        MOVIEBOX,
                        DRAMACHI,
                        HISTREAM,
                        GOOJAM,
                        VEGAMOVIEZ,
                        ALLMOVIESHUB,
                        HDHUB4U,
                        FOURKHDHUB,
                        YOTURKISH
                    )
                    if (hasReAnime) base + REANIME else base
                }
                ContentCategory.STANDARD -> {
                    val base = listOf(
                        PLAY4U,
                        MOVIEBOX,
                        GOOJAM,
                        HISTREAM,
                        VEGAMOVIEZ,
                        ALLMOVIESHUB,
                        HDHUB4U,
                        FOURKHDHUB,
                        DRAMACHI,
                        YOTURKISH
                    )
                    if (hasReAnime) base + REANIME else base
                }
            }
        }
    }
}

enum class ContentCategory {
    STANDARD,
    ANIME,
    K_DRAMA
}

fun isKDramaCandidate(
    title: String,
    mediaType: MediaType? = null,
    genres: List<String>? = null,
    id: String? = null,
    originalLanguage: String? = null,
    originCountry: List<String> = emptyList()
): Boolean {
    if (isAnimeCandidate(title, mediaType, genres, id)) return false
    if (originalLanguage?.equals("ko", ignoreCase = true) == true) return true
    if (originCountry.any { it.equals("KR", ignoreCase = true) }) return true
    if (id?.startsWith("dramachi:", ignoreCase = true) == true || id?.startsWith("kmdl:", ignoreCase = true) == true) return true
    if (genres?.any { it.contains("k-drama", ignoreCase = true) || it.contains("kdrama", ignoreCase = true) || it.contains("korean", ignoreCase = true) } == true) return true
    val lower = title.lowercase().trim()
    return lower.contains("k-drama") || lower.contains("kdrama")
}

fun resolveContentCategory(
    title: String,
    mediaType: MediaType? = null,
    genres: List<String>? = null,
    id: String? = null,
    originalLanguage: String? = null,
    originCountry: List<String> = emptyList()
): ContentCategory {
    if (isAnimeCandidate(title, mediaType, genres, id)) return ContentCategory.ANIME
    if (isKDramaCandidate(title, mediaType, genres, id, originalLanguage, originCountry)) return ContentCategory.K_DRAMA
    return ContentCategory.STANDARD
}

fun resolvePlayerContentCategory(
    title: String,
    mediaType: MediaType?,
    mediaId: String,
    selectedServer: StreamingServer,
    drawerSelectedServer: StreamingServer? = null,
    serverStreamsMap: Map<StreamingServer, List<StreamSource>> = emptyMap()
): ContentCategory {
    val animeServers = setOf(StreamingServer.REANIME, StreamingServer.XANIME, StreamingServer.ANIMEXIN)
    val hasAnimeStreams = serverStreamsMap.any { (srv, list) -> srv in animeServers && list.isNotEmpty() }
    val isAnime = mediaType == MediaType.ANIME ||
        selectedServer in animeServers ||
        drawerSelectedServer in animeServers ||
        hasAnimeStreams ||
        mediaId.startsWith("reanime:", ignoreCase = true) ||
        mediaId.startsWith("xanime:", ignoreCase = true) ||
        mediaId.startsWith("animexin:", ignoreCase = true) ||
        isAnimeCandidate(title, mediaType, null, mediaId)
    if (isAnime) return ContentCategory.ANIME
    val isKDrama = mediaType == MediaType.DRAMA ||
        selectedServer == StreamingServer.KMDL ||
        selectedServer == StreamingServer.DRAMACHI ||
        drawerSelectedServer == StreamingServer.KMDL ||
        drawerSelectedServer == StreamingServer.DRAMACHI ||
        isKDramaCandidate(title, mediaType, null, mediaId)
    return if (isKDrama) ContentCategory.K_DRAMA else ContentCategory.STANDARD
}

fun isAnimeCandidate(
    title: String,
    mediaType: MediaType? = null,
    genres: List<String>? = null,
    id: String? = null
): Boolean {
    if (mediaType == MediaType.ANIME) return true
    if (id?.startsWith("reanime:", ignoreCase = true) == true) return true
    if (id?.startsWith("xanime:", ignoreCase = true) == true) return true
    if (id?.startsWith("animexin:", ignoreCase = true) == true) return true
    if (id?.startsWith("anilist:", ignoreCase = true) == true) return true
    if (genres?.any { it.contains("anime", ignoreCase = true) || it.contains("animation", ignoreCase = true) } == true) return true
    val lower = title.lowercase().trim()
    val commonAnime = listOf(
        "overgeared", "pokemon", "pokémon", "pocket monster", "naruto", "one piece", "bleach", "dragon ball",
        "attack on titan", "shingeki", "demon slayer", "kimetsu", "jujutsu", "my hero academia",
        "boku no hero", "solo leveling", "hunter x hunter", "death note", "fullmetal alchemist",
        "chainsaw man", "tokyo ghoul", "sword art online", "black clover", "haikyuu", "dr. stone",
        "vinland saga", "fairy tail", "gintama", "boruto", "spy x family", "overlord", "fate/",
        "mob psycho", "code geass", "steins;gate", "neon genesis evangelion", "death parade",
        "blue lock", "kaiju no. 8", "frieren", "dandadan", "mashle", "wind breaker", "hell's paradise",
        "classroom of the elite", "tokyo revengers", "shield hero", "re:zero", "konosuba"
    )
    return commonAnime.any { lower.contains(it) }
}

enum class ServerAvailability {
    CHECKING,
    AVAILABLE,
    NOT_FOUND,
    CONTENT_UNAVAILABLE,
    OFFLINE
}

fun ServerAvailability?.sortPriority(): Int = when (this) {
    ServerAvailability.AVAILABLE -> 0
    ServerAvailability.CHECKING -> 1
    ServerAvailability.CONTENT_UNAVAILABLE -> 2
    ServerAvailability.NOT_FOUND -> 3
    ServerAvailability.OFFLINE -> 4
    null -> 5
}

fun List<StreamingServer>.sortedByAvailability(
    serverStates: Map<StreamingServer, ServerState>
): List<StreamingServer> = this
    .withIndex()
    .sortedWith(
        compareBy<IndexedValue<StreamingServer>>(
            { serverStates[it.value]?.status.sortPriority() },
            { it.index }
        )
    )
    .map { it.value }

fun List<StreamingServer>.preferredAvailableServer(
    serverStates: Map<StreamingServer, ServerState>
): StreamingServer? {
    val available = filter { serverStates[it]?.status == ServerAvailability.AVAILABLE }
    return available.firstOrNull { srv ->
        serverStates[srv]?.streams?.any { it.sourceQualityTag != "Preview" } == true
    } ?: available.firstOrNull()
}

data class ServerState(
    val server: StreamingServer,
    val status: ServerAvailability = ServerAvailability.CHECKING,
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val bestQuality: String? = null,
    val errorMessage: String? = null
)

class ProviderProbeTracker {
    private val lock = Any()
    private var anySearchReachable = false
    private var anyStreamFetchAttempted = false
    private var anyStreamFetchSucceeded = false
    private var matchedContent = false
    private var rawStreamsDiscovered = 0
    private var lastSearchFailureReason: String? = null
    private var lastStreamFailureReason: String? = null
    private var sawTimeout = false

    fun recordSearchResponse(code: Int, bodyPreview: String? = null, host: String? = null) {
        recordResponse(isStream = false, code = code, bodyPreview = bodyPreview, host = host)
    }

    fun recordStreamResponse(code: Int, bodyPreview: String? = null, host: String? = null) {
        synchronized(lock) {
            anyStreamFetchAttempted = true
        }
        recordResponse(isStream = true, code = code, bodyPreview = bodyPreview, host = host)
    }

    fun recordSearchException(e: Throwable) {
        recordException(isStream = false, e = e)
    }

    fun recordStreamException(e: Throwable) {
        synchronized(lock) {
            anyStreamFetchAttempted = true
        }
        recordException(isStream = true, e = e)
    }

    fun markContentMatched() {
        synchronized(lock) {
            matchedContent = true
            anySearchReachable = true
        }
    }

    fun recordRawStreamsFound(count: Int) {
        synchronized(lock) {
            rawStreamsDiscovered += count
            if (count > 0) {
                anyStreamFetchAttempted = true
                anyStreamFetchSucceeded = true
                matchedContent = true
                anySearchReachable = true
            }
        }
    }

    private fun recordResponse(isStream: Boolean, code: Int, bodyPreview: String?, host: String?) {
        synchronized(lock) {
            val preview = bodyPreview?.take(1500)?.lowercase().orEmpty()
            val isAntiBotBlock = code in 200..299 && (
                preview.contains("just a moment...") ||
                    preview.contains("cf-browser-verification") ||
                    preview.contains("attention required! | cloudflare") ||
                    preview.contains("enable javascript and cookies to continue") ||
                    preview.contains("checking your browser before accessing")
                )
            if (code in 200..299 && !isAntiBotBlock) {
                if (isStream) {
                    anyStreamFetchSucceeded = true
                } else {
                    anySearchReachable = true
                }
            } else if (code == 404) {
                if (isStream) {
                    if (!isAntiBotBlock) anyStreamFetchSucceeded = true
                } else {
                    anySearchReachable = true
                }
            } else {
                val msg = when {
                    isAntiBotBlock -> "Blocked by anti-bot protection${host?.let { " ($it)" } ?: ""}"
                    code == 403 -> "Access blocked (HTTP 403)"
                    code == 429 -> "Rate limited (HTTP 429)"
                    code in 500..599 -> "Provider server error (HTTP $code)"
                    else -> "HTTP error $code"
                }
                if (isStream) {
                    if (lastStreamFailureReason == null) lastStreamFailureReason = msg
                } else {
                    if (lastSearchFailureReason == null) lastSearchFailureReason = msg
                }
            }
        }
    }

    private fun recordException(isStream: Boolean, e: Throwable) {
        if (e is kotlinx.coroutines.CancellationException) return
        synchronized(lock) {
            val msgLower = e.message?.lowercase().orEmpty()
            val isTimeout = e is java.net.SocketTimeoutException ||
                e is java.io.InterruptedIOException ||
                msgLower.contains("timed out") ||
                msgLower.contains("timeout")
            if (isTimeout) sawTimeout = true

            val reason = when {
                e is java.net.UnknownHostException -> "Provider domain cannot be reached"
                e is java.net.ConnectException || e is java.net.NoRouteToHostException -> "Cannot connect to provider"
                e is javax.net.ssl.SSLException -> "Secure connection (SSL) failed"
                isTimeout -> "Connection timed out"
                e.message?.contains("403") == true -> "Access blocked (HTTP 403)"
                else -> e.message?.takeIf { it.isNotBlank() } ?: "Network connection error"
            }

            if (isStream) {
                if (lastStreamFailureReason == null) lastStreamFailureReason = reason
            } else {
                if (lastSearchFailureReason == null) lastSearchFailureReason = reason
            }
        }
    }

    fun hasAnyReachableSearch(): Boolean = synchronized(lock) { anySearchReachable }
    fun hasMatchedContent(): Boolean = synchronized(lock) { matchedContent }
    fun hasStreamFetchAttempted(): Boolean = synchronized(lock) { anyStreamFetchAttempted }
    fun hasStreamFetchSucceeded(): Boolean = synchronized(lock) { anyStreamFetchSucceeded }
    fun getRawStreamsCount(): Int = synchronized(lock) { rawStreamsDiscovered }
    fun getBestFailureReason(serverName: String): String = synchronized(lock) {
        lastStreamFailureReason ?: lastSearchFailureReason ?: "$serverName cannot be reached"
    }
}

data class AnimeXinGenre(
    val name: String,
    val path: String
)

data class MovieBoxGenre(
    val name: String,
    val key: String,
    val isAdult: Boolean = false
)

data class ReAnimeGenre(
    val name: String,
    val key: String
)
