package com.sumanonline.sumanmovies.cast

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.sumanonline.sumanmovies.MainActivity
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.screens.player.PlayerActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class CastForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var stateObserverJob: Job? = null
    private var artworkFetchJob: Job? = null
    @Volatile
    private var cachedArtworkUrl: String? = null
    @Volatile
    private var cachedArtworkBitmap: Bitmap? = null
    private val gson = Gson()
    private val imageClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireLocks()
        startObservingCastState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val castManager = CastManager.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                castManager.togglePlayPause()
            }
            ACTION_STOP_CAST -> {
                castManager.disconnect()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val cState = castManager.castState.value
        val deviceName = intent?.getStringExtra(EXTRA_DEVICE_NAME)
            ?: cState.connectedDeviceName
            ?: "Chromecast"
        val mediaTitle = intent?.getStringExtra(EXTRA_MEDIA_TITLE)
            ?: cState.castingTitle
            ?: "SumanMovies"
        val isPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, cState.remoteIsPlaying)
            ?: cState.remoteIsPlaying

        val artUrl = cState.remoteArtworkUrl
            ?: castManager.activeCastSnapshot?.posterUrl
            ?: castManager.activeCastSnapshot?.backdropUrl
        ensureArtworkLoaded(artUrl)

        startForeground(
            NOTIFICATION_ID,
            buildNotification(
                deviceName = deviceName,
                mediaTitle = mediaTitle,
                isPlaying = isPlaying,
                cState = cState,
                snapshot = castManager.activeCastSnapshot
            )
        )
        return START_STICKY
    }

    override fun onDestroy() {
        stateObserverJob?.cancel()
        artworkFetchJob?.cancel()
        serviceScope.cancel()
        releaseLocks()
        super.onDestroy()
    }

    private fun startObservingCastState() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            var lastNotifyAt = 0L
            var lastPlaying = false
            var lastTitle: String? = null
            var lastSeason = -1
            var lastEpisode = -1
            var hasSeenCasting = false

            val castManager = CastManager.getInstance(applicationContext)
            castManager.castState.collectLatest { cState ->
                if (cState.isCasting) {
                    hasSeenCasting = true
                } else if (hasSeenCasting && !cState.isConnecting) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collectLatest
                }
                if (!cState.isCasting) return@collectLatest

                val snapshot = castManager.activeCastSnapshot
                val artUrl = cState.remoteArtworkUrl
                    ?: snapshot?.posterUrl
                    ?: snapshot?.backdropUrl
                ensureArtworkLoaded(artUrl)

                val now = System.currentTimeMillis()
                val title = cState.castingTitle ?: snapshot?.title ?: "SumanMovies"
                val significantChange = cState.remoteIsPlaying != lastPlaying ||
                    title != lastTitle ||
                    cState.remoteSeason != lastSeason ||
                    cState.remoteEpisode != lastEpisode
                if (significantChange || now - lastNotifyAt >= 1000L) {
                    lastNotifyAt = now
                    lastPlaying = cState.remoteIsPlaying
                    lastTitle = title
                    lastSeason = cState.remoteSeason
                    lastEpisode = cState.remoteEpisode
                    val nm = getSystemService(NotificationManager::class.java)
                    nm.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                            deviceName = cState.connectedDeviceName ?: "Chromecast",
                            mediaTitle = title,
                            isPlaying = cState.remoteIsPlaying,
                            cState = cState,
                            snapshot = snapshot
                        )
                    )
                }
            }
        }
    }

    private fun ensureArtworkLoaded(url: String?) {
        if (url.isNullOrBlank()) return
        if (url == cachedArtworkUrl && cachedArtworkBitmap != null) return
        if (artworkFetchJob?.isActive == true && url == cachedArtworkUrl) return
        cachedArtworkUrl = url
        artworkFetchJob?.cancel()
        artworkFetchJob = serviceScope.launch {
            try {
                val req = Request.Builder().url(url).build()
                imageClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@launch
                    val bytes = resp.body?.bytes() ?: return@launch
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@launch
                    if (cachedArtworkUrl == url) {
                        cachedArtworkBitmap = bmp
                        val cm = CastManager.getInstance(applicationContext)
                        val cState = cm.castState.value
                        if (cState.isCasting) {
                            val nm = getSystemService(NotificationManager::class.java)
                            nm.notify(
                                NOTIFICATION_ID,
                                buildNotification(
                                    deviceName = cState.connectedDeviceName ?: "Chromecast",
                                    mediaTitle = cState.castingTitle ?: cm.activeCastSnapshot?.title ?: "SumanMovies",
                                    isPlaying = cState.remoteIsPlaying,
                                    cState = cState,
                                    snapshot = cm.activeCastSnapshot
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun acquireLocks() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SumanMovies:CastWakeLock").apply {
                setReferenceCounted(false)
                acquire(6 * 60 * 60 * 1000L)
            }
        } catch (_: Exception) {}

        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(mode, "SumanMovies:CastWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {}
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        wakeLock = null

        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {}
        wifiLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chromecast Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live Chromecast playback controls and artwork"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        deviceName: String,
        mediaTitle: String,
        isPlaying: Boolean,
        cState: CastUiState,
        snapshot: ActiveCastSnapshot?
    ): Notification {
        val openIntent = if (snapshot != null && snapshot.mediaId.isNotBlank()) {
            val activeSeason = if (cState.remoteSeason > 0) cState.remoteSeason else snapshot.season
            val activeEpisode = if (cState.remoteEpisode > 0) cState.remoteEpisode else snapshot.episode
            val activeEpTitle = cState.remoteEpisodeTitle ?: snapshot.episodeTitle
            Intent(this, PlayerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("EXTRA_MEDIA_ID", snapshot.mediaId)
                putExtra("EXTRA_TITLE", snapshot.title)
                putExtra("EXTRA_MEDIA_TYPE", snapshot.mediaTypeName)
                putExtra("EXTRA_POSTER_URL", snapshot.posterUrl)
                putExtra("EXTRA_BACKDROP_URL", snapshot.backdropUrl)
                putExtra("EXTRA_RELEASE_YEAR", snapshot.releaseYear)
                snapshot.tmdbId?.let { putExtra("EXTRA_TMDB_ID", it) }
                putExtra("EXTRA_SEASON", activeSeason)
                putExtra("EXTRA_EPISODE", activeEpisode)
                putExtra("EXTRA_EPISODE_TITLE", activeEpTitle)
                putExtra("EXTRA_SERVER_NAME", snapshot.serverName)
                putExtra("EXTRA_SERVER_DISPLAY_NAME", snapshot.serverDisplayName)
                snapshot.currentStream?.let { st ->
                    putExtra("EXTRA_STREAM_URL", st.url)
                    putExtra("EXTRA_STREAM_FORMAT", st.format)
                    putExtra("EXTRA_STREAM_QUALITY", st.quality)
                    putExtra("EXTRA_STREAM_PROVIDER", st.provider)
                    putExtra("EXTRA_STREAM_DIRECT", st.directFile)
                    putExtra("EXTRA_STREAM_IS_LOCKER", st.isLockerUrl)
                    putExtra("EXTRA_STREAM_HEADERS", HashMap(st.headers))
                }
                if (snapshot.availableStreams.isNotEmpty()) {
                    putExtra("EXTRA_ALL_STREAMS_JSON", gson.toJson(snapshot.availableStreams))
                }
                if (snapshot.subtitles.isNotEmpty()) {
                    putExtra("EXTRA_ALL_SUBTITLES_JSON", gson.toJson(snapshot.subtitles))
                }
                putExtra("EXTRA_FROM_CAST_NOTIFICATION", true)
            }
        } else {
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }

        val contentPendingIntent = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, CastForegroundService::class.java).apply {
            action = ACTION_TOGGLE_PLAY_PAUSE
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            103,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, CastForegroundService::class.java).apply {
            action = ACTION_STOP_CAST
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            104,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val epSuffix = if (cState.remoteSeason > 0 && cState.remoteEpisode > 0) {
            val base = mediaTitle.replace(Regex("""(?i)\s*[-–]?\s*s\d+e\d+.*$"""), "").trim().ifBlank { mediaTitle }
            "$base • S${cState.remoteSeason}E${cState.remoteEpisode}"
        } else {
            mediaTitle
        }

        val timeText = if (cState.remoteDurationMs > 0L) {
            "${formatDuration(cState.remotePositionMs)} / ${formatDuration(cState.remoteDurationMs)}"
        } else if (cState.remoteIsBuffering) {
            "Buffering..."
        } else {
            if (isPlaying) "Playing" else "Paused"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sumanmovies)
            .setColor(0xFFF5A623.toInt())
            .setContentTitle(epSuffix)
            .setContentText("Casting to $deviceName • $timeText")
            .setSubText(if (isPlaying) "Playing on TV" else "Paused on TV")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "Pause" else "Play",
                togglePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop Cast",
                stopPendingIntent
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)

        val artwork = cachedArtworkBitmap
        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        val durSec = (cState.remoteDurationMs / 1000L).toInt()
        val posSec = (cState.remotePositionMs / 1000L).toInt().coerceIn(0, durSec.coerceAtLeast(0))
        if (durSec > 0) {
            builder.setProgress(durSec, posSec, false)
        } else if (cState.remoteIsBuffering) {
            builder.setProgress(0, 0, true)
        }

        return builder.build()
    }

    private fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    companion object {
        private const val CHANNEL_ID = "sumanmovies_cast_channel"
        private const val NOTIFICATION_ID = 4109
        private const val EXTRA_DEVICE_NAME = "extra_device_name"
        private const val EXTRA_MEDIA_TITLE = "extra_media_title"
        private const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.sumanonline.sumanmovies.cast.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_STOP_CAST = "com.sumanonline.sumanmovies.cast.ACTION_STOP_CAST"

        fun startOrUpdate(context: Context, deviceName: String, mediaTitle: String, isPlaying: Boolean) {
            try {
                val intent = Intent(context, CastForegroundService::class.java).apply {
                    putExtra(EXTRA_DEVICE_NAME, deviceName)
                    putExtra(EXTRA_MEDIA_TITLE, mediaTitle)
                    putExtra(EXTRA_IS_PLAYING, isPlaying)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, CastForegroundService::class.java))
            } catch (_: Exception) {}
        }
    }
}
