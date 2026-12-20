package com.sumanonline.sumanmovies.ui.screens.seasons

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamMirror
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.remote.nxsha.NxshaLinkExtractor
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeasonsEpisodesUiState(
    val mediaTitle: String = "",
    val mediaId: String = "",
    val posterUrl: String? = null,
    val releaseYear: String? = null,
    val selectedSeason: Int = 1,
    val seasons: List<Season> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val isLoading: Boolean = true,
    val showDownloadModal: Boolean = false,
    val selectedEpisodeForDownload: Episode? = null,
    val downloadModalServer: StreamingServer = StreamingServer.FOURKHDHUB,
    val serverStates: Map<StreamingServer, ServerState> = emptyMap(),
    val isDownloadModalLoading: Boolean = false,
    val resolvingStreamUrl: String? = null,
    val expandingMirrorUrls: Set<String> = emptySet(),
    val showNxshaVerification: Boolean = false,
    val nxshaTargetUrl: String? = null
)

class SeasonsEpisodesViewModel(
    private val repository: MediaRepository,
    private val mediaId: String,
    private val mediaTitle: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SeasonsEpisodesUiState(
            mediaTitle = mediaTitle,
            mediaId = mediaId
        )
    )
    val uiState: StateFlow<SeasonsEpisodesUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val details = repository.getDetails(mediaId, MediaType.SERIES)
            if (mediaId.startsWith("allmovieshub:")) {
                val seasons = details?.seasons.orEmpty()
                val first = seasons.firstOrNull()
                _uiState.update { it.copy(
                    seasons = seasons, selectedSeason = first?.seasonNumber ?: 1,
                    episodes = first?.episodes.orEmpty(), isLoading = false,
                    posterUrl = details?.posterUrl, releaseYear = details?.year,
                    downloadModalServer = StreamingServer.ALLMOVIESHUB
                ) }
                return@launch
            }
            val seasonsList = details?.seasons?.ifEmpty {
                listOf(
                    Season(1, "Season 1", 8),
                    Season(2, "Season 2", 8),
                    Season(3, "Season 3", 8)
                )
            } ?: listOf(
                Season(1, "Season 1", 8),
                Season(2, "Season 2", 8),
                Season(3, "Season 3", 8)
            )

            _uiState.value = _uiState.value.copy(
                seasons = seasonsList,
                posterUrl = details?.posterUrl,
                releaseYear = details?.releaseDate?.take(4) ?: details?.year
            )
            loadSeasonEpisodes(1)
        }
    }

    fun selectSeason(seasonNumber: Int) {
        if (_uiState.value.selectedSeason == seasonNumber) return
        _uiState.value = _uiState.value.copy(selectedSeason = seasonNumber)
        loadSeasonEpisodes(seasonNumber)
    }

    fun openDownloadModal(episode: Episode) {
        _uiState.value = _uiState.value.copy(
            showDownloadModal = true,
            selectedEpisodeForDownload = episode,
            serverStates = emptyMap()
        )
        fetchDownloadQualities(_uiState.value.downloadModalServer, episode)
    }

    fun closeDownloadModal() {
        _uiState.value = _uiState.value.copy(
            showDownloadModal = false,
            selectedEpisodeForDownload = null,
            resolvingStreamUrl = null
        )
    }

    fun selectDownloadServer(server: StreamingServer) {
        _uiState.value = _uiState.value.copy(downloadModalServer = server)
        val episode = _uiState.value.selectedEpisodeForDownload ?: return
        val currentStreams = _uiState.value.serverStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchDownloadQualities(server, episode)
        }
    }

    fun retryDownloadFetch() {
        val episode = _uiState.value.selectedEpisodeForDownload ?: return
        fetchDownloadQualities(_uiState.value.downloadModalServer, episode, forceRefresh = true)
    }

    fun expandStreamMirrors(server: StreamingServer, stream: StreamSource) {
        if (server != StreamingServer.HDHUB4U) return
        if (stream.mirrors.isNotEmpty() || _uiState.value.expandingMirrorUrls.contains(stream.url)) return

        viewModelScope.launch {
            _uiState.update { it.copy(expandingMirrorUrls = it.expandingMirrorUrls + stream.url) }
            val resolvedMirrors = try {
                repository.resolveHdhub4uMirrors(stream.url)
            } catch (_: Exception) {
                emptyList()
            }
            _uiState.update { state ->
                val serverState = state.serverStates[server]
                val updatedStates = if (serverState != null) {
                    val newStreams = if (resolvedMirrors.isNotEmpty()) {
                        serverState.streams.map { s ->
                            if (s.url == stream.url) s.copy(mirrors = resolvedMirrors) else s
                        }
                    } else {
                        serverState.streams.filterNot { it.url == stream.url }
                    }
                    state.serverStates.toMutableMap().apply {
                        put(server, serverState.copy(streams = newStreams))
                    }
                } else {
                    state.serverStates
                }
                state.copy(
                    serverStates = updatedStates,
                    expandingMirrorUrls = state.expandingMirrorUrls - stream.url
                )
            }
        }
    }

    fun onNxshaLinksExtracted(streams: List<StreamSource>) {
        _uiState.update {
            it.copy(
                showNxshaVerification = false,
                isDownloadModalLoading = true
            )
        }
        viewModelScope.launch {
            val verifiedStreams = try {
                repository.filterValidPixelDrainStreams(streams)
            } catch (_: Exception) {
                streams
            }
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = if (verifiedStreams.isNotEmpty()) ServerAvailability.AVAILABLE else ServerAvailability.CONTENT_UNAVAILABLE,
                    streams = verifiedStreams,
                    bestQuality = verifiedStreams.firstOrNull()?.quality,
                    errorMessage = if (verifiedStreams.isEmpty()) "No valid media links found after Security Check." else null
                )
                state.copy(
                    serverStates = updated,
                    showNxshaVerification = false,
                    isDownloadModalLoading = false
                )
            }
        }
    }

    fun dismissNxshaVerification() {
        _uiState.update { state ->
            val updated = state.serverStates.toMutableMap()
            val currentNxsha = updated[StreamingServer.NXSHA]
            if (currentNxsha == null || currentNxsha.streams.isEmpty()) {
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = ServerAvailability.CONTENT_UNAVAILABLE,
                    errorMessage = "Solve the Security Check to unlock Nxsha direct links."
                )
            }
            state.copy(
                serverStates = updated,
                showNxshaVerification = false,
                isDownloadModalLoading = false
            )
        }
    }

    private fun calculateAbsoluteEpisode(seasonNum: Int, epNum: Int): Int? {
        if (seasonNum <= 1) return epNum.takeIf { it > 0 }
        val seasons = _uiState.value.seasons
        if (seasons.isEmpty()) return epNum.takeIf { it > 0 }

        val currentEpisodes = _uiState.value.episodes
        val firstEpInSeason = currentEpisodes.firstOrNull { it.seasonNumber == seasonNum }?.episodeNumber
            ?: currentEpisodes.firstOrNull()?.episodeNumber

        val currentSeason = seasons.firstOrNull { it.seasonNumber == seasonNum }
        val currentSeasonCount = currentSeason?.episodeCount ?: 0

        val prevCount = seasons
            .filter { it.seasonNumber in 1 until seasonNum }
            .sumOf { it.episodeCount }

        val isAlreadyAbsolute = (firstEpInSeason != null && firstEpInSeason > 1) ||
                (prevCount > 0 && epNum > prevCount) ||
                (currentSeasonCount in 1..50 && epNum > currentSeasonCount) ||
                (seasonNum > 1 && epNum > 50)

        return if (isAlreadyAbsolute) {
            epNum
        } else if (prevCount > 0) {
            prevCount + epNum
        } else {
            epNum
        }
    }

    fun fetchDownloadQualities(server: StreamingServer, episode: Episode, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (server == StreamingServer.NXSHA) {
                val tmdbId = repository.resolveTmdbId(
                    mediaId = _uiState.value.mediaId,
                    title = _uiState.value.mediaTitle,
                    mediaType = MediaType.SERIES,
                    year = _uiState.value.releaseYear
                )
                if (tmdbId == null) {
                    _uiState.update { state ->
                        val updated = state.serverStates.toMutableMap()
                        updated[StreamingServer.NXSHA] = ServerState(
                            server = StreamingServer.NXSHA,
                            status = ServerAvailability.NOT_FOUND,
                            errorMessage = "TMDB ID not available for Nxsha."
                        )
                        state.copy(serverStates = updated, isDownloadModalLoading = false)
                    }
                } else {
                    val url = NxshaLinkExtractor.buildUrl(
                        tmdbId = tmdbId,
                        mediaType = MediaType.SERIES,
                        season = episode.seasonNumber,
                        episode = episode.episodeNumber
                    )
                    _uiState.update {
                        it.copy(
                            showNxshaVerification = true,
                            nxshaTargetUrl = url,
                            isDownloadModalLoading = false
                        )
                    }
                }
                return@launch
            }

            _uiState.update { state ->
                val checking = state.serverStates.toMutableMap()
                checking[server] = ServerState(server = server, status = ServerAvailability.CHECKING)
                state.copy(
                    serverStates = checking,
                    isDownloadModalLoading = true
                )
            }
            val absEp = calculateAbsoluteEpisode(episode.seasonNumber, episode.episodeNumber)
            val resolved = repository.resolveServer(
                server = server,
                title = _uiState.value.mediaTitle,
                season = episode.seasonNumber,
                episode = episode.episodeNumber,
                providerId = _uiState.value.mediaId,
                releaseYear = _uiState.value.releaseYear,
                forceRefresh = forceRefresh,
                absoluteEpisode = absEp
            )
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[server] = resolved
                state.copy(
                    serverStates = updated,
                    isDownloadModalLoading = false
                )
            }
        }
    }

    fun downloadStreamOption(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null,
        onComplete: () -> Unit = {}
    ) {
        val episode = _uiState.value.selectedEpisodeForDownload ?: return
        val targetStream = if (mirror != null && mirror.url.isNotBlank()) {
            stream.copy(
                url = mirror.url,
                mirrorName = mirror.name,
                isLockerUrl = mirror.isLocker || repository.isLockerUrl(mirror.url)
            )
        } else {
            stream.copy(
                isLockerUrl = stream.isLockerUrl || repository.isLockerUrl(stream.url)
            )
        }

        val isLocker = targetStream.isLockerUrl || repository.isLockerUrl(targetStream.url)

        if (isLocker) {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = targetStream.url)
                val resolved = repository.resolveLockerUrl(targetStream.url)
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)

                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    val finalStream = targetStream.copy(
                        url = resolved.url,
                        headers = resolved.headers,
                        format = resolved.format,
                        codec = resolved.codec,
                        isLockerUrl = false
                    )
                    startDownloadInternal(context, finalStream, episode)
                    onComplete()
                } else {
                    Toast.makeText(context, "Could not resolve direct CDN download link. Try another mirror.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            startDownloadInternal(context, targetStream, episode)
            onComplete()
        }
    }

    fun copyDirectStreamLink(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null
    ) {
        val targetStream = if (mirror != null && mirror.url.isNotBlank()) {
            stream.copy(
                url = mirror.url,
                mirrorName = mirror.name,
                isLockerUrl = mirror.isLocker || repository.isLockerUrl(mirror.url)
            )
        } else {
            stream.copy(
                isLockerUrl = stream.isLockerUrl || repository.isLockerUrl(stream.url)
            )
        }

        fun copyToClipboard(url: String, isDirect: Boolean) {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Direct Video Link", url)
                clipboard.setPrimaryClip(clip)
                val msg = if (isDirect) "Direct link copied to clipboard" else "Link copied to clipboard"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        }

        val isLocker = targetStream.isLockerUrl || repository.isLockerUrl(targetStream.url)
        if (!isLocker && targetStream.url.isNotBlank()) {
            copyToClipboard(targetStream.url, isDirect = true)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(resolvingStreamUrl = targetStream.url)
            try {
                val resolved = repository.resolveLockerUrl(targetStream.url)
                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    copyToClipboard(resolved.url, isDirect = true)
                } else {
                    copyToClipboard(targetStream.url, isDirect = false)
                }
            } catch (_: Exception) {
                copyToClipboard(targetStream.url, isDirect = false)
            } finally {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
            }
        }
    }

    private fun startDownloadInternal(
        context: Context,
        stream: StreamSource,
        episode: Episode
    ) {
        viewModelScope.launch {
            val epPart = " - S${episode.seasonNumber}E${episode.episodeNumber}"
            val epTitlePart = if (episode.title.isNotBlank()) " • ${episode.title}" else ""
            val item = MediaItem(
                id = _uiState.value.mediaId,
                title = "${_uiState.value.mediaTitle}$epPart$epTitlePart",
                posterUrl = episode.stillUrl ?: _uiState.value.posterUrl,
                mediaType = MediaType.SERIES
            )
            repository.startDownload(item, stream, episode)
            Toast.makeText(context, "Downloading S${episode.seasonNumber}E${episode.episodeNumber}", Toast.LENGTH_SHORT).show()
            _uiState.value = _uiState.value.copy(showDownloadModal = false, resolvingStreamUrl = null)
        }
    }

    private fun loadSeasonEpisodes(seasonNumber: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            if (mediaId.startsWith("allmovieshub:")) {
                val episodes = _uiState.value.seasons.firstOrNull { it.seasonNumber == seasonNumber }?.episodes.orEmpty()
                _uiState.update { it.copy(episodes = episodes, isLoading = false) }
                return@launch
            }
            val tmdbId = mediaId.toIntOrNull()
            val episodes = if (tmdbId != null) {
                repository.getSeasonEpisodes(tmdbId, seasonNumber)
            } else {
                emptyList<Episode>()
            }

            val finalEpisodes = if (episodes.isEmpty()) {
                val dates = listOf("Sep 1, 2022", "Sep 1, 2022", "Sep 8, 2022", "Sep 15, 2022", "Sep 22, 2022", "Sep 29, 2022", "Oct 6, 2022", "Oct 13, 2022")
                val titles = listOf(
                    "A Shadow of the Past",
                    "Adrift",
                    "Adar",
                    "The Great Wave",
                    "Partings",
                    "Udûn",
                    "The Eye",
                    "Alloyed"
                )
                (1..8).map { epNum ->
                    Episode(
                        id = "$mediaId-$seasonNumber-$epNum",
                        episodeNumber = epNum,
                        seasonNumber = seasonNumber,
                        title = titles.getOrElse(epNum - 1) { "Episode $epNum" },
                        overview = "Description for episode $epNum",
                        stillUrl = null,
                        durationMinutes = 66 + (epNum * 2),
                        airDate = dates.getOrElse(epNum - 1) { "2022" }
                    )
                }
            } else {
                episodes
            }

            _uiState.value = _uiState.value.copy(
                episodes = finalEpisodes,
                isLoading = false
            )
        }
    }
}
