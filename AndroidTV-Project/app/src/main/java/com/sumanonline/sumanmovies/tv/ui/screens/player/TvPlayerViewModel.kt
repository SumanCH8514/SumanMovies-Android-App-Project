package com.sumanonline.sumanmovies.tv.ui.screens.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.sumanonline.sumanmovies.tv.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.tv.data.models.Episode
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaSegment
import com.sumanonline.sumanmovies.tv.data.models.MediaSegmentType
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.StreamSource
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
enum class TvVideoResizeMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FILL("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL)
}

enum class TvPlayerOverlayMode {
    NONE,
    STANDARD_CONTROLS,
    UP_INFO_EPISODES,
    DOWN_SETTINGS_DRAWER,
    LIVE_CHANNELS_DRAWER
}

data class TvSeekPreviewState(
    val isVisible: Boolean = false,
    val targetPositionMs: Long = 0L,
    val thumbnail: Bitmap? = null,
    val speedMultiplier: Int = 0,
    val isForward: Boolean = true
)

data class TvPlayerUiState(
    val title: String = "",
    val subtitle: String = "",
    val mediaId: String = "",
    val mediaType: MediaType = MediaType.MOVIE,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val isLiveTv: Boolean = false,
    val currentServer: StreamingServer = StreamingServer.MOVIEBOX,
    val availableStreams: List<StreamSource> = emptyList(),
    val activeStream: StreamSource? = null,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val episodes: List<Episode> = emptyList(),
    val liveChannels: List<TvChannel> = emptyList(),
    val currentChannel: TvChannel? = null,
    val zapBannerChannel: TvChannel? = null,
    val isResolving: Boolean = true,
    val resolveError: String? = null,
    val overlayMode: TvPlayerOverlayMode = TvPlayerOverlayMode.STANDARD_CONTROLS,
    val skipSegments: List<MediaSegment> = emptyList(),
    val activeSkipSegment: MediaSegment? = null,
    val nextEpisodeCountdownSec: Int? = null,
    val isMuted: Boolean = false,
    val videoResizeMode: TvVideoResizeMode = TvVideoResizeMode.FIT,
    val subtitleFontSizeSp: Float = 20f,
    val seekPreview: TvSeekPreviewState = TvSeekPreviewState()
)

