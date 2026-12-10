package com.sumanonline.sumanmovies.cast

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.HlsSegmentFormat
import com.google.android.gms.cast.HlsVideoSegmentFormat
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.images.WebImage
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CastDeviceItem(
    val routeId: String,
    val name: String,
    val description: String?,
    val isSelected: Boolean,
    val isConnecting: Boolean
)

data class CastUiState(
    val isCastSupported: Boolean = false,
    val isDiscovering: Boolean = false,
    val devices: List<CastDeviceItem> = emptyList(),
    val isConnecting: Boolean = false,
    val isCasting: Boolean = false,
    val connectedDeviceName: String? = null,
    val castingTitle: String? = null,
    val remoteIsPlaying: Boolean = false,
    val remoteIsBuffering: Boolean = false,
    val remotePositionMs: Long = 0L,
    val remoteDurationMs: Long = 0L,
    val remoteVolume: Float = 1f,
    val remoteIsEnded: Boolean = false,
    val errorMessage: String? = null
)

class CastManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val proxyServer = CastStreamProxyServer(appContext)
    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _castState = MutableStateFlow(CastUiState())
    val castState: StateFlow<CastUiState> = _castState.asStateFlow()

    private var castContext: CastContext? = null
    private var mediaRouter: MediaRouter? = null
    private var routeSelector: MediaRouteSelector? = null
    private var activeSession: CastSession? = null
    private var activeRemoteClient: RemoteMediaClient? = null
    private var onSessionConnectedCallback: (() -> Unit)? = null
    private var onSessionEndedCallback: ((Long) -> Unit)? = null
    private var onProxyUnreachableCallback: (() -> Unit)? = null
    private var onMediaErrorCallback: (() -> Unit)? = null
    private var proxyWatchdogJob: Job? = null

    private val progressListener = RemoteMediaClient.ProgressListener { progressMs, durationMs ->
        val current = _castState.value
        _castState.value = current.copy(
            remotePositionMs = progressMs.coerceAtLeast(0L),
            remoteDurationMs = durationMs.coerceAtLeast(0L)
        )
    }

    private val remoteMediaCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            val client = activeRemoteClient ?: return
            val status = client.mediaStatus
            val playerState = status?.playerState ?: MediaStatus.PLAYER_STATE_UNKNOWN
            val idleReason = status?.idleReason ?: MediaStatus.IDLE_REASON_NONE
            val isPlaying = playerState == MediaStatus.PLAYER_STATE_PLAYING
            val isBuffering = playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                playerState == MediaStatus.PLAYER_STATE_LOADING
            val isEnded = playerState == MediaStatus.PLAYER_STATE_IDLE &&
                idleReason == MediaStatus.IDLE_REASON_FINISHED
            val isError = playerState == MediaStatus.PLAYER_STATE_IDLE &&
                idleReason == MediaStatus.IDLE_REASON_ERROR

            val pos = client.approximateStreamPosition.coerceAtLeast(0L)
            val dur = client.streamDuration.coerceAtLeast(0L)
            val vol = (activeSession?.volume ?: 1.0).toFloat().coerceIn(0f, 1f)

            val prev = _castState.value
            if (isPlaying || isError) {
                proxyWatchdogJob?.cancel()
            }
            _castState.value = prev.copy(
                remoteIsPlaying = isPlaying,
                remoteIsBuffering = if (isError) false else isBuffering,
                remotePositionMs = if (pos > 0L) pos else prev.remotePositionMs,
                remoteDurationMs = if (dur > 0L) dur else prev.remoteDurationMs,
                remoteVolume = vol,
                remoteIsEnded = isEnded,
                errorMessage = if (isError) "TV cannot play this stream format. Trying another source..." else prev.errorMessage
            )

            if (isError && prev.isCasting) {
                onMediaErrorCallback?.invoke()
            }

            val devName = prev.connectedDeviceName
            if (prev.isCasting && !devName.isNullOrBlank()) {
                CastForegroundService.startOrUpdate(
                    appContext,
                    devName,
                    prev.castingTitle ?: "SumanMovies",
                    isPlaying
                )
            }
        }

        override fun onMediaError(error: MediaError) {
            proxyWatchdogJob?.cancel()
            val prev = _castState.value
            _castState.value = prev.copy(
                remoteIsBuffering = false,
                remoteIsPlaying = false,
                errorMessage = error.reason ?: "TV rejected stream format (${error.detailedErrorCode ?: error.type})"
            )
            if (prev.isCasting) {
                onMediaErrorCallback?.invoke()
            }
        }
    }

    private val sessionManagerListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) {
            _castState.value = _castState.value.copy(
                isConnecting = true,
                errorMessage = null
            )
        }

        override fun onSessionStarted(session: CastSession, sessionId: String) {
            attachSession(session)
        }

        override fun onSessionStartFailed(session: CastSession, error: Int) {
            _castState.value = _castState.value.copy(
                isConnecting = false,
                isCasting = false,
                connectedDeviceName = null,
                errorMessage = "Unable to connect to Chromecast (code $error)"
            )
            CastForegroundService.stop(appContext)
        }

        override fun onSessionEnding(session: CastSession) {}

        override fun onSessionEnded(session: CastSession, error: Int) {
            val lastPos = _castState.value.remotePositionMs
            detachSession()
            onSessionEndedCallback?.invoke(lastPos)
        }

        override fun onSessionResuming(session: CastSession, sessionId: String) {
            _castState.value = _castState.value.copy(isConnecting = true)
        }

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            attachSession(session)
        }

        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            detachSession()
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {}
    }

    private val mediaRouterCallback = object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshRoutes()
        }

        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshRoutes()
        }

        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) {
            refreshRoutes()
        }

        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            refreshRoutes()
        }

        override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            refreshRoutes()
        }
    }

    init {
        mainHandler.post { initializeCast() }
    }

    private fun initializeCast() {
        val availability = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(appContext)
        if (availability != ConnectionResult.SUCCESS) {
            _castState.value = _castState.value.copy(isCastSupported = false)
            return
        }
        try {
            val ctx = CastContext.getSharedInstance(appContext)
            castContext = ctx
            mediaRouter = MediaRouter.getInstance(appContext)
            routeSelector = ctx.mergedSelector
            ctx.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
            _castState.value = _castState.value.copy(isCastSupported = true)

            ctx.sessionManager.currentCastSession?.let { existing ->
                if (existing.isConnected) {
                    attachSession(existing)
                }
            }
            refreshRoutes()
        } catch (_: Exception) {
            _castState.value = _castState.value.copy(isCastSupported = false)
        }
    }

    fun setSessionCallbacks(
        onConnected: () -> Unit,
        onDisconnected: (lastPositionMs: Long) -> Unit,
        onProxyUnreachable: (() -> Unit)? = null,
        onMediaError: (() -> Unit)? = null
    ) {
        onSessionConnectedCallback = onConnected
        onSessionEndedCallback = onDisconnected
        onProxyUnreachableCallback = onProxyUnreachable
        onMediaErrorCallback = onMediaError
    }

    fun startDiscovery() {
        mainHandler.post {
            val router = mediaRouter ?: return@post
            val selector = routeSelector ?: return@post
            try {
                router.removeCallback(mediaRouterCallback)
                router.addCallback(
                    selector,
                    mediaRouterCallback,
                    MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY or MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN
                )
                _castState.value = _castState.value.copy(isDiscovering = true, errorMessage = null)
                refreshRoutes()
            } catch (_: Exception) {}
        }
    }

    fun stopDiscovery() {
        mainHandler.post {
            val router = mediaRouter ?: return@post
            try {
                router.removeCallback(mediaRouterCallback)
                _castState.value = _castState.value.copy(isDiscovering = false)
            } catch (_: Exception) {}
        }
    }

    fun selectDevice(routeId: String) {
        mainHandler.post {
            val router = mediaRouter ?: return@post
            val target = router.routes.firstOrNull { it.id == routeId } ?: return@post
            _castState.value = _castState.value.copy(isConnecting = true, errorMessage = null)
            router.selectRoute(target)
        }
    }

    fun disconnect() {
        mainHandler.post {
            val lastPos = _castState.value.remotePositionMs
            try {
                castContext?.sessionManager?.endCurrentSession(true)
            } catch (_: Exception) {}
            try {
                mediaRouter?.unselect(MediaRouter.UNSELECT_REASON_DISCONNECTED)
            } catch (_: Exception) {}
            detachSession()
            onSessionEndedCallback?.invoke(lastPos)
        }
    }

    fun loadMedia(
        stream: StreamSource,
        subtitles: List<SubtitleTrack>,
        title: String,
        subtitleText: String?,
        posterUrl: String?,
        backdropUrl: String?,
        startPositionMs: Long
    ) {
        ioScope.launch {
            proxyWatchdogJob?.cancel()
            proxyServer.clearRegistrations()

            val nonInternalHeaders = stream.headers.filterKeys { !it.startsWith("__") && it.isNotBlank() }
            val isDirectAccessible = isDirectCastReachable(stream.url, stream.format)
            val needsProxy = !isDirectAccessible && (
                nonInternalHeaders.isNotEmpty() ||
                    stream.url.contains("flixcloud", ignoreCase = true) ||
                    stream.url.contains("megaplay", ignoreCase = true) ||
                    stream.url.contains("hakunaymatata", ignoreCase = true) ||
                    stream.url.contains("aoneroom", ignoreCase = true) ||
                    stream.url.contains("inmoviebox", ignoreCase = true)
                )

            val castUrl = if (needsProxy) {
                proxyServer.registerMedia(stream.url, nonInternalHeaders) ?: stream.url
            } else {
                stream.url
            }

            val isHlsStream = stream.format.equals("HLS", ignoreCase = true) ||
                stream.url.contains(".m3u8", ignoreCase = true)
            val contentType = when {
                isHlsStream -> "application/x-mpegurl"
                stream.format.equals("DASH", ignoreCase = true) || stream.url.contains(".mpd", ignoreCase = true) ->
                    "application/dash+xml"
                stream.format.equals("MKV", ignoreCase = true) || stream.url.contains(".mkv", ignoreCase = true) ->
                    "video/mp4"
                else -> "video/mp4"
            }

            val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
                putString(MediaMetadata.KEY_TITLE, title)
                if (!subtitleText.isNullOrBlank()) {
                    putString(MediaMetadata.KEY_SUBTITLE, subtitleText)
                }
                val artwork = backdropUrl ?: posterUrl
                if (!artwork.isNullOrBlank()) {
                    addImage(WebImage(Uri.parse(artwork)))
                }
            }

            val mediaTracks = subtitles.mapIndexedNotNull { idx, sub ->
                if (sub.url.isBlank()) return@mapIndexedNotNull null
                val isDirectVtt = sub.url.startsWith("https://", ignoreCase = true) &&
                    (sub.format.equals("vtt", ignoreCase = true) || sub.url.contains(".vtt", ignoreCase = true))
                val trackUrl = when {
                    isDirectVtt -> sub.url
                    needsProxy -> proxyServer.registerSubtitle(sub.url, nonInternalHeaders)
                    else -> null
                } ?: return@mapIndexedNotNull null
                MediaTrack.Builder((idx + 1).toLong(), MediaTrack.TYPE_TEXT)
                    .setName(sub.label.ifBlank { sub.language })
                    .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                    .setContentId(trackUrl)
                    .setContentType("text/vtt")
                    .setLanguage(sub.language.take(5).ifBlank { "en" })
                    .build()
            }

            val mediaInfo = MediaInfo.Builder(castUrl)
                .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
                .setContentType(contentType)
                .apply {
                    if (isHlsStream) {
                        setHlsSegmentFormat(HlsSegmentFormat.TS)
                        setHlsVideoSegmentFormat(HlsVideoSegmentFormat.MPEG2_TS)
                    }
                    if (mediaTracks.isNotEmpty()) {
                        setMediaTracks(mediaTracks)
                    }
                }
                .setMetadata(metadata)
                .build()

            val loadRequest = MediaLoadRequestData.Builder()
                .setMediaInfo(mediaInfo)
                .setAutoplay(true)
                .setCurrentTime(startPositionMs.coerceAtLeast(0L))
                .build()

            mainHandler.post {
                val session = activeSession ?: castContext?.sessionManager?.currentCastSession
                val client = session?.remoteMediaClient ?: activeRemoteClient ?: return@post

                _castState.value = _castState.value.copy(
                    castingTitle = title,
                    remoteIsBuffering = true,
                    remoteIsEnded = false,
                    errorMessage = null,
                    remotePositionMs = startPositionMs.coerceAtLeast(0L)
                )
                client.load(loadRequest).setResultCallback { result ->
                    if (!result.status.isSuccess) {
                        _castState.value = _castState.value.copy(
                            remoteIsBuffering = false,
                            errorMessage = result.status.statusMessage
                                ?: "Cast playback failed (${result.status.statusCode})"
                        )
                    }
                }

                val devName = _castState.value.connectedDeviceName ?: "Chromecast"
                CastForegroundService.startOrUpdate(appContext, devName, title, true)

                if (needsProxy) {
                    proxyWatchdogJob?.cancel()
                    proxyWatchdogJob = ioScope.launch {
                        delay(4500L)
                        val st = _castState.value
                        if (st.isCasting && !st.remoteIsPlaying && !proxyServer.hasClientConnected) {
                            _castState.value = st.copy(
                                remoteIsBuffering = false,
                                errorMessage = "TV/router blocked local stream proxy. Switching to a direct server if available."
                            )
                            onProxyUnreachableCallback?.invoke()
                        }
                    }
                }
            }
        }
    }

    fun play() {
        mainHandler.post { activeRemoteClient?.play() }
    }

    fun pause() {
        mainHandler.post { activeRemoteClient?.pause() }
    }

    fun togglePlayPause() {
        mainHandler.post {
            val client = activeRemoteClient ?: return@post
            if (_castState.value.remoteIsPlaying) {
                client.pause()
            } else {
                client.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mainHandler.post {
            val client = activeRemoteClient ?: return@post
            client.seek(positionMs.coerceAtLeast(0L))
            _castState.value = _castState.value.copy(remotePositionMs = positionMs.coerceAtLeast(0L))
        }
    }

    fun seekRelative(deltaMs: Long) {
        val target = (_castState.value.remotePositionMs + deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun setVolume(volume: Float) {
        mainHandler.post {
            val clamped = volume.coerceIn(0f, 1f)
            try {
                activeSession?.volume = clamped.toDouble()
                _castState.value = _castState.value.copy(remoteVolume = clamped)
            } catch (_: Exception) {}
        }
    }

    fun clearEndedFlag() {
        _castState.value = _castState.value.copy(remoteIsEnded = false)
    }

    fun isStreamDirectCastCapable(url: String, format: String): Boolean {
        return isDirectCastReachable(url, format)
    }

    fun isCastPreferredFormat(stream: StreamSource): Boolean {
        val isMkv = stream.format.equals("MKV", ignoreCase = true) ||
            stream.url.contains(".mkv", ignoreCase = true)
        val isHevc = stream.codec?.contains("hevc", ignoreCase = true) == true ||
            stream.codec?.contains("265", ignoreCase = true) == true
        return !isMkv && !isHevc
    }

    fun setErrorMessage(message: String?) {
        _castState.value = _castState.value.copy(
            remoteIsBuffering = false,
            errorMessage = message
        )
    }

    private fun isDirectCastReachable(url: String, format: String): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        val isAdaptive = format.equals("HLS", ignoreCase = true) ||
            format.equals("DASH", ignoreCase = true) ||
            url.contains(".m3u8", ignoreCase = true) ||
            url.contains(".mpd", ignoreCase = true)
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Origin", "https://www.gstatic.com")
                .header("Accept", "*/*")
                .header("Range", "bytes=0-511")
                .get()
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) return false
                if (!isAdaptive) return true
                val aca = resp.header("Access-Control-Allow-Origin")?.trim()
                !aca.isNullOrBlank() && (aca == "*" || aca.contains("gstatic.com", ignoreCase = true))
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun attachSession(session: CastSession) {
        activeSession = session
        activeRemoteClient?.unregisterCallback(remoteMediaCallback)
        activeRemoteClient?.removeProgressListener(progressListener)

        val client = session.remoteMediaClient
        activeRemoteClient = client
        client?.registerCallback(remoteMediaCallback)
        client?.addProgressListener(progressListener, 1000L)

        val deviceName = session.castDevice?.friendlyName ?: "Chromecast"
        val vol = session.volume.toFloat().coerceIn(0f, 1f)

        _castState.value = _castState.value.copy(
            isConnecting = false,
            isCasting = true,
            connectedDeviceName = deviceName,
            remoteVolume = vol,
            remoteIsEnded = false,
            errorMessage = null
        )

        CastForegroundService.startOrUpdate(
            appContext,
            deviceName,
            _castState.value.castingTitle ?: "SumanMovies",
            true
        )
        refreshRoutes()
        onSessionConnectedCallback?.invoke()
    }

    private fun detachSession() {
        proxyWatchdogJob?.cancel()
        proxyWatchdogJob = null
        activeRemoteClient?.unregisterCallback(remoteMediaCallback)
        activeRemoteClient?.removeProgressListener(progressListener)
        activeRemoteClient = null
        activeSession = null
        proxyServer.stop()
        CastForegroundService.stop(appContext)
        _castState.value = _castState.value.copy(
            isConnecting = false,
            isCasting = false,
            connectedDeviceName = null,
            castingTitle = null,
            remoteIsPlaying = false,
            remoteIsBuffering = false,
            remotePositionMs = 0L,
            remoteDurationMs = 0L,
            remoteIsEnded = false
        )
        refreshRoutes()
    }

    private fun refreshRoutes() {
        val router = mediaRouter ?: return
        val selector = routeSelector ?: return
        val selectedId = router.selectedRoute.id
        val items = router.routes
            .filter { route ->
                !route.isDefault && route.isEnabled && route.matchesSelector(selector)
            }
            .map { route ->
                CastDeviceItem(
                    routeId = route.id,
                    name = route.name,
                    description = route.description?.takeIf { it.isNotBlank() },
                    isSelected = route.id == selectedId && _castState.value.isCasting,
                    isConnecting = route.isConnecting
                )
            }
            .distinctBy { it.routeId }
        _castState.value = _castState.value.copy(devices = items)
    }

    companion object {
        @Volatile
        private var instance: CastManager? = null

        fun getInstance(context: Context): CastManager {
            return instance ?: synchronized(this) {
                instance ?: CastManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
