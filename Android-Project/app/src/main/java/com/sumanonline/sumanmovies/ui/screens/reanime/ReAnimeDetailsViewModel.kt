package com.sumanonline.sumanmovies.ui.screens.reanime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaSegment
import com.sumanonline.sumanmovies.data.models.MediaSegmentType
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ReAnimeAnimeDetails
import com.sumanonline.sumanmovies.data.models.ReAnimeEpisode
import com.sumanonline.sumanmovies.data.models.ReAnimePlaybackInfo
import com.sumanonline.sumanmovies.data.models.ReAnimeSeasonRelation
import com.sumanonline.sumanmovies.data.models.ReAnimeServerOption
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.time.Duration.Companion.milliseconds

enum class ReAnimeEpisodeFilter(val label: String) {
    ALL("ALL"),
    SUB("SUB"),
    DUB("DUB")
}

data class ReAnimeDetailsUiState(
    val isLoading: Boolean = true,
    val details: ReAnimeAnimeDetails? = null,
    val errorMessage: String? = null,
    val selectedSeasonId: String? = null,
    val selectedChunkIndex: Int = 0,
    val filterType: ReAnimeEpisodeFilter = ReAnimeEpisodeFilter.ALL,
    val searchQuery: String = "",
    val isGridView: Boolean = true,
    val showFillerOnly: Boolean = false,
    val currentlyPlayingEpisode: Int = 1,
    val playbackInfo: ReAnimePlaybackInfo? = null,
    val selectedServer: ReAnimeServerOption? = null,
    val selectedStream: StreamSource? = null,
    val isLoadingPlayback: Boolean = false,
    val playbackError: String? = null,
    val isWebEmbedMode: Boolean = false,
    val isFullscreen: Boolean = false,
    val resumePositionMs: Long = 0L,
    val savedPositionNotice: String? = null,
    val skipSegments: List<MediaSegment> = emptyList(),
    val currentSkipSegment: MediaSegment? = null,
    val autoSkipNotice: String? = null,
    val autoPlayNextEpisode: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val autoSkipCredits: Boolean = false,
    val downloadOptions: List<StreamSource> = emptyList(),
    val isLoadingDownloadOptions: Boolean = false
) {
    val orderedEpisodes: List<ReAnimeEpisode>
        get() {
            val eps = details?.episodes
            if (!eps.isNullOrEmpty()) {
                return eps.sortedBy { it.episodeNumber }.distinctBy { it.episodeNumber }
            }
            val total = details?.episodesTotal ?: 0
            return if (total > 0) {
                (1..total).map { ReAnimeEpisode(episodeNumber = it, title = "Episode $it") }
            } else {
                emptyList()
            }
        }

    val totalEpisodesCount: Int
        get() = details?.episodes?.size?.takeIf { it > 0 } ?: details?.episodesTotal ?: 0

    val previousEpisode: ReAnimeEpisode?
        get() = orderedEpisodes.lastOrNull { it.episodeNumber < currentlyPlayingEpisode }

    val nextEpisode: ReAnimeEpisode?
        get() = orderedEpisodes.firstOrNull { it.episodeNumber > currentlyPlayingEpisode }

    val prequelSeason: ReAnimeSeasonRelation?
        get() = details?.seasons?.firstOrNull { it.relationType.equals("PREQUEL", ignoreCase = true) }

    val sequelSeason: ReAnimeSeasonRelation?
        get() = details?.seasons?.firstOrNull { it.relationType.equals("SEQUEL", ignoreCase = true) }

    val hasNextEpisode: Boolean
        get() = details != null && (nextEpisode != null || sequelSeason != null)

    val hasPreviousEpisode: Boolean
        get() = details != null && (previousEpisode != null || prequelSeason != null)

    val nextEpisodeLabel: String?
        get() = nextEpisode?.let { "Ep ${it.episodeNumber}" } ?: sequelSeason?.let { "Next Season" }

    val previousEpisodeLabel: String?
        get() = previousEpisode?.let { "Ep ${it.episodeNumber}" } ?: prequelSeason?.let { "Prev Season" }

    val chunkOptions: List<Pair<Int, String>>
        get() {
            val total = maxOf(totalEpisodesCount, orderedEpisodes.lastOrNull()?.episodeNumber ?: 0)
            if (total <= 0) return listOf(0 to "1-1")
            val chunks = mutableListOf<Pair<Int, String>>()
            var start = 1
            var idx = 0
            while (start <= total) {
                val end = minOf(start + 99, total)
                chunks.add(idx to "$start-$end")
                start += 100
                idx++
            }
            return chunks
        }

    val currentChunkLabel: String
        get() {
            val chunks = chunkOptions
            return chunks.firstOrNull { it.first == selectedChunkIndex }?.second ?: chunks.firstOrNull()?.second ?: "1-100"
        }

    val currentPlayingEpisodeObj: ReAnimeEpisode?
        get() = orderedEpisodes.firstOrNull { it.episodeNumber == currentlyPlayingEpisode }

    val displayedEpisodes: List<ReAnimeEpisode>
        get() {
            val all = orderedEpisodes
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                return all.filter { ep ->
                    ep.episodeNumber.toString() == q ||
                        ep.title.lowercase().contains(q) ||
                        "episode ${ep.episodeNumber}".contains(q) ||
                        "ep ${ep.episodeNumber}".contains(q)
                }
            }

            var filtered = when (filterType) {
                ReAnimeEpisodeFilter.ALL -> all
                ReAnimeEpisodeFilter.SUB -> all.filter { it.isSubbed }
                ReAnimeEpisodeFilter.DUB -> all.filter { it.isDubbed }
            }

            if (showFillerOnly) {
                filtered = filtered.filter { it.isFiller }
            }

            if (all.size <= 100) {
                return filtered
            }

            val startNum = selectedChunkIndex * 100 + 1
            val endNum = startNum + 99
            return filtered.filter { it.episodeNumber in startNum..endNum }
        }
}