class TvPlayerViewModel(
    private val context: Context,
    private val repository: MediaRepository,
    private val preferencesManager: AppPreferencesManager
) : ViewModel() {

    val playerManager = ExoPlayerManager(context)

    private val _uiState = MutableStateFlow(TvPlayerUiState())
    val uiState: StateFlow<TvPlayerUiState> = _uiState.asStateFlow()

    private val frameCache = LruCache<Long, Bitmap>(24)
    private var frameJob: Job? = null
    private var nextEpisodeCountdownJob: Job? = null
    private var zapBannerJob: Job? = null
    private var progressTickJob: Job? = null
    private var overlayHideJob: Job? = null
    private var holdSeekJob: Job? = null
    private var vodLoadJob: Job? = null
    private var liveLoadJob: Job? = null
    private var seekPreviewHideJob: Job? = null
    private var holdSeekForward: Boolean = true
    private var holdScrubPosMs: Long = 0L
    private var lastAutoSkippedId: String? = null
    private var currentMediaItem: MediaItem? = null
    private var wasPlaying: Boolean = false
    @Volatile
    private var isReleased = false

    init {
        observePlayback()
    }

    private fun observePlayback() {
        viewModelScope.launch {
            playerManager.playbackState.collectLatest { pb ->
                val state = _uiState.value
                val pos = pb.currentPositionMs
                val dur = pb.durationMs

                if (pb.isPlaying && !wasPlaying && state.overlayMode == TvPlayerOverlayMode.STANDARD_CONTROLS) {
                    scheduleAutoHideOverlay()
                }
                wasPlaying = pb.isPlaying

                val matchingSegment = state.skipSegments.firstOrNull { seg ->
                    seg.contains(pos)
                }
                if (matchingSegment != state.activeSkipSegment) {
                    _uiState.value = _uiState.value.copy(activeSkipSegment = matchingSegment)
                }

                if (matchingSegment != null && lastAutoSkippedId != "${matchingSegment.type}_${matchingSegment.startMs}") {
                    val shouldAutoSkip = when (matchingSegment.type) {
                        MediaSegmentType.INTRO, MediaSegmentType.RECAP -> preferencesManager.autoSkipIntro.value
                        MediaSegmentType.CREDITS -> preferencesManager.autoSkipCredits.value
                        else -> false
                    }
                    if (shouldAutoSkip) {
                        lastAutoSkippedId = "${matchingSegment.type}_${matchingSegment.startMs}"
                        skipActiveSegment()
                    }
                }

                if (!state.isLiveTv && pb.isEnded && hasNextEpisode()) {
                    if (preferencesManager.autoPlayNextEpisode.value && nextEpisodeCountdownJob == null) {
                        startNextEpisodeCountdown()
                    }
                } else if (!pb.isEnded && dur > 0L && !state.isLiveTv) {
                    val remaining = dur - pos
                    if (remaining in 1L..15_000L && hasNextEpisode() &&
                        preferencesManager.autoPlayNextEpisode.value && nextEpisodeCountdownJob == null
                    ) {
                        startNextEpisodeCountdown()
                    }
                }
            }
        }

        progressTickJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                playerManager.updatePosition()
                val pb = playerManager.playbackState.value
                if (pb.isPlaying && pb.durationMs > 0L && !_uiState.value.isLiveTv) {
                    persistProgress(pb.currentPositionMs, pb.durationMs, completed = false)
                }
            }
        }
    }

    fun initializeMedia(
        mediaId: String,
        title: String,
        mediaType: MediaType,
        posterUrl: String?,
        backdropUrl: String?,
        serverId: String?,
        directStreamUrl: String?,
        seasonNumber: Int?,
        episodeNumber: Int?,
        isLiveTv: Boolean,
        channelId: String?
    ) {
        val server = StreamingServer.fromId(serverId ?: repository.getSelectedServer(mediaId).id)
        val item = MediaItem(
            id = mediaId,
            title = title,
            mediaType = mediaType,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl
        )
        currentMediaItem = item

        _uiState.value = _uiState.value.copy(
            title = title,
            mediaId = mediaId,
            mediaType = mediaType,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            logoUrl = null,
            isLiveTv = isLiveTv,
            currentServer = server,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            subtitle = if (seasonNumber != null && episodeNumber != null) {
                "Season $seasonNumber • Episode $episodeNumber"
            } else if (isLiveTv) {
                "Live TV"
            } else {
                mediaType.name
            }
        )

        if (isLiveTv) {
            loadLiveTvPlayback(channelId, directStreamUrl, title)
        } else {
            loadVodPlayback(item, server, directStreamUrl, seasonNumber, episodeNumber)
        }
    }

    private fun loadLiveTvPlayback(channelId: String?, directStreamUrl: String?, title: String) {
        liveLoadJob?.cancel()
        vodLoadJob?.cancel()
        liveLoadJob = viewModelScope.launch {
            playerManager.clearError()
            _uiState.value = _uiState.value.copy(isResolving = true, resolveError = null)
            val channels = runCatching { repository.getLiveChannels() }.getOrDefault(emptyList())
            val selected = channels.firstOrNull { it.id == channelId }
                ?: channels.firstOrNull { it.streamUrl == directStreamUrl }
                ?: TvChannel(
                    id = channelId ?: "live_custom",
                    name = title,
                    streamUrl = directStreamUrl.orEmpty()
                )

            _uiState.value = _uiState.value.copy(
                liveChannels = channels,
                currentChannel = selected,
                title = selected.name,
                subtitle = selected.groupTitle ?: "Live TV",
                isResolving = false
            )

            if (selected.streamUrl.isNotBlank()) {
                val stream = selected.toStreamSource()
                _uiState.value = _uiState.value.copy(
                    activeStream = stream,
                    availableStreams = listOf(stream)
                )
                playerManager.prepareStream(stream = stream, subtitles = emptyList(), startPositionMs = 0L)
            } else {
                _uiState.value = _uiState.value.copy(resolveError = "Channel stream URL unavailable.")
            }
        }
    }

    private fun loadVodPlayback(
        item: MediaItem,
        preferredServer: StreamingServer,
        directStreamUrl: String?,
        seasonNumber: Int?,
        episodeNumber: Int?
    ) {
        vodLoadJob?.cancel()
        liveLoadJob?.cancel()
        vodLoadJob = viewModelScope.launch {
            playerManager.clearError()
            _uiState.value = _uiState.value.copy(isResolving = true, resolveError = null)
            nextEpisodeCountdownJob?.cancel()
            nextEpisodeCountdownJob = null
            lastAutoSkippedId = null
            frameCache.evictAll()

            val resumePos = runCatching {
                val historyId = if (seasonNumber != null && episodeNumber != null) {
                    "${item.id}_s${seasonNumber}_e${episodeNumber}"
                } else {
                    item.id
                }
                val entry = repository.getWatchProgress(historyId) ?: repository.getLatestProgressForMedia(item.id)
                if (entry != null && !entry.isCompleted && entry.positionMs > 10_000L) entry.positionMs else 0L
            }.getOrDefault(0L)

            if (item.mediaType != MediaType.MOVIE && seasonNumber != null) {
                launch {
                    val eps = runCatching {
                        val tmdbId = repository.resolveTmdbId(
                            mediaId = item.id,
                            title = item.title,
                            mediaType = item.mediaType,
                            year = item.year
                        )
                        if (tmdbId != null && tmdbId > 0) {
                            repository.getSeasonEpisodes(tmdbId, seasonNumber)
                        } else {
                            repository.getSeasonEpisodesForMedia(item.id, seasonNumber)
                        }
                    }.getOrDefault(emptyList())
                    if (eps.isNotEmpty()) {
                        val currentEpTitle = eps.firstOrNull { it.episodeNumber == episodeNumber }?.title
                        _uiState.value = _uiState.value.copy(
                            episodes = eps,
                            episodeTitle = currentEpTitle ?: _uiState.value.episodeTitle
                        )
                    }
                }
            }

            launch {
                val logo = runCatching {
                    repository.fetchLogoUrlForMediaItem(
                        mediaId = item.id,
                        title = item.title,
                        mediaType = item.mediaType,
                        year = item.year
                    )
                }.getOrNull()
                if (!logo.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(logoUrl = logo)
                }
            }

            launch {
                val segments = runCatching {
                    repository.getSkipSegments(
                        mediaId = item.id,
                        title = item.title,
                        type = item.mediaType,
                        year = item.year?.takeIf { it.isNotBlank() },
                        seasonNumber = seasonNumber ?: 1,
                        episodeNumber = episodeNumber ?: 1
                    )
                }.getOrDefault(emptyList())
                _uiState.value = _uiState.value.copy(skipSegments = segments)
            }

            if (!directStreamUrl.isNullOrBlank()) {
                val directFormat = when {
                    directStreamUrl.contains(".m3u8", ignoreCase = true) || directStreamUrl.contains("/range/") -> "HLS"
                    directStreamUrl.contains(".mpd", ignoreCase = true) -> "DASH"
                    else -> "mp4"
                }
                val directHeaders = if (preferredServer == StreamingServer.PLAY4U) {
                    mapOf(
                        "Referer" to "https://play4u.org/",
                        "Origin" to "https://play4u.org"
                    )
                } else {
                    emptyMap()
                }
                val direct = StreamSource(
                    quality = "Auto",
                    format = directFormat,
                    url = directStreamUrl,
                    label = "${preferredServer.displayName} Direct",
                    provider = preferredServer.id,
                    headers = directHeaders
                )
                _uiState.value = _uiState.value.copy(
                    isResolving = false,
                    activeStream = direct,
                    availableStreams = listOf(direct)
                )
                playerManager.prepareStream(direct, emptyList(), startPositionMs = resumePos)
                scheduleAutoHideOverlay()
                return@launch
            }

            val serversToTry = listOf(preferredServer) + StreamingServer.entries.filter { it != preferredServer }.take(4)
            var resolvedStreams: List<StreamSource> = emptyList()
            var resolvedSubtitles: List<SubtitleTrack> = emptyList()
            var activeServer = preferredServer

            val isMovie = item.mediaType == MediaType.MOVIE
            for (candidate in serversToTry) {
                val result = runCatching {
                    repository.resolveServer(
                        server = candidate,
                        title = item.title,
                        season = if (isMovie) 0 else (seasonNumber ?: 1),
                        episode = if (isMovie) 0 else (episodeNumber ?: 1),
                        providerId = item.id,
                        releaseYear = item.year?.takeIf { it.isNotBlank() }
                    )
                }.getOrNull()
                if (result != null && result.streams.isNotEmpty()) {
                    resolvedStreams = result.streams
                    resolvedSubtitles = result.subtitles
                    activeServer = candidate
                    break
                }
            }

            if (resolvedStreams.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isResolving = false,
                    resolveError = "No playable stream found across available servers."
                )
                return@launch
            }

            val chosen = pickBestStream(resolvedStreams) ?: resolvedStreams.first()
            _uiState.value = _uiState.value.copy(
                isResolving = false,
                currentServer = activeServer,
                availableStreams = resolvedStreams,
                activeStream = chosen,
                subtitles = resolvedSubtitles
            )
            playerManager.prepareStream(chosen, resolvedSubtitles, startPositionMs = resumePos)
            scheduleAutoHideOverlay()
        }
    }

    private fun pickBestStream(streams: List<StreamSource>): StreamSource? {
        val supports4k = com.sumanonline.sumanmovies.tv.util.DeviceCapabilities.supports4KHevc()
        val fullStreams = streams.filter { it.sourceQualityTag != "Preview" }
        val candidates = fullStreams.ifEmpty { streams }
        return if (!supports4k) {
            candidates.firstOrNull { it.quality.contains("1080") || it.category == "1080p" }
                ?: candidates.firstOrNull { !it.quality.contains("2160") && !it.quality.contains("4k", ignoreCase = true) }
                ?: candidates.firstOrNull()
        } else {
            candidates.firstOrNull()
        }
    }

    fun switchStream(stream: StreamSource) {
        val currentPos = playerManager.playbackState.value.currentPositionMs
        playerManager.clearError()
        _uiState.value = _uiState.value.copy(activeStream = stream, resolveError = null)
        playerManager.prepareStream(stream, _uiState.value.subtitles, startPositionMs = currentPos)
    }

    fun retryCurrentPlayback() {
        val state = _uiState.value
        if (state.isLiveTv) {
            val ch = state.currentChannel
            if (ch != null) {
                switchToChannel(ch)
            } else {
                loadLiveTvPlayback(null, state.activeStream?.url, state.title)
            }
        } else {
            switchServer(state.currentServer)
        }
    }

    fun switchServer(server: StreamingServer) {
        val item = currentMediaItem ?: return
        repository.setSelectedServer(item.id, server)
        loadVodPlayback(
            item = item,
            preferredServer = server,
            directStreamUrl = null,
            seasonNumber = _uiState.value.seasonNumber,
            episodeNumber = _uiState.value.episodeNumber
        )
    }

    fun playEpisode(episode: Episode) {
        val item = currentMediaItem ?: return
        nextEpisodeCountdownJob?.cancel()
        nextEpisodeCountdownJob = null
        _uiState.value = _uiState.value.copy(
            seasonNumber = episode.seasonNumber,
            episodeNumber = episode.episodeNumber,
            episodeTitle = episode.title,
            subtitle = "Season ${episode.seasonNumber} • Episode ${episode.episodeNumber} • ${episode.title}",
            nextEpisodeCountdownSec = null,
            overlayMode = TvPlayerOverlayMode.STANDARD_CONTROLS
        )
        loadVodPlayback(
            item = item,
            preferredServer = _uiState.value.currentServer,
            directStreamUrl = null,
            seasonNumber = episode.seasonNumber,
            episodeNumber = episode.episodeNumber
        )
    }

    fun zapChannel(delta: Int) {
        val channels = _uiState.value.liveChannels
        if (channels.isEmpty()) return
        val currentIdx = channels.indexOfFirst { it.id == _uiState.value.currentChannel?.id }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + channels.size) % channels.size
        switchToChannel(channels[nextIdx])
    }

    fun switchToChannel(channel: TvChannel) {
        val stream = channel.toStreamSource()
        playerManager.clearError()
        _uiState.value = _uiState.value.copy(
            currentChannel = channel,
            zapBannerChannel = channel,
            title = channel.name,
            subtitle = channel.groupTitle ?: "Live TV",
            activeStream = stream,
            availableStreams = listOf(stream),
            resolveError = null
        )
        playerManager.prepareStream(stream, emptyList(), startPositionMs = 0L)
        zapBannerJob?.cancel()
        zapBannerJob = viewModelScope.launch {
            delay(3_200L)
            _uiState.value = _uiState.value.copy(zapBannerChannel = null)
        }
    }

    fun skipActiveSegment() {
        val seg = _uiState.value.activeSkipSegment ?: return
        val dur = playerManager.playbackState.value.durationMs
        val targetMs = seg.targetPosition(dur)
        playerManager.seekTo(targetMs)
        _uiState.value = _uiState.value.copy(activeSkipSegment = null)
    }

    fun hasNextEpisode(): Boolean {
        val eps = _uiState.value.episodes
        val curEp = _uiState.value.episodeNumber ?: return false
        return eps.any { it.episodeNumber == curEp + 1 }
    }

    fun playNextEpisodeNow() {
        val eps = _uiState.value.episodes
        val curEp = _uiState.value.episodeNumber ?: return
        val next = eps.firstOrNull { it.episodeNumber == curEp + 1 } ?: return
        playEpisode(next)
    }

    fun cancelNextEpisodeCountdown() {
        nextEpisodeCountdownJob?.cancel()
        nextEpisodeCountdownJob = null
        _uiState.value = _uiState.value.copy(nextEpisodeCountdownSec = null)
    }

    private fun startNextEpisodeCountdown() {
        nextEpisodeCountdownJob?.cancel()
        nextEpisodeCountdownJob = viewModelScope.launch {
            for (sec in 10 downTo 1) {
                _uiState.value = _uiState.value.copy(nextEpisodeCountdownSec = sec)
                delay(1_000L)
            }
            _uiState.value = _uiState.value.copy(nextEpisodeCountdownSec = null)
            playNextEpisodeNow()
        }
    }

    fun setOverlayMode(mode: TvPlayerOverlayMode) {
        _uiState.value = _uiState.value.copy(overlayMode = mode)
        if (mode == TvPlayerOverlayMode.STANDARD_CONTROLS) {
            scheduleAutoHideOverlay()
        } else {
            overlayHideJob?.cancel()
        }
    }

    fun toggleOverlay() {
        val next = if (_uiState.value.overlayMode == TvPlayerOverlayMode.NONE) {
            TvPlayerOverlayMode.STANDARD_CONTROLS
        } else {
            TvPlayerOverlayMode.NONE
        }
        setOverlayMode(next)
    }

    fun scheduleAutoHideOverlay() {
        overlayHideJob?.cancel()
        overlayHideJob = viewModelScope.launch {
            delay(4_000L)
            if (_uiState.value.overlayMode == TvPlayerOverlayMode.STANDARD_CONTROLS &&
                playerManager.playbackState.value.isPlaying
            ) {
                _uiState.value = _uiState.value.copy(
                    overlayMode = TvPlayerOverlayMode.NONE,
                    seekPreview = TvSeekPreviewState()
                )
            }
        }
    }

    fun toggleMute() {
        val muted = playerManager.toggleMute()
        _uiState.value = _uiState.value.copy(isMuted = muted)
    }

    fun cycleVideoResizeMode() {
        val modes = TvVideoResizeMode.entries
        val next = modes[(_uiState.value.videoResizeMode.ordinal + 1) % modes.size]
        _uiState.value = _uiState.value.copy(videoResizeMode = next)
        scheduleAutoHideOverlay()
    }

    fun restartPlayback() {
        playerManager.seekTo(0L)
        playerManager.play()
        scheduleAutoHideOverlay()
    }

    fun adjustSubtitleFontSize(delta: Float) {
        val updated = (_uiState.value.subtitleFontSizeSp + delta).coerceIn(14f, 34f)
        _uiState.value = _uiState.value.copy(subtitleFontSizeSp = updated)
    }

    fun previewSeekAt(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        val bucketSec = clamped / 10_000L
        val cached = frameCache.get(bucketSec)
        _uiState.value = _uiState.value.copy(
            seekPreview = TvSeekPreviewState(
                isVisible = true,
                targetPositionMs = clamped,
                thumbnail = cached
            )
        )
        scheduleAutoHideOverlay()

        val streamUrl = _uiState.value.activeStream?.url ?: return
        if (cached != null || streamUrl.contains(".m3u8", ignoreCase = true) || _uiState.value.isLiveTv) {
            return
        }

        frameJob?.cancel()
        frameJob = viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        val headers = _uiState.value.activeStream?.headers.orEmpty()
                        retriever.setDataSource(streamUrl, headers)
                        retriever.getFrameAtTime(clamped * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        retriever.release()
                    }
                }.getOrNull()
            }
            if (bitmap != null) {
                frameCache.put(bucketSec, bitmap)
                if (_uiState.value.seekPreview.isVisible) {
                    _uiState.value = _uiState.value.copy(
                        seekPreview = _uiState.value.seekPreview.copy(thumbnail = bitmap)
                    )
                }
            }
        }
    }

    fun hideSeekPreview() {
        _uiState.value = _uiState.value.copy(seekPreview = TvSeekPreviewState())
    }

    fun isHoldSeeking(): Boolean = holdSeekJob?.isActive == true

    fun stepSeek(deltaMs: Long) {
        if (_uiState.value.isLiveTv) return
        val pb = playerManager.playbackState.value
        if (pb.durationMs <= 0L) return
        val basePos = if (_uiState.value.seekPreview.isVisible) {
            _uiState.value.seekPreview.targetPositionMs
        } else {
            pb.currentPositionMs
        }
        val target = (basePos + deltaMs).coerceIn(0L, pb.durationMs)
        previewSeekAt(target)
        playerManager.seekTo(target)
        scheduleAutoHideOverlay()
        seekPreviewHideJob?.cancel()
        seekPreviewHideJob = viewModelScope.launch {
            delay(1_200L)
            if (!isHoldSeeking()) {
                hideSeekPreview()
            }
        }
    }

    fun startHoldSeek(forward: Boolean) {
        if (_uiState.value.isLiveTv) return
        if (holdSeekJob?.isActive == true && holdSeekForward == forward) return
        val pb = playerManager.playbackState.value
        if (pb.durationMs <= 0L) return
        holdSeekJob?.cancel()
        seekPreviewHideJob?.cancel()
        holdSeekForward = forward
        overlayHideJob?.cancel()

        val maxDur = pb.durationMs
        holdScrubPosMs = if (_uiState.value.seekPreview.isVisible) {
            _uiState.value.seekPreview.targetPositionMs
        } else {
            pb.currentPositionMs
        }

        _uiState.value = _uiState.value.copy(overlayMode = TvPlayerOverlayMode.STANDARD_CONTROLS)

        val startedAtMs = System.currentTimeMillis()
        holdSeekJob = viewModelScope.launch {
            while (true) {
                val elapsed = System.currentTimeMillis() - startedAtMs
                val multiplier = when {
                    elapsed < 1_200L -> 2
                    elapsed < 2_600L -> 4
                    elapsed < 4_200L -> 8
                    else -> 16
                }
                val step = (if (forward) 1L else -1L) * multiplier * 1_000L
                holdScrubPosMs = (holdScrubPosMs + step).coerceIn(0L, maxDur)
                previewSeekAt(holdScrubPosMs)
                _uiState.value = _uiState.value.copy(
                    seekPreview = _uiState.value.seekPreview.copy(
                        speedMultiplier = multiplier,
                        isForward = forward
                    )
                )
                delay(120L)
            }
        }
    }

    fun stopHoldSeek() {
        val job = holdSeekJob ?: return
        if (!job.isActive) {
            holdSeekJob = null
            return
        }
        job.cancel()
        holdSeekJob = null
        playerManager.seekTo(holdScrubPosMs)
        _uiState.value = _uiState.value.copy(seekPreview = TvSeekPreviewState())
        scheduleAutoHideOverlay()
    }

    private fun persistProgress(positionMs: Long, durationMs: Long, completed: Boolean) {
        val item = currentMediaItem ?: return
        val isMovie = item.mediaType == MediaType.MOVIE
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveWatchProgress(
                    mediaId = item.id,
                    title = item.title,
                    mediaType = item.mediaType,
                    posterUrl = item.posterUrl,
                    season = if (isMovie) 0 else (_uiState.value.seasonNumber ?: 1),
                    episode = if (isMovie) 0 else (_uiState.value.episodeNumber ?: 1),
                    positionMs = positionMs,
                    durationMs = durationMs,
                    backdropUrl = item.backdropUrl
                )
            }
        }
    }

    fun pausePlayback() {
        if (!isReleased) {
            playerManager.pause()
        }
    }

    fun stopAndRelease() {
        if (isReleased) return
        isReleased = true
        val pb = playerManager.playbackState.value
        if (pb.durationMs > 0L && !_uiState.value.isLiveTv) {
            persistProgress(pb.currentPositionMs, pb.durationMs, pb.isEnded)
        }
        progressTickJob?.cancel()
        nextEpisodeCountdownJob?.cancel()
        zapBannerJob?.cancel()
        frameJob?.cancel()
        overlayHideJob?.cancel()
        holdSeekJob?.cancel()
        vodLoadJob?.cancel()
        liveLoadJob?.cancel()
        seekPreviewHideJob?.cancel()
        playerManager.release()
    }

    override fun onCleared() {
        super.onCleared()
        stopAndRelease()
    }
}
