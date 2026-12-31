package com.sumanonline.sumanmovies.data.repository

import com.sumanonline.sumanmovies.data.remote.allmovieshub.AllMoviesHubClient
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.models.deduplicateStreams
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinMobileClient
import com.sumanonline.sumanmovies.data.remote.backend.BackendRepository
import com.sumanonline.sumanmovies.data.remote.dramachi.DramachiMobileClient
import com.sumanonline.sumanmovies.data.remote.fourkhdhub.FourKHdHubMobileClient
import com.sumanonline.sumanmovies.data.remote.hdhub4u.HDHub4uMobileClient
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamMobileClient
import com.sumanonline.sumanmovies.data.remote.kmdl.KMDLMobileClient
import com.sumanonline.sumanmovies.data.remote.megaplay.MegaPlayAnikotoClient
import com.sumanonline.sumanmovies.data.remote.microtv.MicroTvMobileClient
import com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortMobileClient
import com.sumanonline.sumanmovies.data.remote.moviebox.MovieBoxMobileClient
import com.sumanonline.sumanmovies.data.remote.play4u.Play4UMobileClient
import com.sumanonline.sumanmovies.data.remote.reanime.ReAnimeMobileClient
import com.sumanonline.sumanmovies.data.remote.vegamovies9.VegaMovies9Client
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishMobileClient
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMMobileClient
import com.sumanonline.sumanmovies.data.remote.xanime.XanimeMobileClient
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaMobileClient
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyMobileClient
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroMobileClient
import com.sumanonline.sumanmovies.data.remote.xmela.XmelaMobileClient
import com.sumanonline.sumanmovies.data.remote.xprimehub.XPrimeHubMobileClient
import com.sumanonline.sumanmovies.util.MediaMatcher
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class PlaybackResolver(
    private val backendRepo: BackendRepository,
    private val movieBoxClient: MovieBoxMobileClient,
    private val fourKHdHubClient: FourKHdHubMobileClient = FourKHdHubMobileClient(),
    private val hdHub4uClient: HDHub4uMobileClient = HDHub4uMobileClient(),
    private val microTvClient: MicroTvMobileClient = MicroTvMobileClient(),
    private val goodShortClient: GoodShortMobileClient = GoodShortMobileClient(),
    private val yoTurkishClient: YoTurkishMobileClient = YoTurkishMobileClient(),
    private val play4UClient: Play4UMobileClient = Play4UMobileClient(),
    private val reAnimeClient: ReAnimeMobileClient = ReAnimeMobileClient(),
    private val kmdlClient: KMDLMobileClient = KMDLMobileClient(),

    private val animeXinClient: AnimeXinMobileClient = AnimeXinMobileClient(),
    private val hiStreamClient: HiStreamMobileClient = HiStreamMobileClient(),
    private val vegaMoviezClient: com.sumanonline.sumanmovies.data.remote.vegamoviez.VegaMoviezMobileClient = com.sumanonline.sumanmovies.data.remote.vegamoviez.VegaMoviezMobileClient()
) {
    private val dramachiClient = DramachiMobileClient()
    private val megaPlayClient = MegaPlayAnikotoClient()
    private val goojamClient = GoojaMMobileClient()
    private val xanimeClient = XanimeMobileClient()
    private val xmelaClient = XmelaMobileClient()
    private val kantoteroClient = KantoteroMobileClient()
    private val hentaiMamaClient = HentaiMamaMobileClient()
    private val mmsBunnyClient = MMSBunnyMobileClient()
    private val xPrimeHubClient = XPrimeHubMobileClient()
    private val japanJavClient = com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavMobileClient()
    private val kissJavClient = com.sumanonline.sumanmovies.data.remote.kissjav.KissJavMobileClient()
    private val serverCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, ServerState>>()
    private fun cacheTtlMs(server: StreamingServer) =
        if (server == StreamingServer.ALLMOVIESHUB) 2 * 60 * 1000L else 15 * 60 * 1000L

    fun getCachedServer(
        server: StreamingServer,
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null
    ): ServerState? {
        val cleanTitle = MediaMatcher.normalizeForMatching(title)
        val key = "${server.name}:$cleanTitle:$season:$episode:${providerId ?: ""}:${releaseYear ?: ""}"
        val entry = serverCache["$key:"] ?: return null
        if (System.currentTimeMillis() - entry.first < cacheTtlMs(server) && entry.second.status == ServerAvailability.AVAILABLE) {
            return entry.second
        }
        return null
    }

    suspend fun resolveServer(
        server: StreamingServer,
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null,
        forceRefresh: Boolean = false,
        absoluteEpisode: Int? = null
    ): ServerState = withContext(Dispatchers.IO) {
        val cleanTitle = MediaMatcher.normalizeForMatching(title)
        val searchTitle = MediaMatcher.toAsciiSearchTitle(title).ifBlank { title }
        val key = "${server.name}:$cleanTitle:$season:$episode:${providerId ?: ""}:${releaseYear ?: ""}:${absoluteEpisode ?: ""}"
        if (!forceRefresh) {
            val cached = serverCache[key]
            if (cached != null && System.currentTimeMillis() - cached.first < cacheTtlMs(server) && cached.second.status == ServerAvailability.AVAILABLE) {
                return@withContext cached.second
            }
        }

        val tracker = ProviderProbeTracker()
        try {
            val serverTimeoutMs = when (server) {
                StreamingServer.GOOJAM -> 45000L
                StreamingServer.MOVIEBOX,
                StreamingServer.ANIMEXIN,
                StreamingServer.XANIME,
                StreamingServer.KMDL,
                StreamingServer.HISTREAM,
                StreamingServer.XPRIMEHUB,
                StreamingServer.JAPANJAV,
                StreamingServer.KISSJAV,
                StreamingServer.XMELA,
                StreamingServer.KANTOTERO,
                StreamingServer.HENTAIMAMA,
                StreamingServer.MMSBUNNY,
                StreamingServer.REANIME,
                StreamingServer.VEGAMOVIEZ,
                StreamingServer.ALLMOVIESHUB,
                StreamingServer.VEGAMOVIES9,
                StreamingServer.MICROTV,
                StreamingServer.GOODSHORT,
                StreamingServer.YOTURKISH -> 30000L
                else -> 15000L
            }
            val state = kotlinx.coroutines.withTimeoutOrNull(serverTimeoutMs) {
                val (rawStreams, subtitles) = when (server) {
                    StreamingServer.MOVIEBOX -> resolveMovieBox(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.FOURKHDHUB -> resolveFourKHdHub(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.HDHUB4U -> resolveHDHub4u(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.PLAY4U -> resolvePlay4U(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.DRAMACHI -> resolveDramachi(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.REANIME -> resolveReAnime(searchTitle, season, episode, providerId, releaseYear, absoluteEpisode, tracker)
                    StreamingServer.KMDL -> resolveKMDL(searchTitle, season, episode, providerId, releaseYear, tracker)

                    StreamingServer.ANIMEXIN -> resolveAnimeXin(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.XANIME -> xanimeClient.getStreamsAndSubtitles(
                        idOrUrl = providerId.orEmpty(),
                        episodeNumber = if (episode > 0) episode else 1,
                        titleHint = searchTitle,
                        probeTracker = tracker
                    )
                    StreamingServer.GOOJAM -> goojamClient.getStreams(
                        idOrUrl = providerId,
                        season = season,
                        episode = episode,
                        titleHint = searchTitle,
                        probeTracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.HISTREAM -> resolveHiStream(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.NXSHA -> emptyList<StreamSource>() to emptyList<SubtitleTrack>()
                    StreamingServer.XPRIMEHUB -> resolveXPrimeHub(providerId, tracker)
                    StreamingServer.JAPANJAV -> resolveJapanJav(providerId, tracker)
                    StreamingServer.KISSJAV -> resolveKissJav(providerId, tracker)
                    StreamingServer.XMELA -> xmelaClient.getStreams(
                        idOrUrl = providerId.orEmpty(),
                        probeTracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.KANTOTERO -> kantoteroClient.getStreams(
                        idOrUrl = providerId.orEmpty(),
                        probeTracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.HENTAIMAMA -> hentaiMamaClient.getStreams(
                        idOrUrl = providerId.orEmpty(),
                        episodeNumber = if (episode > 0) episode else 1,
                        probeTracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.MMSBUNNY -> mmsBunnyClient.getStreams(
                        idOrUrl = providerId.orEmpty(),
                        probeTracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.VEGAMOVIEZ -> resolveVegaMoviez(searchTitle, season, episode, providerId, releaseYear, tracker)
                    StreamingServer.ALLMOVIESHUB -> AllMoviesHubClient.resolve(
                        providerId.orEmpty(), searchTitle, releaseYear, season, episode, tracker, forceRefresh
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.VEGAMOVIES9 -> VegaMovies9Client.resolveStreamsForItem(
                        itemId = providerId.orEmpty(),
                        title = searchTitle,
                        episode = if (episode > 0) episode else 1,
                        tracker = tracker
                    ) to emptyList<SubtitleTrack>()
                    StreamingServer.MICROTV -> resolveMicroTv(providerId, tracker)
                    StreamingServer.GOODSHORT -> resolveGoodShort(providerId, episode, tracker)
                    StreamingServer.YOTURKISH -> resolveYoTurkish(searchTitle, episode, providerId, tracker)
                }

                val preFiltered = rawStreams.filter { validateStreamSource(it) }.deduplicateStreams()
                val validStreams = filterValidPixelDrainStreams(preFiltered)

                when {
                    validStreams.isNotEmpty() -> {
                        val best = determineBestQuality(validStreams)
                        ServerState(
                            server = server,
                            status = ServerAvailability.AVAILABLE,
                            streams = validStreams,
                            subtitles = subtitles,
                            bestQuality = best
                        )
                    }
                    tracker.hasMatchedContent() -> {
                        if (tracker.hasStreamFetchAttempted() && !tracker.hasStreamFetchSucceeded()) {
                            ServerState(
                                server = server,
                                status = ServerAvailability.OFFLINE,
                                streams = emptyList(),
                                subtitles = emptyList(),
                                errorMessage = tracker.getBestFailureReason(server.displayName)
                            )
                        } else {
                            ServerState(
                                server = server,
                                status = ServerAvailability.CONTENT_UNAVAILABLE,
                                streams = emptyList(),
                                subtitles = emptyList(),
                                errorMessage = "No playable streams available on ${server.displayName}"
                            )
                        }
                    }
                    tracker.hasAnyReachableSearch() -> {
                        ServerState(
                            server = server,
                            status = ServerAvailability.NOT_FOUND,
                            streams = emptyList(),
                            subtitles = emptyList(),
                            errorMessage = "\"$title\" was not found on ${server.displayName}"
                        )
                    }
                    else -> {
                        ServerState(
                            server = server,
                            status = ServerAvailability.OFFLINE,
                            streams = emptyList(),
                            subtitles = emptyList(),
                            errorMessage = tracker.getBestFailureReason(server.displayName)
                        )
                    }
                }
            } ?: ServerState(
                server = server,
                status = ServerAvailability.OFFLINE,
                streams = emptyList(),
                subtitles = emptyList(),
                errorMessage = "${server.displayName} timed out (cannot be reached)"
            )

            if (state.status == ServerAvailability.AVAILABLE) {
                serverCache[key] = Pair(System.currentTimeMillis(), state)
            }
            state
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ServerState(
                server = server,
                status = ServerAvailability.OFFLINE,
                streams = emptyList(),
                subtitles = emptyList(),
                errorMessage = e.message ?: "Connection error to ${server.displayName}"
            )
        }
    }

    private suspend fun resolveMovieBox(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = coroutineScope {
        if (providerId?.startsWith("moviebox:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.removePrefix("moviebox:").substringBefore(":").trim()
            val (directStreams, directSubs) = try {
                movieBoxClient.resolveStreams(cleanId, season, episode, tracker)
            } catch (e: Exception) {
                tracker.recordStreamException(e)
                Pair(emptyList(), emptyList())
            }
            if (directStreams.isNotEmpty()) {
                return@coroutineScope Pair(directStreams, directSubs)
            }
            val backendJob = try {
                kotlinx.coroutines.withTimeoutOrNull(2500L) {
                    backendRepo.getStreams("moviebox", cleanId, season, episode)
                }
            } catch (_: Exception) { null }
            val backendStreams = backendJob?.first ?: emptyList()
            val backendSubs = backendJob?.second ?: emptyList()
            if (backendStreams.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendStreams.size)
                return@coroutineScope Pair(backendStreams, backendSubs)
            }
            return@coroutineScope Pair(emptyList(), emptyList())
        }

        val queries = MediaMatcher.buildSearchQueries(title)

        val localSearchDeferred = async {
            val list = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
            for (q in queries) {
                val results = try {
                    movieBoxClient.search(q, probeTracker = tracker, includeAdult = true)
                } catch (e: Exception) {
                    tracker.recordSearchException(e)
                    emptyList()
                }
                if (results.isNotEmpty()) {
                    list.addAll(results)
                    break
                }
            }
            list
        }

        val backendSearchDeferred = async {
            val list = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
            for (q in queries) {
                val results = try {
                    kotlinx.coroutines.withTimeoutOrNull(1500L) {
                        backendRepo.search(q, "moviebox")
                    }
                } catch (_: Exception) { null }
                if (!results.isNullOrEmpty()) {
                    list.addAll(results)
                    break
                }
            }
            list
        }

        val localMatches = localSearchDeferred.await()
        val backendSearch = backendSearchDeferred.await()

        val allCandidates = (localMatches + backendSearch).distinctBy { it.id }
        val scoredCandidates = allCandidates.map { cand ->
            cand to MediaMatcher.scoreCandidate(
                cand,
                targetTitle = title,
                targetYear = releaseYear,
                season = season,
                isSeries = season > 0
            )
        }
        .filter { it.second >= MediaMatcher.MIN_MATCH_SCORE }
        .sortedByDescending { it.second }

        val candidatesToTry = scoredCandidates.map {
            it.first.id.removePrefix("moviebox:").substringBefore(":").trim()
        }.distinct().take(4)

        if (candidatesToTry.isNotEmpty()) {
            tracker.markContentMatched()
        }

        for (cid in candidatesToTry) {
            val (directStreams, directSubs) = try {
                movieBoxClient.resolveStreams(cid, season, episode, tracker)
            } catch (e: Exception) {
                tracker.recordStreamException(e)
                Pair(emptyList(), emptyList())
            }

            if (directStreams.isNotEmpty()) {
                return@coroutineScope Pair(directStreams, directSubs)
            }

            val backendJob = try {
                kotlinx.coroutines.withTimeoutOrNull(2000L) {
                    backendRepo.getStreams("moviebox", cid, season, episode)
                }
            } catch (_: Exception) { null }
            val backendStreams = backendJob?.first ?: emptyList()
            val backendSubs = backendJob?.second ?: emptyList()
            if (backendStreams.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendStreams.size)
                return@coroutineScope Pair(backendStreams, backendSubs)
            }
        }

        Pair(emptyList(), emptyList())
    }

    private suspend fun resolveFourKHdHub(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        if (providerId?.startsWith("fourkhdhub:") == true || providerId?.startsWith("4khdhub:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.substringAfter(":")
            val directStreams = fourKHdHubClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("fourkhdhub", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        val queries = MediaMatcher.buildSearchQueries(title)
        val localResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val queryText = if (season > 0) "$q Season $season" else q
            val results = fourKHdHubClient.search(queryText, tracker).ifEmpty { fourKHdHubClient.search(q, tracker) }
            if (results.isNotEmpty()) {
                localResults.addAll(results)
                break
            }
        }

        val localMatch = MediaMatcher.findBestMatch(
            localResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (localMatch != null) {
            tracker.markContentMatched()
            val cleanId = localMatch.id.substringAfter(":")
            val directStreams = fourKHdHubClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
        }

        val backendResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val queryText = if (season > 0) "$q Season $season" else q
            val results = backendRepo.search(queryText, "fourkhdhub").ifEmpty { backendRepo.search(q, "fourkhdhub") }
            if (results.isNotEmpty()) {
                backendResults.addAll(results)
                break
            }
        }

        val match = MediaMatcher.findBestMatch(
            backendResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (match != null) {
            tracker.markContentMatched()
            val cleanId = match.id.substringAfter(":")
            val directStreams = fourKHdHubClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("fourkhdhub", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        return Pair(emptyList(), emptyList())
    }

    private suspend fun resolveHDHub4u(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        if (providerId?.startsWith("hdhub4u:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.substringAfter(":")
            val directStreams = hdHub4uClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("hdhub4u", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        val queries = MediaMatcher.buildSearchQueries(title)
        val localResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val queryText = if (season > 0) "$q Season $season" else q
            val results = hdHub4uClient.search(queryText, tracker).ifEmpty { hdHub4uClient.search(q, tracker) }
            if (results.isNotEmpty()) {
                localResults.addAll(results)
                break
            }
        }

        val localMatch = MediaMatcher.findBestMatch(
            localResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (localMatch != null) {
            tracker.markContentMatched()
            val cleanId = localMatch.id.substringAfter(":")
            val directStreams = hdHub4uClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
        }

        val backendResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val queryText = if (season > 0) "$q Season $season" else q
            val results = backendRepo.search(queryText, "hdhub4u").ifEmpty { backendRepo.search(q, "hdhub4u") }
            if (results.isNotEmpty()) {
                backendResults.addAll(results)
                break
            }
        }

        val match = MediaMatcher.findBestMatch(
            backendResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (match != null) {
            tracker.markContentMatched()
            val cleanId = match.id.substringAfter(":")
            val directStreams = hdHub4uClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("hdhub4u", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        return Pair(emptyList(), emptyList())
    }

    private suspend fun resolvePlay4U(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val targetTmdbId = providerId?.removePrefix("tmdb:")?.trim()?.toIntOrNull()
        if (providerId?.startsWith("play4u:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.removePrefix("play4u:")
            val directStreams = play4UClient.resolveStreams(cleanId, season, episode, title, releaseYear, tracker, targetTmdbId)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("play4u", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        val queries = MediaMatcher.buildSearchQueries(title)
        val localResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val results = play4UClient.search(q, probeTracker = tracker)
            if (results.isNotEmpty()) {
                localResults.addAll(results)
                break
            }
        }

        val localMatch = MediaMatcher.findBestMatch(
            localResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0,
            targetTmdbId = targetTmdbId
        )

        if (localMatch != null) {
            tracker.markContentMatched()
            val cleanId = localMatch.id.removePrefix("play4u:")
            val directStreams = play4UClient.resolveStreams(cleanId, season, episode, title, releaseYear, tracker, targetTmdbId)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
        }

        if (tracker.hasAnyReachableSearch()) {
            return Pair(emptyList(), emptyList())
        }

        val backendResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val results = backendRepo.search(q, "play4u")
            if (results.isNotEmpty()) {
                backendResults.addAll(results)
                break
            }
        }

        val match = MediaMatcher.findBestMatch(
            backendResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0,
            targetTmdbId = targetTmdbId
        )

        if (match != null) {
            tracker.markContentMatched()
            val cleanId = match.id.removePrefix("play4u:")
            val directStreams = play4UClient.resolveStreams(cleanId, season, episode, title, releaseYear, tracker, targetTmdbId)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("play4u", cleanId, season, episode)
            if (backendRes.first.isNotEmpty()) {
                tracker.recordRawStreamsFound(backendRes.first.size)
            }
            return backendRes
        }

        return Pair(emptyList(), emptyList())
    }

    private fun filterDramachiStreamsForEpisode(
        streams: List<StreamSource>,
        season: Int,
        episode: Int
    ): List<StreamSource> {
        if (season <= 0 || episode <= 0) return streams
        val seRegex = Regex("""(?i)S0*(\d+)\s*E0*(\d+)(?!\d)""")
        return streams.filter { stream ->
            val candidate = stream.title?.takeIf { it.isNotBlank() }
                ?: stream.label.takeIf { it.isNotBlank() }
                ?: stream.url
            val match = seRegex.find(candidate) ?: return@filter true
            val parsedSeason = match.groupValues[1].toIntOrNull()
            val parsedEpisode = match.groupValues[2].toIntOrNull()
            parsedSeason == season && parsedEpisode == episode
        }
    }

    private suspend fun resolveDramachi(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        if (providerId?.startsWith("dramachi:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.removePrefix("dramachi:").trim()
            val directStreams = dramachiClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty() || tracker.hasStreamFetchSucceeded()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("dramachi", cleanId, season, episode, tracker)
            val validated = filterDramachiStreamsForEpisode(backendRes.first, season, episode)
            if (validated.isNotEmpty()) {
                tracker.recordRawStreamsFound(validated.size)
            }
            return Pair(validated, backendRes.second)
        }

        val queries = MediaMatcher.buildSearchQueries(title)
        val localResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val results = dramachiClient.search(q, tracker)
            if (results.isNotEmpty()) {
                localResults.addAll(results)
                break
            }
        }

        val localMatch = MediaMatcher.findBestMatch(
            localResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (localMatch != null) {
            tracker.markContentMatched()
            val cleanId = localMatch.id.removePrefix("dramachi:").trim()
            val directStreams = dramachiClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty() || tracker.hasStreamFetchSucceeded()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("dramachi", cleanId, season, episode, tracker)
            val validated = filterDramachiStreamsForEpisode(backendRes.first, season, episode)
            if (validated.isNotEmpty()) {
                tracker.recordRawStreamsFound(validated.size)
            }
            return Pair(validated, backendRes.second)
        }

        if (tracker.hasAnyReachableSearch()) {
            return Pair(emptyList(), emptyList())
        }

        val backendResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val results = backendRepo.search(q, "dramachi", tracker)
            if (results.isNotEmpty()) {
                backendResults.addAll(results)
                break
            }
        }

        val match = MediaMatcher.findBestMatch(
            backendResults,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = season > 0
        )

        if (match != null) {
            tracker.markContentMatched()
            val cleanId = match.id.removePrefix("dramachi:").trim()
            val directStreams = dramachiClient.resolveStreams(cleanId, season, episode, tracker)
            if (directStreams.first.isNotEmpty() || tracker.hasStreamFetchSucceeded()) {
                return directStreams
            }
            val backendRes = backendRepo.getStreams("dramachi", cleanId, season, episode, tracker)
            val validated = filterDramachiStreamsForEpisode(backendRes.first, season, episode)
            if (validated.isNotEmpty()) {
                tracker.recordRawStreamsFound(validated.size)
            }
            return Pair(validated, backendRes.second)
        }

        return Pair(emptyList(), emptyList())
    }

    private suspend fun resolveReAnime(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        absoluteEpisode: Int? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val isMovie = (season == 0)
        if (providerId?.startsWith("reanime:") == true) {
            tracker.markContentMatched()
            val cleanId = providerId.removePrefix("reanime:").trim()
            val directStreams = reAnimeClient.resolveStreams(cleanId, season, episode, title, releaseYear, absoluteEpisode, isMovie, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
        }

        val decomposed = java.text.Normalizer.normalize(title, java.text.Normalizer.Form.NFD)
        val stripped = Regex("\\p{InCombiningDiacriticalMarks}+").replace(decomposed, "")
        val cleanAnimeTitle = stripped
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .trim()

        val resolvedAniListId = if (absoluteEpisode != null && absoluteEpisode > 0) {
            reAnimeClient.resolveAniListId(cleanAnimeTitle, releaseYear, 1, isMovie, tracker)?.toString()
        } else {
            reAnimeClient.resolveAniListId(cleanAnimeTitle, releaseYear, season, isMovie, tracker)?.toString()
                ?: reAnimeClient.resolveAniListId(cleanAnimeTitle, releaseYear, 1, isMovie, tracker)?.toString()
        }

        if (!resolvedAniListId.isNullOrBlank()) {
            tracker.markContentMatched()
            val aniStreams = reAnimeClient.resolveStreams(resolvedAniListId, season, episode, cleanAnimeTitle, releaseYear, absoluteEpisode, isMovie, tracker)
            if (aniStreams.first.isNotEmpty()) {
                return aniStreams
            }
        }

        val queries = MediaMatcher.buildSearchQueries(cleanAnimeTitle.ifBlank { title })
        val localResults = mutableListOf<com.sumanonline.sumanmovies.data.models.MediaItem>()
        for (q in queries) {
            val results = reAnimeClient.search(q, tracker)
            if (results.isNotEmpty()) {
                localResults.addAll(results)
                break
            }
        }

        val filteredResults = if (isMovie) {
            localResults.filter { it.mediaType == com.sumanonline.sumanmovies.data.models.MediaType.MOVIE }
        } else {
            localResults.filter { it.mediaType != com.sumanonline.sumanmovies.data.models.MediaType.MOVIE }
        }.ifEmpty { localResults }

        val match = MediaMatcher.findBestMatch(
            filteredResults,
            targetTitle = cleanAnimeTitle.ifBlank { title },
            targetYear = releaseYear,
            season = season,
            isSeries = !isMovie
        )

        if (match != null) {
            tracker.markContentMatched()
            val cleanId = match.id.removePrefix("reanime:").trim()
            val directStreams = reAnimeClient.resolveStreams(cleanId, season, episode, cleanAnimeTitle, releaseYear, absoluteEpisode, isMovie, tracker)
            if (directStreams.first.isNotEmpty()) {
                return directStreams
            }
        }

        val targetEp = if (isMovie) 1 else (absoluteEpisode ?: episode)
        val aniInt = resolvedAniListId?.toIntOrNull()
        val fallbackTitle = cleanAnimeTitle.ifBlank { title }
        val dubBundle = megaPlayClient.resolveEpisodePlayback(
            anilistId = aniInt,
            title = fallbackTitle,
            episodeNumber = targetEp,
            isDub = true
        )
        if (dubBundle.streams.isNotEmpty()) {
            tracker.markContentMatched()
            return Pair(dubBundle.streams, dubBundle.subtitles)
        }
        val subBundle = megaPlayClient.resolveEpisodePlayback(
            anilistId = aniInt,
            title = fallbackTitle,
            episodeNumber = targetEp,
            isDub = false
        )
        if (subBundle.streams.isNotEmpty()) {
            tracker.markContentMatched()
            return Pair(subBundle.streams, subBundle.subtitles)
        }

        return Pair(emptyList(), emptyList())
    }

    private suspend fun resolveKMDL(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        if (providerId?.startsWith("kmdl:") == true) {
            tracker.markContentMatched()
            val res = kmdlClient.resolveStreamAndSubtitles(providerId, season, episode, tracker)
            if (res.first.isNotEmpty()) {
                return res
            }
        }

        var results = kmdlClient.search(title, probeTracker = tracker)
        if (results.isEmpty()) {
            val queries = MediaMatcher.buildSearchQueries(title)
            for (q in queries) {
                if (q.equals(title, ignoreCase = true)) continue
                results = kmdlClient.search(q, probeTracker = tracker)
                if (results.isNotEmpty()) break
            }
        }
        val match = MediaMatcher.findBestMatch(
            results,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = (season > 0)
        )

        if (match != null) {
            tracker.markContentMatched()
            val res = kmdlClient.resolveStreamAndSubtitles(match.id, season, episode, tracker)
            if (res.first.isNotEmpty()) {
                return res
            }
        }

        return Pair(emptyList(), emptyList())
    }
    private suspend fun resolveAnimeXin(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        if (providerId?.startsWith("animexin:") == true) {
            tracker.markContentMatched()
            val streams = animeXinClient.resolveStream(providerId, season, episode, tracker)
            if (streams.isNotEmpty()) {
                return Pair(streams, emptyList())
            }
        }

        var results = animeXinClient.search(title, probeTracker = tracker)
        if (results.isEmpty()) {
            val queries = MediaMatcher.buildSearchQueries(title)
            for (q in queries) {
                if (q.equals(title, ignoreCase = true)) continue
                results = animeXinClient.search(q, probeTracker = tracker)
                if (results.isNotEmpty()) break
            }
        }

        val match = MediaMatcher.findBestMatch(
            results,
            targetTitle = title,
            targetYear = releaseYear,
            season = season,
            isSeries = (season > 0)
        )

        if (match != null) {
            tracker.markContentMatched()
            val streams = animeXinClient.resolveStream(match.id, season, episode, tracker)
            if (streams.isNotEmpty()) {
                return Pair(streams, emptyList())
            }
        }

        return Pair(emptyList(), emptyList())
    }

    private fun validateStreamSource(stream: StreamSource): Boolean {
        if (stream.url.isBlank()) return false
        val lower = stream.url.lowercase().trim()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        val title = stream.title?.lowercase()?.trim().orEmpty()
        if (title == "4k movies" && (lower.contains("4khdhub") || stream.provider.equals("hdhub4u", ignoreCase = true))) {
            return false
        }
        val fourKBase = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("4KHDHub").lowercase()
        val fourKHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("4KHDHub").lowercase()
        if ((lower.contains(fourKHost) || lower.contains("4khdhub")) && (title == "4k movies" || lower.trimEnd('/') == fourKBase || lower.trimEnd('/') == fourKBase.replace("https://", "http://"))) {
            return false
        }
        return true
    }

    fun isLockerUrl(url: String): Boolean {
        val lower = url.lowercase().trim()
        if (lower.isBlank()) return false
        return lower.contains("greenmotors") ||
                lower.contains("greenmountmotors") ||
                lower.contains("hubcdn") ||
                lower.contains("hubcloud") ||
                lower.contains("hubdrive") ||
                lower.contains("gamerxyt") ||
                lower.contains("hblinks") ||
                lower.contains("inventoryidea") ||
                lower.contains("hbplay") ||
                lower.contains("gadgetsweb") ||
                lower.contains("hubcloud.php")
    }

    suspend fun resolveLockerUrl(url: String): StreamSource? {
        val cleanUrl = url.trim()
        val fourk = fourKHdHubClient.resolveLockerUrl(cleanUrl)
        if (fourk != null && fourk.directFile && fourk.url.isNotBlank() && fourk.url != cleanUrl && !isLockerUrl(fourk.url) && fourk.isOnline) {
            val sanitized = fourk.url.replace("&amp;", "&")
            return fourk.copy(url = sanitized, isLockerUrl = false)
        }
        val hdhub = hdHub4uClient.resolveLockerUrl(cleanUrl)
        if (hdhub != null && hdhub.directFile && hdhub.url.isNotBlank() && hdhub.url != cleanUrl && !isLockerUrl(hdhub.url) && hdhub.isOnline) {
            val sanitized = hdhub.url.replace("&amp;", "&")
            return hdhub.copy(url = sanitized, isLockerUrl = false)
        }
        if (fourk != null && !isLockerUrl(fourk.url) && fourk.url.isNotBlank() && (fourk.url.startsWith("http://") || fourk.url.startsWith("https://"))) {
            return fourk.copy(url = fourk.url.replace("&amp;", "&"), isLockerUrl = false)
        }
        if (hdhub != null && !isLockerUrl(hdhub.url) && hdhub.url.isNotBlank() && (hdhub.url.startsWith("http://") || hdhub.url.startsWith("https://"))) {
            return hdhub.copy(url = hdhub.url.replace("&amp;", "&"), isLockerUrl = false)
        }
        return null
    }

    suspend fun resolveHdhub4uMirrors(url: String): List<com.sumanonline.sumanmovies.data.models.StreamMirror> {
        return hdHub4uClient.resolveAllMirrorsForUrl(url.trim())
    }

    suspend fun filterValidPixelDrainStreams(streams: List<StreamSource>): List<StreamSource> = coroutineScope {
        val needsCheck = streams.any {
            StreamHealthValidator.extractPixelDrainId(it.url) != null ||
                (!it.isLockerUrl && (it.provider == "hdhub4u" || it.provider == "fourkhdhub" || it.provider == "nxsha")) ||
                it.mirrors.any { m ->
                    StreamHealthValidator.extractPixelDrainId(m.url) != null ||
                        (!m.isLocker && (it.provider == "hdhub4u" || it.provider == "fourkhdhub" || it.provider == "nxsha"))
                }
        }
        if (!needsCheck) return@coroutineScope streams

        streams.map { stream ->
            async(Dispatchers.IO) {
                val shouldVerifyDirect = stream.provider == "hdhub4u" ||
                    stream.provider == "fourkhdhub" ||
                    stream.provider == "nxsha"

                val mainPdId = StreamHealthValidator.extractPixelDrainId(stream.url)
                val verifiedMainUrl = when {
                    mainPdId != null -> StreamHealthValidator.verifyPixelDrainMediaUrl(stream.url) ?: return@async null
                    !stream.isLockerUrl && shouldVerifyDirect -> {
                        if (StreamHealthValidator.isStreamableMediaUrl(stream.url, stream.headers)) stream.url else return@async null
                    }
                    else -> stream.url
                }

                val filteredMirrors = if (stream.mirrors.isNotEmpty()) {
                    stream.mirrors.mapNotNull { mirror ->
                        when {
                            StreamHealthValidator.extractPixelDrainId(mirror.url) != null -> {
                                val verifiedMirrorUrl = StreamHealthValidator.verifyPixelDrainMediaUrl(mirror.url)
                                if (verifiedMirrorUrl != null) mirror.copy(url = verifiedMirrorUrl, isOnline = true) else null
                            }
                            !mirror.isLocker && shouldVerifyDirect -> {
                                if (StreamHealthValidator.isStreamableMediaUrl(mirror.url, stream.headers)) {
                                    mirror.copy(isOnline = true)
                                } else {
                                    null
                                }
                            }
                            else -> mirror
                        }
                    }
                } else {
                    stream.mirrors
                }

                stream.copy(url = verifiedMainUrl, mirrors = filteredMirrors)
            }
        }.awaitAll().filterNotNull()
    }

    private suspend fun resolveHiStream(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val isMovie = (season == 0)
        val streams = hiStreamClient.resolveStreams(
            idOrSlug = providerId.orEmpty(),
            season = season,
            episode = episode,
            title = title,
            releaseYear = releaseYear,
            isMovie = isMovie,
            probeTracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveXPrimeHub(
        providerId: String?,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = xPrimeHubClient.resolveStreams(
            idOrSlug = providerId.orEmpty(),
            probeTracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveJapanJav(
        providerId: String?,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = japanJavClient.resolveStreams(
            idOrSlug = providerId.orEmpty(),
            probeTracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveKissJav(
        providerId: String?,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = kissJavClient.resolveStreams(
            idOrSlug = providerId.orEmpty(),
            probeTracker = tracker
        )
        return streams to emptyList()
    }
    private suspend fun resolveVegaMoviez(
        title: String,
        season: Int,
        episode: Int,
        providerId: String?,
        releaseYear: String? = null,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val isMovie = (season == 0)
        val streams = vegaMoviezClient.resolveStreams(
            idOrSlug = providerId.orEmpty(),
            season = season,
            episode = episode,
            title = title,
            releaseYear = releaseYear,
            isMovie = isMovie,
            probeTracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveMicroTv(
        providerId: String?,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = microTvClient.resolveStreams(
            mediaIdOrSlug = providerId.orEmpty(),
            tracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveGoodShort(
        providerId: String?,
        episode: Int,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = goodShortClient.resolveStreams(
            mediaIdOrSlug = providerId.orEmpty(),
            episode = episode.coerceAtLeast(1),
            tracker = tracker
        )
        return streams to emptyList()
    }

    private suspend fun resolveYoTurkish(
        title: String,
        episode: Int,
        providerId: String?,
        tracker: ProviderProbeTracker
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val streams = yoTurkishClient.resolveEpisodeStreams(
            mediaIdOrSlug = providerId.orEmpty(),
            episodeNumber = if (episode > 0) episode else 1,
            mediaTitle = title,
            tracker = tracker
        )
        return streams to emptyList()
    }

    private fun determineBestQuality(streams: List<StreamSource>): String {
        for (q in listOf("4K", "2160p", "1080p", "720p", "480p")) {
            if (streams.any { it.quality.contains(q, ignoreCase = true) }) {
                return q
            }
        }
        return streams.firstOrNull()?.quality ?: "HD"
    }
}