class ReAnimeDetailsViewModel(
    private val repository: MediaRepository,
    private val initialMediaId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReAnimeDetailsUiState())
    val uiState: StateFlow<ReAnimeDetailsUiState> = _uiState.asStateFlow()

    private var currentTrackedPositionMs: Long = 0L
    private var currentTrackedDurationMs: Long = 0L
    private var lastSavedTimestamp: Long = 0L
    private val dismissedSegmentTypes = mutableSetOf<MediaSegmentType>()
    private val failedServerAccessIds = mutableSetOf<String>()
    private val failedStreamUrls = mutableSetOf<String>()
    private val retriedFlixDirectKeys = mutableSetOf<String>()
    private var autoSkipNoticeJob: Job? = null
    private var loadDetailsJob: Job? = null
    private var episodePlaybackJob: Job? = null
    private var skipSegmentsJob: Job? = null
    private var switchServerJob: Job? = null
    private var selectStreamJob: Job? = null
    private var playbackRequestToken: Long = 0L
    private var detailsRequestToken: Long = 0L
    private var preferredServerName: String? = null
    private var preferredServerType: String? = null
    private var userPreferredWebEmbed: Boolean = false
    private var nextEpisodePrefetchKey: String? = null
    private var nextEpisodePrefetchDeferred: Deferred<ReAnimePlaybackInfo?>? = null
    private var nextEpisodePrefetchTimestampMs: Long = 0L
    private val trackerSession by lazy {
        com.sumanonline.sumanmovies.SumanMoviesApp.get().playbackTrackingCoordinator.PlayerSession()
    }

    init {
        loadDetails(initialMediaId)
        viewModelScope.launch {
            try {
                SumanMoviesApp.get().preferencesManager.autoPlayNextEpisode.collectLatest { autoPlay ->
                    _uiState.value = _uiState.value.copy(autoPlayNextEpisode = autoPlay)
                }
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            try {
                SumanMoviesApp.get().preferencesManager.autoSkipIntro.collectLatest { autoIntro ->
                    _uiState.value = _uiState.value.copy(autoSkipIntro = autoIntro)
                }
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            try {
                SumanMoviesApp.get().preferencesManager.autoSkipCredits.collectLatest { autoCredits ->
                    _uiState.value = _uiState.value.copy(autoSkipCredits = autoCredits)
                }
            } catch (_: Exception) {}
        }
    }

    fun loadDetails(
        mediaId: String,
        targetEpisodeNumber: Int? = null,
        startAtLastEpisode: Boolean = false
    ) {
        saveCurrentProgress()
        loadDetailsJob?.cancel()
        episodePlaybackJob?.cancel()
        skipSegmentsJob?.cancel()
        switchServerJob?.cancel()
        selectStreamJob?.cancel()
        playbackRequestToken++
        val requestToken = ++detailsRequestToken
        currentTrackedPositionMs = 0L
        currentTrackedDurationMs = 0L
        lastSavedTimestamp = 0L
        dismissedSegmentTypes.clear()
        failedServerAccessIds.clear()
        failedStreamUrls.clear()
        retriedFlixDirectKeys.clear()
        selectStreamJob?.cancel()

        loadDetailsJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                selectedSeasonId = mediaId,
                playbackInfo = null,
                selectedServer = null,
                selectedStream = null,
                isLoadingPlayback = false,
                playbackError = null,
                resumePositionMs = 0L,
                savedPositionNotice = null,
                skipSegments = emptyList(),
                currentSkipSegment = null
            )
            var earlyEp: Int? = null
            var earlyPlaybackDeferred: Deferred<ReAnimePlaybackInfo?>? = null
            try {
                val cleanId = mediaId.removePrefix("reanime:").trim()
                val idParts = cleanId.split(":")
                val parsedAnilistId = if (idParts.size >= 2) idParts[0].toIntOrNull() else null
                val parsedSlug = if (idParts.size >= 2) idParts[1].takeIf { it.isNotBlank() } else null

                if (targetEpisodeNumber == null && !startAtLastEpisode && parsedAnilistId != null && parsedSlug != null) {
                    val earlyProgress = try {
                        repository.getLatestProgressForMedia("reanime:$parsedSlug")
                    } catch (_: Exception) {
                        null
                    }
                    val candidateEp = if (earlyProgress != null && earlyProgress.episodeNumber > 0 && !earlyProgress.isCompleted) {
                        earlyProgress.episodeNumber
                    } else {
                        1
                    }
                    earlyEp = candidateEp
                    val filterHintType = when (_uiState.value.filterType) {
                        ReAnimeEpisodeFilter.DUB -> "dub"
                        ReAnimeEpisodeFilter.SUB -> "sub"
                        ReAnimeEpisodeFilter.ALL -> null
                    }
                    if (preferredServerName == null && !earlyProgress?.providerName.isNullOrBlank()) {
                        preferredServerName = earlyProgress?.providerName
                        preferredServerType = earlyProgress?.providerDataType
                    }
                    val effectivePrefType = preferredServerType ?: filterHintType ?: defaultPreferredDataType()
                    earlyPlaybackDeferred = async {
                        try {
                            repository.resolveReAnimePlayback(
                                anilistId = parsedAnilistId,
                                slug = parsedSlug,
                                episodeNumber = candidateEp,
                                preferredServerName = preferredServerName,
                                preferredDataType = effectivePrefType
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }
                }

                val result = repository.getReAnimeAnimeDetails(mediaId)
                if (requestToken != detailsRequestToken) {
                    earlyPlaybackDeferred?.cancel()
                    return@launch
                }
                if (result != null) {
                    val ordered = result.episodes.sortedBy { it.episodeNumber }.distinctBy { it.episodeNumber }
                    val slug = result.slug.ifBlank { result.id.ifBlank { mediaId } }
                    val mediaKey = "reanime:$slug"
                    val latestProgress = try {
                        repository.getLatestProgressForMedia(mediaKey)
                    } catch (_: Exception) {
                        null
                    }
                    if (requestToken != detailsRequestToken) {
                        earlyPlaybackDeferred?.cancel()
                        return@launch
                    }

                    if (preferredServerName == null && !latestProgress?.providerName.isNullOrBlank()) {
                        preferredServerName = latestProgress?.providerName
                        preferredServerType = latestProgress?.providerDataType
                    }

                    val defaultEp = when {
                        startAtLastEpisode -> {
                            ordered.lastOrNull()?.episodeNumber ?: result.episodesTotal.coerceAtLeast(1)
                        }
                        targetEpisodeNumber != null -> {
                            ordered.firstOrNull { it.episodeNumber == targetEpisodeNumber }?.episodeNumber
                                ?: ordered.firstOrNull()?.episodeNumber
                                ?: targetEpisodeNumber
                        }
                        latestProgress != null && latestProgress.episodeNumber > 0 && !latestProgress.isCompleted &&
                            (ordered.isEmpty() || ordered.any { it.episodeNumber == latestProgress.episodeNumber }) -> {
                            latestProgress.episodeNumber
                        }
                        else -> ordered.firstOrNull()?.episodeNumber ?: 1
                    }
                    val chunkIdx = chunkIndexForEpisode(defaultEp)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        details = result,
                        selectedChunkIndex = chunkIdx,
                        currentlyPlayingEpisode = defaultEp,
                        errorMessage = null
                    )
                    val matchingPreload = if (earlyEp == defaultEp) {
                        earlyPlaybackDeferred
                    } else {
                        earlyPlaybackDeferred?.cancel()
                        null
                    }
                    playEpisodeNumber(
                        episodeNumber = defaultEp,
                        currentDetails = result,
                        forceReload = true,
                        preloadedPlayback = matchingPreload
                    )
                } else {
                    earlyPlaybackDeferred?.cancel()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Unable to load anime details from SumanAnime or AniList"
                    )
                }
            } catch (e: Exception) {
                earlyPlaybackDeferred?.cancel()
                if (requestToken != detailsRequestToken) return@launch
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load anime details"
                )
            }
        }
    }

    private fun chunkIndexForEpisode(episodeNumber: Int): Int {
        return ((episodeNumber - 1).coerceAtLeast(0)) / 100
    }

    fun playEpisode(episode: ReAnimeEpisode) {
        playEpisodeNumber(episode.episodeNumber, _uiState.value.details)
    }

    fun playNextEpisode() {
        val state = _uiState.value
        val nextEp = state.nextEpisode
        if (nextEp != null) {
            if (state.isLoadingPlayback && state.currentlyPlayingEpisode == nextEp.episodeNumber) return
            val details = state.details
            val key = "${details?.slug.orEmpty()}:${nextEp.episodeNumber}:${preferredServerName.orEmpty()}:${preferredServerType.orEmpty()}"
            val isFresh = (System.currentTimeMillis() - nextEpisodePrefetchTimestampMs) < 2 * 60 * 1000L
            val preloaded = if (nextEpisodePrefetchKey == key && isFresh) {
                nextEpisodePrefetchDeferred
            } else {
                nextEpisodePrefetchDeferred?.cancel()
                null
            }
            nextEpisodePrefetchKey = null
            nextEpisodePrefetchDeferred = null
            nextEpisodePrefetchTimestampMs = 0L
            playEpisodeNumber(
                episodeNumber = nextEp.episodeNumber,
                currentDetails = details,
                preloadedPlayback = preloaded
            )
            return
        }
        val sequel = state.sequelSeason ?: return
        showAutoSkipNotice("Loading ${sequel.title}")
        loadDetails(sequel.id)
    }

    private fun prefetchNextEpisodeIfNeeded(state: ReAnimeDetailsUiState) {
        val nextEp = state.nextEpisode ?: return
        val details = state.details ?: return
        val slug = details.slug.ifBlank { details.id.ifBlank { initialMediaId } }
        val anilistId = details.anilistId
        val key = "${details.slug.orEmpty()}:${nextEp.episodeNumber}:${preferredServerName.orEmpty()}:${preferredServerType.orEmpty()}"
        val now = System.currentTimeMillis()
        val isFresh = (now - nextEpisodePrefetchTimestampMs) < 2 * 60 * 1000L
        if (nextEpisodePrefetchKey == key && isFresh && nextEpisodePrefetchDeferred != null) return

        nextEpisodePrefetchDeferred?.cancel()
        nextEpisodePrefetchKey = key
        nextEpisodePrefetchTimestampMs = now
        val prefServer = preferredServerName
        val prefType = preferredServerType ?: defaultPreferredDataType()
        nextEpisodePrefetchDeferred = viewModelScope.async(Dispatchers.IO) {
            try {
                val res = repository.resolveReAnimePlayback(
                    anilistId = anilistId,
                    slug = slug,
                    episodeNumber = nextEp.episodeNumber,
                    preferredServerName = prefServer,
                    preferredDataType = prefType
                )
                if (res != null && nextEpisodePrefetchKey == key) {
                    nextEpisodePrefetchTimestampMs = System.currentTimeMillis()
                }
                res
            } catch (_: Exception) {
                if (nextEpisodePrefetchKey == key) {
                    nextEpisodePrefetchKey = null
                    nextEpisodePrefetchTimestampMs = 0L
                }
                null
            }
        }
    }

    fun playPreviousEpisode() {
        val state = _uiState.value
        val prevEp = state.previousEpisode
        if (prevEp != null) {
            if (state.isLoadingPlayback && state.currentlyPlayingEpisode == prevEp.episodeNumber) return
            playEpisodeNumber(prevEp.episodeNumber, state.details)
            return
        }
        val prequel = state.prequelSeason ?: return
        showAutoSkipNotice("Loading ${prequel.title}")
        loadDetails(prequel.id, startAtLastEpisode = true)
    }

    fun playEpisodeNumber(
        episodeNumber: Int,
        currentDetails: ReAnimeAnimeDetails? = _uiState.value.details,
        forceReload: Boolean = false,
        preloadedPlayback: Deferred<ReAnimePlaybackInfo?>? = null
    ) {
        val currentState = _uiState.value
        if (!forceReload &&
            currentState.currentlyPlayingEpisode == episodeNumber &&
            !currentState.isLoadingPlayback &&
            currentState.selectedStream != null &&
            currentState.playbackError == null
        ) {
            return
        }

        val details = currentDetails ?: currentState.details
        saveWatchProgressSnapshot(
            details = details,
            epNum = currentState.currentlyPlayingEpisode,
            pos = currentTrackedPositionMs,
            dur = currentTrackedDurationMs
        )

        episodePlaybackJob?.cancel()
        skipSegmentsJob?.cancel()
        switchServerJob?.cancel()
        val requestToken = ++playbackRequestToken

        currentTrackedPositionMs = 0L
        currentTrackedDurationMs = 0L
        lastSavedTimestamp = 0L
        dismissedSegmentTypes.clear()
        failedServerAccessIds.clear()
        failedStreamUrls.clear()
        retriedFlixDirectKeys.clear()
        selectStreamJob?.cancel()

        val chunkIdx = chunkIndexForEpisode(episodeNumber)
        val filterHintType = when (currentState.filterType) {
            ReAnimeEpisodeFilter.DUB -> "dub"
            ReAnimeEpisodeFilter.SUB -> "sub"
            ReAnimeEpisodeFilter.ALL -> null
        }
        val effectivePrefType = preferredServerType ?: filterHintType ?: defaultPreferredDataType()

        _uiState.value = currentState.copy(
            currentlyPlayingEpisode = episodeNumber,
            selectedChunkIndex = chunkIdx,
            playbackInfo = null,
            selectedServer = null,
            selectedStream = null,
            isLoadingPlayback = true,
            playbackError = null,
            downloadOptions = emptyList(),
            isLoadingDownloadOptions = false,
            resumePositionMs = 0L,
            savedPositionNotice = null,
            skipSegments = emptyList(),
            currentSkipSegment = null
        )

        val anilistId = details?.anilistId
        val slug = details?.slug ?: initialMediaId
        val mediaId = "reanime:${slug.ifBlank { details?.id ?: initialMediaId }}"
        val historyKey = "$mediaId:s1e$episodeNumber"

        skipSegmentsJob = viewModelScope.launch {
            val segments = try {
                repository.getSkipSegments(
                    mediaId = mediaId,
                    title = details?.displayTitle ?: "",
                    type = MediaType.ANIME,
                    year = details?.year,
                    seasonNumber = 1,
                    episodeNumber = episodeNumber,
                    tmdbIdOverride = details?.tmdbId
                )
            } catch (_: Exception) {
                emptyList()
            }
            if (requestToken == playbackRequestToken && _uiState.value.currentlyPlayingEpisode == episodeNumber) {
                _uiState.value = _uiState.value.copy(skipSegments = segments)
            }
        }

        episodePlaybackJob = viewModelScope.launch {
            try {
                val (savedProgress, info) = coroutineScope {
                    val progressDeferred = async {
                        try {
                            repository.getWatchProgress(historyKey)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    val playbackDeferred = async {
                        preloadedPlayback?.await() ?: repository.resolveReAnimePlayback(
                            anilistId = anilistId,
                            slug = slug,
                            episodeNumber = episodeNumber,
                            preferredServerName = preferredServerName,
                            preferredDataType = effectivePrefType
                        )
                    }
                    Pair(
                        progressDeferred.await(),
                        playbackDeferred.await()
                    )
                }

                if (requestToken != playbackRequestToken) return@launch

                val resumePos = if (savedProgress != null && savedProgress.positionMs > 5_000L && !savedProgress.isCompleted) {
                    savedProgress.positionMs
                } else 0L

                val resumeNotice = if (resumePos > 0L) {
                    val totalSec = resumePos / 1000
                    val m = totalSec / 60
                    val s = totalSec % 60
                    String.format(java.util.Locale.US, "Resumed from %02d:%02d", m, s)
                } else null

                val selectedServer = info.selectedServer
                val selectedStream = info.selectedStream

                val effectiveWebEmbed = if (info.directStreams.isEmpty() && !info.embedUrl.isNullOrBlank()) {
                    true
                } else {
                    userPreferredWebEmbed
                }

                _uiState.value = _uiState.value.copy(
                    playbackInfo = info,
                    selectedServer = selectedServer,
                    selectedStream = selectedStream,
                    isWebEmbedMode = effectiveWebEmbed,
                    isLoadingPlayback = false,
                    resumePositionMs = resumePos,
                    savedPositionNotice = resumeNotice,
                    playbackError = if (info.servers.isEmpty() && info.directStreams.isEmpty() && info.embedUrl.isNullOrBlank()) {
                        "No streaming source found for Episode $episodeNumber"
                    } else null
                )
            } catch (e: Exception) {
                if (requestToken != playbackRequestToken) return@launch
                _uiState.value = _uiState.value.copy(
                    isLoadingPlayback = false,
                    playbackError = e.message ?: "Failed to resolve stream for Episode $episodeNumber"
                )
            }
        }
    }

    fun switchServer(server: ReAnimeServerOption, isUserChoice: Boolean = true) {
        if (isUserChoice) {
            preferredServerName = server.serverName
            preferredServerType = server.dataType
            failedServerAccessIds.clear()
            failedStreamUrls.clear()
            retriedFlixDirectKeys.clear()
        }
        switchServerJob?.cancel()
        selectStreamJob?.cancel()
        val requestToken = playbackRequestToken
        val targetEpisode = _uiState.value.currentlyPlayingEpisode
        val preservedPosition = currentTrackedPositionMs.coerceAtLeast(_uiState.value.resumePositionMs)

        switchServerJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedServer = server,
                isLoadingPlayback = true,
                playbackError = null,
                resumePositionMs = preservedPosition
            )
            try {
                val bundle = repository.resolveReAnimePlaybackBundle(server)
                val direct = bundle.directStreams
                if (requestToken != playbackRequestToken || _uiState.value.currentlyPlayingEpisode != targetEpisode) {
                    return@launch
                }
                if (direct.isEmpty() && !isUserChoice) {
                    val isFlixWithEmbed = !server.accessId.startsWith("megaplay:") && server.embedUrl.isNotBlank()
                    if (isFlixWithEmbed) {
                        val currentInfo = _uiState.value.playbackInfo
                        val updatedInfo = currentInfo?.copy(
                            selectedServer = server,
                            embedUrl = server.embedUrl,
                            directStreams = emptyList(),
                            selectedStream = null,
                            subtitles = bundle.subtitles,
                            thumbnailsVttUrl = bundle.thumbnailsVttUrl
                        )
                        _uiState.value = _uiState.value.copy(
                            playbackInfo = updatedInfo,
                            selectedStream = null,
                            isWebEmbedMode = true,
                            isLoadingPlayback = false,
                            playbackError = null
                        )
                        showAutoSkipNotice("Switched to ${server.serverName} web player")
                        return@launch
                    }
                    if (server.accessId.isNotBlank()) {
                        failedServerAccessIds.add(server.accessId)
                    }
                    _uiState.value = _uiState.value.copy(isLoadingPlayback = false)
                    handlePlaybackError("No streaming source found on ${server.serverName}")
                    return@launch
                }
                val currentInfo = _uiState.value.playbackInfo
                val updatedInfo = currentInfo?.copy(
                    selectedServer = server,
                    embedUrl = server.embedUrl,
                    directStreams = direct,
                    selectedStream = direct.firstOrNull(),
                    subtitles = bundle.subtitles,
                    thumbnailsVttUrl = bundle.thumbnailsVttUrl
                )
                val effectiveWebEmbed = if (direct.isEmpty() && server.embedUrl.isNotBlank()) {
                    true
                } else if (!isUserChoice && direct.isNotEmpty()) {
                    false
                } else {
                    userPreferredWebEmbed
                }
                _uiState.value = _uiState.value.copy(
                    playbackInfo = updatedInfo,
                    selectedStream = direct.firstOrNull(),
                    isWebEmbedMode = effectiveWebEmbed,
                    isLoadingPlayback = false,
                    playbackError = if (direct.isEmpty() && server.embedUrl.isBlank()) {
                        "No streaming source found on ${server.serverName}"
                    } else null
                )
            } catch (e: Exception) {
                if (requestToken != playbackRequestToken || _uiState.value.currentlyPlayingEpisode != targetEpisode) {
                    return@launch
                }
                if (!isUserChoice) {
                    if (server.accessId.isNotBlank()) {
                        failedServerAccessIds.add(server.accessId)
                    }
                    _uiState.value = _uiState.value.copy(isLoadingPlayback = false)
                    handlePlaybackError(e.message ?: "Failed to switch server")
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoadingPlayback = false,
                        playbackError = e.message ?: "Failed to switch server"
                    )
                }
            }
        }
    }

    fun handlePlaybackError(errorMessage: String) {
        val state = _uiState.value
        if (state.isLoadingPlayback || state.isWebEmbedMode) return
        val currentServer = state.selectedServer
        val failedStream = state.selectedStream
        if (failedStream != null && failedStream.url.isNotBlank()) {
            failedStreamUrls.add(failedStream.url)
        }
        if (failedStream?.provider == "reanime" && failedStream.mirrorName?.startsWith("FlixCloud-HLS:") == true) {
            val accessId = failedStream.mirrorName.removePrefix("FlixCloud-HLS:")
            if (accessId.isNotBlank()) {
                com.sumanonline.sumanmovies.data.remote.reanime.FlixCloudHlsResolver.invalidateCache(accessId)
            }
        }
        val flixAccessId = if (failedStream != null) extractFlixDirectAccessId(failedStream, currentServer) else null
        if (failedStream != null && flixAccessId != null) {
            val retryKey = "${state.currentlyPlayingEpisode}:$flixAccessId"
            if (retriedFlixDirectKeys.add(retryKey)) {
                val requestToken = playbackRequestToken
                val targetEpisode = state.currentlyPlayingEpisode
                val preservedPosition = currentTrackedPositionMs.coerceAtLeast(state.resumePositionMs)
                selectStreamJob?.cancel()
                selectStreamJob = viewModelScope.launch {
                    _uiState.value = _uiState.value.copy(
                        isLoadingPlayback = true,
                        playbackError = null,
                        resumePositionMs = preservedPosition
                    )
                    val freshUrl = try {
                        repository.refreshReAnimeDirectUrl(flixAccessId)
                    } catch (_: Exception) {
                        null
                    }
                    if (requestToken != playbackRequestToken || _uiState.value.currentlyPlayingEpisode != targetEpisode) {
                        return@launch
                    }
                    if (!freshUrl.isNullOrBlank()) {
                        val refreshedStream = failedStream.copy(url = freshUrl)
                        val updatedInfo = _uiState.value.playbackInfo?.let { info ->
                            info.copy(
                                directStreams = info.directStreams.map {
                                    if (it.url == failedStream.url || (it.mirrorName == failedStream.mirrorName && it.directFile)) refreshedStream else it
                                },
                                selectedStream = refreshedStream
                            )
                        }
                        _uiState.value = _uiState.value.copy(
                            playbackInfo = updatedInfo,
                            selectedStream = refreshedStream,
                            isLoadingPlayback = false,
                            playbackError = null,
                            resumePositionMs = preservedPosition
                        )
                        showAutoSkipNotice("Refreshed FlixCloud link...")
                        return@launch
                    }
                    _uiState.value = _uiState.value.copy(isLoadingPlayback = false)
                    proceedAfterPlaybackError(errorMessage)
                }
                return
            }
        }
        proceedAfterPlaybackError(errorMessage)
    }

    fun handleWebEmbedError(errorMessage: String) {
        val state = _uiState.value
        if (state.isLoadingPlayback || !state.isWebEmbedMode) return
        val currentServer = state.selectedServer
        val isCurrentAnikotoDub = currentServer?.accessId?.startsWith("megaplay:") == true &&
            currentServer.dataType.equals("dub", ignoreCase = true)
        if (currentServer != null && currentServer.accessId.isNotBlank()) {
            failedServerAccessIds.add(currentServer.accessId)
        }
        val servers = state.playbackInfo?.servers.orEmpty()
        val nextAnikotoSub = if (isCurrentAnikotoDub) {
            servers.firstOrNull { srv ->
                srv.accessId.isNotBlank() &&
                    srv.accessId.startsWith("megaplay:") &&
                    srv.dataType.equals("sub", ignoreCase = true) &&
                    !failedServerAccessIds.contains(srv.accessId)
            }
        } else {
            null
        }
        val nextFlixSameType = servers.firstOrNull { srv ->
            srv.accessId.isNotBlank() &&
                !srv.accessId.startsWith("megaplay:") &&
                !failedServerAccessIds.contains(srv.accessId) &&
                (currentServer == null || srv.dataType.equals(currentServer.dataType, ignoreCase = true))
        }
        val nextFlixAny = servers.firstOrNull { srv ->
            srv.accessId.isNotBlank() &&
                !srv.accessId.startsWith("megaplay:") &&
                !failedServerAccessIds.contains(srv.accessId)
        }
        val nextOther = servers.firstOrNull { srv ->
            srv.accessId.isNotBlank() && !failedServerAccessIds.contains(srv.accessId)
        }
        val targetServer = nextAnikotoSub ?: nextFlixSameType ?: nextFlixAny ?: nextOther
        if (targetServer != null) {
            userPreferredWebEmbed = false
            _uiState.value = state.copy(isWebEmbedMode = false, playbackError = null)
            val noticeText = if (nextAnikotoSub != null) {
                "Anikoto Dub unavailable — trying Sub..."
            } else {
                "Anikoto unavailable — switching to ${targetServer.serverName}..."
            }
            showAutoSkipNotice(noticeText)
            switchServer(targetServer, isUserChoice = false)
            return
        }
        _uiState.value = state.copy(
            isLoadingPlayback = false,
            playbackError = errorMessage
        )
    }

    private fun proceedAfterPlaybackError(errorMessage: String) {
        val state = _uiState.value
        val currentStream = state.selectedStream
        val nextSameServerStream = state.playbackInfo?.directStreams.orEmpty().firstOrNull { candidate ->
            candidate.url.isNotBlank() &&
                candidate.url != currentStream?.url &&
                !failedStreamUrls.contains(candidate.url)
        }
        if (nextSameServerStream != null) {
            val preservedPosition = currentTrackedPositionMs.coerceAtLeast(state.resumePositionMs)
            showAutoSkipNotice("Trying ${nextSameServerStream.format} stream...")
            _uiState.value = state.copy(
                selectedStream = nextSameServerStream,
                resumePositionMs = preservedPosition,
                isLoadingPlayback = false,
                playbackError = null
            )
            return
        }
        val currentServer = state.selectedServer
        val isCurrentAnikotoServer = currentServer?.accessId?.startsWith("megaplay:") == true
        val isCurrentAnikotoDub = isCurrentAnikotoServer &&
            currentServer?.dataType.equals("dub", ignoreCase = true)
        val isCurrentFlixServer = currentServer != null &&
            !isCurrentAnikotoServer &&
            currentServer.accessId.isNotBlank()
        val flixEmbedUrl = currentServer?.embedUrl?.takeIf { it.isNotBlank() }
            ?: state.playbackInfo?.embedUrl?.takeIf { it.contains("flixcloud", ignoreCase = true) }
        if (isCurrentFlixServer && !flixEmbedUrl.isNullOrBlank()) {
            val updatedInfo = state.playbackInfo?.copy(
                embedUrl = flixEmbedUrl,
                selectedServer = currentServer
            )
            _uiState.value = state.copy(
                playbackInfo = updatedInfo,
                isWebEmbedMode = true,
                isLoadingPlayback = false,
                playbackError = null
            )
            showAutoSkipNotice("Playing FlixCloud in web player")
            return
        }
        if (currentServer != null && currentServer.accessId.isNotBlank()) {
            failedServerAccessIds.add(currentServer.accessId)
        }
        val servers = state.playbackInfo?.servers.orEmpty()
        val untriedAnikotoSub = if (isCurrentAnikotoDub) {
            servers.firstOrNull { srv ->
                srv.accessId.isNotBlank() &&
                    srv.accessId.startsWith("megaplay:") &&
                    srv.dataType.equals("sub", ignoreCase = true) &&
                    !failedServerAccessIds.contains(srv.accessId)
            }
        } else {
            null
        }
        val untriedReAnimeSameType = if (isCurrentAnikotoServer) {
            servers.firstOrNull { srv ->
                srv.accessId.isNotBlank() &&
                    !srv.accessId.startsWith("megaplay:") &&
                    !failedServerAccessIds.contains(srv.accessId) &&
                    srv.dataType.equals(currentServer?.dataType, ignoreCase = true)
            }
        } else {
            null
        }
        val untriedReAnimeAny = if (isCurrentAnikotoServer) {
            servers.firstOrNull { srv ->
                srv.accessId.isNotBlank() &&
                    !srv.accessId.startsWith("megaplay:") &&
                    !failedServerAccessIds.contains(srv.accessId)
            }
        } else {
            null
        }
        val untriedSameType = servers.firstOrNull { srv ->
            srv.accessId.isNotBlank() &&
                !failedServerAccessIds.contains(srv.accessId) &&
                (currentServer == null || srv.dataType.equals(currentServer.dataType, ignoreCase = true))
        }
        val untriedOtherType = if (preferredServerType == null) {
            servers.firstOrNull { srv ->
                srv.accessId.isNotBlank() && !failedServerAccessIds.contains(srv.accessId)
            }
        } else {
            null
        }
        val nextServer = untriedAnikotoSub ?: untriedReAnimeSameType ?: untriedReAnimeAny ?: untriedSameType ?: untriedOtherType
        if (nextServer != null) {
            val noticeText = when {
                untriedAnikotoSub != null -> "Anikoto Dub unavailable — trying Sub..."
                isCurrentAnikotoServer -> "Anikoto unavailable — switching to ${nextServer.serverName}..."
                else -> "Switching to ${nextServer.serverName}..."
            }
            showAutoSkipNotice(noticeText)
            switchServer(nextServer, isUserChoice = false)
            return
        }
        if (!state.playbackInfo?.embedUrl.isNullOrBlank()) {
            _uiState.value = state.copy(
                isWebEmbedMode = true,
                isLoadingPlayback = false,
                playbackError = null
            )
            showAutoSkipNotice("Switched to backup web player")
            return
        }
        _uiState.value = state.copy(
            isLoadingPlayback = false,
            selectedStream = null,
            playbackError = errorMessage
        )
    }

    fun selectStream(stream: StreamSource) {
        selectStreamJob?.cancel()
        val state = _uiState.value
        val preservedPosition = currentTrackedPositionMs.coerceAtLeast(state.resumePositionMs)
        val flixAccessId = extractFlixDirectAccessId(stream, state.selectedServer)
        val needsRefresh = flixAccessId != null && isFlixDirectUrlExpiringSoon(stream.url)
        if (!needsRefresh || flixAccessId == null) {
            _uiState.value = state.copy(
                selectedStream = stream,
                resumePositionMs = preservedPosition,
                playbackError = null
            )
            return
        }
        val requestToken = playbackRequestToken
        val targetEpisode = state.currentlyPlayingEpisode
        selectStreamJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingPlayback = true,
                playbackError = null,
                resumePositionMs = preservedPosition
            )
            val freshUrl = try {
                repository.refreshReAnimeDirectUrl(flixAccessId)
            } catch (_: Exception) {
                null
            }
            if (requestToken != playbackRequestToken || _uiState.value.currentlyPlayingEpisode != targetEpisode) {
                return@launch
            }
            val finalStream = if (!freshUrl.isNullOrBlank()) stream.copy(url = freshUrl) else stream
            val updatedInfo = _uiState.value.playbackInfo?.let { info ->
                info.copy(
                    directStreams = info.directStreams.map {
                        if (it.url == stream.url || (it.mirrorName == stream.mirrorName && it.directFile)) finalStream else it
                    },
                    selectedStream = finalStream
                )
            }
            _uiState.value = _uiState.value.copy(
                playbackInfo = updatedInfo,
                selectedStream = finalStream,
                isLoadingPlayback = false,
                playbackError = null,
                resumePositionMs = preservedPosition
            )
        }
    }

    fun resolveFlixDirectAccessId(stream: StreamSource): String? {
        return extractFlixDirectAccessId(stream, _uiState.value.selectedServer)
    }

    fun refreshFlixDirectUrlBlocking(accessId: String): String? {
        return runBlocking(Dispatchers.IO) {
            try {
                repository.refreshReAnimeDirectUrl(accessId)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun extractFlixDirectAccessId(
        stream: StreamSource,
        selectedServer: ReAnimeServerOption?
    ): String? {
        if (!stream.directFile || stream.provider != "reanime") return null
        val mirror = stream.mirrorName ?: return null
        if (mirror.startsWith("FlixCloud:")) {
            return mirror.removePrefix("FlixCloud:").trim().takeIf { it.isNotBlank() }
        }
        if (mirror.startsWith("FlixCloud")) {
            return selectedServer?.accessId?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("megaplay:") }
        }
        return null
    }

    private fun isFlixDirectUrlExpiringSoon(url: String): Boolean {
        val expMatch = Regex("""[?&]exp=(\d+)""").find(url) ?: return false
        val expSec = expMatch.groupValues[1].toLongOrNull() ?: return false
        val nowSec = System.currentTimeMillis() / 1000L
        return (expSec - nowSec) <= 60L
    }

    fun togglePlayerMode() {
        userPreferredWebEmbed = !_uiState.value.isWebEmbedMode
        _uiState.value = _uiState.value.copy(isWebEmbedMode = userPreferredWebEmbed)
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.value = _uiState.value.copy(isFullscreen = fullscreen)
    }

    fun selectSeason(relation: ReAnimeSeasonRelation) {
        loadDetails(relation.id)
    }

    fun selectChunk(chunkIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedChunkIndex = chunkIndex)
    }

    fun setFilter(filter: ReAnimeEpisodeFilter) {
        _uiState.value = _uiState.value.copy(filterType = filter)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun toggleViewMode() {
        _uiState.value = _uiState.value.copy(isGridView = !_uiState.value.isGridView)
    }

    fun toggleFillerOnly() {
        _uiState.value = _uiState.value.copy(showFillerOnly = !_uiState.value.showFillerOnly)
    }

    fun loadDownloadOptionsForCurrentEpisode() {
        val current = _uiState.value
        val epNum = current.currentlyPlayingEpisode
        val servers = current.playbackInfo?.servers.orEmpty()
        val anilistId = current.details?.anilistId
        val title = current.details?.displayTitle
        if (current.isLoadingDownloadOptions) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingDownloadOptions = true)
            val resolved = try {
                repository.resolveReAnimeDownloadOptions(
                    servers = servers,
                    anilistId = anilistId,
                    title = title,
                    episodeNumber = epNum
                )
            } catch (_: Exception) {
                emptyList()
            }
            if (_uiState.value.currentlyPlayingEpisode == epNum) {
                _uiState.value = _uiState.value.copy(
                    downloadOptions = resolved,
                    isLoadingDownloadOptions = false
                )
            }
        }
    }

    fun startDownload(
        details: ReAnimeAnimeDetails,
        episode: ReAnimeEpisode,
        stream: StreamSource,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val mediaItem = MediaItem(
                    id = "reanime:${details.slug.ifBlank { details.id }}",
                    title = details.displayTitle,
                    mediaType = MediaType.SERIES,
                    posterUrl = details.posterUrl,
                    backdropUrl = details.bannerUrl,
                    year = details.year,
                    provider = "reanime"
                )
                val ep = Episode(
                    id = "${mediaItem.id}-S1E${episode.episodeNumber}",
                    seasonNumber = 1,
                    episodeNumber = episode.episodeNumber,
                    title = episode.title,
                    overview = "",
                    stillUrl = episode.thumbnailUrl,
                    airDate = episode.airedDate
                )
                repository.cacheItem(mediaItem)
                repository.startDownload(mediaItem, stream, ep)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to start download")
            }
        }
    }

    fun refresh() {
        val currentId = _uiState.value.selectedSeasonId ?: initialMediaId
        loadDetails(currentId, targetEpisodeNumber = _uiState.value.currentlyPlayingEpisode)
    }

    private fun defaultPreferredDataType(): String? {
        val prefAudio = try {
            SumanMoviesApp.get().preferencesManager.preferredAudioLanguage.value.trim().lowercase()
        } catch (_: Exception) {
            ""
        }
        return when {
            prefAudio.contains("japan") || prefAudio == "ja" || prefAudio == "jpn" -> "sub"
            prefAudio.contains("english") || prefAudio == "en" || prefAudio == "eng" -> "dub"
            else -> null
        }
    }

    fun updatePlaybackProgress(positionMs: Long, durationMs: Long, playing: Boolean) {
        val state = _uiState.value
        if (state.isLoadingPlayback || state.isWebEmbedMode || state.selectedStream == null) return
        state.details?.let { info ->
            val slug = info.slug.ifBlank { info.id.ifBlank { initialMediaId } }
            trackerSession.sample(
                com.sumanonline.sumanmovies.data.tracker.PlaybackTrackingCoordinator.Source(
                    "reanime", "reanime:$slug", info.displayTitle, MediaType.ANIME, null,
                    info.anilistId?.takeIf { it > 0 }, 1, state.currentlyPlayingEpisode, false, info.posterUrl
                ), positionMs, durationMs, playing
            )
        }

        currentTrackedPositionMs = positionMs
        currentTrackedDurationMs = durationMs

        val segments = state.skipSegments
        segments.forEach { seg ->
            val endBound = seg.endMs ?: Long.MAX_VALUE
            if (positionMs < seg.startMs - 2000L || positionMs > endBound + 2000L) {
                dismissedSegmentTypes.remove(seg.type)
            }
        }

        var activeSegment: MediaSegment? = null

        for (seg in segments) {
            if (!seg.isEstimated && seg.contains(positionMs) && !dismissedSegmentTypes.contains(seg.type)) {
                activeSegment = seg
                break
            }
        }

        if (activeSegment != _uiState.value.currentSkipSegment) {
            _uiState.value = _uiState.value.copy(currentSkipSegment = activeSegment)
        }

        val now = System.currentTimeMillis()
        if ((now - lastSavedTimestamp >= 4000L || (durationMs > 0L && positionMs >= durationMs - 1000L)) && positionMs > 1000L && durationMs > 0L) {
            lastSavedTimestamp = now
            saveWatchProgressSnapshot(state.details, state.currentlyPlayingEpisode, positionMs, durationMs)
        }

        if (durationMs > 0L && state.hasNextEpisode) {
            val ratio = positionMs.toDouble() / durationMs.toDouble()
            if (ratio >= 0.80) {
                prefetchNextEpisodeIfNeeded(state)
            }
        }
    }

    fun saveCurrentProgress() {
        trackerSession.pause()
        val details = _uiState.value.details ?: return
        val epNum = _uiState.value.currentlyPlayingEpisode
        saveWatchProgressSnapshot(details, epNum, currentTrackedPositionMs, currentTrackedDurationMs)
    }

    private fun saveWatchProgressSnapshot(
        details: ReAnimeAnimeDetails?,
        epNum: Int,
        pos: Long,
        dur: Long
    ) {
        if (details == null || pos <= 0L || dur <= 0L) return
        val slug = details.slug.ifBlank { details.id.ifBlank { initialMediaId } }
        val mediaId = "reanime:$slug"
        val epObj = details.episodes.firstOrNull { it.episodeNumber == epNum }

        val activeSrv = _uiState.value.selectedServer
        val savedProvName = activeSrv?.serverName ?: preferredServerName
        val savedProvType = activeSrv?.dataType ?: preferredServerType

        viewModelScope.launch {
            try {
                repository.saveWatchProgress(
                    mediaId = mediaId,
                    title = details.displayTitle,
                    mediaType = MediaType.ANIME,
                    posterUrl = details.posterUrl,
                    season = 1,
                    episode = epNum,
                    positionMs = pos,
                    durationMs = dur,
                    backdropUrl = details.bannerUrl,
                    stillUrl = epObj?.thumbnailUrl ?: details.bannerUrl,
                    providerName = savedProvName,
                    providerDataType = savedProvType
                )
            } catch (_: Exception) {}
        }
    }

    fun dismissSkipSegment(type: MediaSegmentType? = null) {
        val t = type ?: _uiState.value.currentSkipSegment?.type
        if (t != null) dismissedSegmentTypes.add(t)
        _uiState.value = _uiState.value.copy(currentSkipSegment = null)
    }

    fun showAutoSkipNotice(message: String) {
        autoSkipNoticeJob?.cancel()
        _uiState.value = _uiState.value.copy(autoSkipNotice = message)
        autoSkipNoticeJob = viewModelScope.launch {
            delay(2800.milliseconds)
            _uiState.value = _uiState.value.copy(autoSkipNotice = null)
        }
    }

    fun dismissAutoSkipNotice() {
        autoSkipNoticeJob?.cancel()
        _uiState.value = _uiState.value.copy(autoSkipNotice = null)
    }

    fun clearSavedPositionNotice() {
        _uiState.value = _uiState.value.copy(savedPositionNotice = null)
    }

    override fun onCleared() {
        trackerSession.finish()
        super.onCleared()
        nextEpisodePrefetchDeferred?.cancel()
        saveCurrentProgress()
    }
}
