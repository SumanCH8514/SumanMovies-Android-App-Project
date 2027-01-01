package com.sumanonline.sumanmovies.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.download.ApkInstaller
import com.sumanonline.sumanmovies.data.download.DownloadProgress
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateInfo
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateManager
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class CleanupAction { CACHE, SEARCH, WATCH }
enum class CleanupPhase { RUNNING, DONE, FAILED }
data class CleanupStatus(val action: CleanupAction, val phase: CleanupPhase)

data class SettingsUiState(
    val autoPlayNextEpisode: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val autoSkipCredits: Boolean = false,
    val preferredSubtitleLanguage: String = "English",
    val preferredAudioLanguage: String = "English",
    val subtitlesByDefault: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val doubleTapSeekDuration: Int = 10,
    val backgroundPlayback: Boolean = false,
    val hardwareAcceleration: Boolean = true,
    val explicitContentEnabled: Boolean = false,
    val explicitContentExpiresAt: Long = 0L,
    val showExplicitAgeDialog: Boolean = false,
    val downloadQuality: String = "Auto",
    val autoDeleteWatchedDownloads: Boolean = false,
    val wifiOnly: Boolean = false,
    val directPlayerProvider: StreamingServer? = null,
    val directDownloadProvider: StreamingServer? = null,
    val downloadsFolder: String = "Download/SumanOnline Web Services/SumanMovies",
    val downloadStorage: String = "…",
    val cacheSize: String = "…",
    val isCheckingForUpdates: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val updateDownloadEntityId: String? = null,
    val updateDownloadProgress: DownloadProgress? = null,
    val updateLocalApkPath: String? = null,
    val showUpdateDialog: Boolean = false,
    val showUpToDateDialog: Boolean = false,
    val showSubtitleLanguageDialog: Boolean = false,
    val showAudioLanguageDialog: Boolean = false,
    val showPlaybackSpeedDialog: Boolean = false,
    val showSeekDurationDialog: Boolean = false,
    val cleanup: CleanupStatus? = null,
    val showDownloadQualityDialog: Boolean = false,
    val userToastMessage: String? = null
)

class SettingsViewModel(
    private val repository: MediaRepository,
    private val preferencesManager: AppPreferencesManager,
    private val updateManager: AppUpdateManager = AppUpdateManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            autoPlayNextEpisode = preferencesManager.autoPlayNextEpisode.value,
            autoSkipIntro = preferencesManager.autoSkipIntro.value,
            autoSkipCredits = preferencesManager.autoSkipCredits.value,
            preferredSubtitleLanguage = preferencesManager.preferredSubtitleLanguage.value,
            preferredAudioLanguage = preferencesManager.preferredAudioLanguage.value,
            subtitlesByDefault = preferencesManager.subtitlesByDefault.value,
            defaultPlaybackSpeed = preferencesManager.defaultPlaybackSpeed.value,
            doubleTapSeekDuration = preferencesManager.doubleTapSeekDuration.value,
            backgroundPlayback = preferencesManager.backgroundPlayback.value,
            hardwareAcceleration = preferencesManager.hardwareAcceleration.value,
            explicitContentEnabled = preferencesManager.explicitContentEnabled.value,
            explicitContentExpiresAt = preferencesManager.explicitContentExpiresAt.value,
            downloadQuality = preferencesManager.downloadQuality.value,
            autoDeleteWatchedDownloads = preferencesManager.autoDeleteWatchedDownloads.value,
            wifiOnly = preferencesManager.wifiOnly.value,
            directPlayerProvider = preferencesManager.directPlayerProvider.value,
            directDownloadProvider = preferencesManager.directDownloadProvider.value
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                val expired = preferencesManager.checkExplicitContentExpiry()
                if (expired || _uiState.value.explicitContentEnabled != preferencesManager.explicitContentEnabled.value) {
                    _uiState.value = _uiState.value.copy(
                        explicitContentEnabled = preferencesManager.explicitContentEnabled.value,
                        explicitContentExpiresAt = preferencesManager.explicitContentExpiresAt.value
                    )
                }
                val expiresAt = preferencesManager.explicitContentExpiresAt.value
                val waitMs = if (preferencesManager.explicitContentEnabled.value && expiresAt > 0L) {
                    (expiresAt - System.currentTimeMillis()).coerceIn(1_000L, 10_000L)
                } else {
                    10_000L
                }
                kotlinx.coroutines.delay(waitMs)
            }
        }
        viewModelScope.launch {
            preferencesManager.autoDeleteWatchedDownloads.collectLatest { enabled ->
                _uiState.value = _uiState.value.copy(autoDeleteWatchedDownloads = enabled)
            }
        }
    }

    private var metricsJob: Job? = null

    fun refreshStorageMetrics() {
        metricsJob?.cancel()
        metricsJob = viewModelScope.launch {
            val (cache, downloads) = withContext(Dispatchers.IO) {
                preferencesManager.formatBytes(preferencesManager.calculateCacheSizeBytes()) to
                    preferencesManager.formatBytes(preferencesManager.calculateDownloadStorageBytes())
            }
            _uiState.value = _uiState.value.copy(cacheSize = cache, downloadStorage = downloads)
        }
    }

    fun toggleAutoPlay() {
        val newVal = !_uiState.value.autoPlayNextEpisode
        preferencesManager.setAutoPlayNextEpisode(newVal)
        _uiState.value = _uiState.value.copy(autoPlayNextEpisode = newVal)
    }

    fun toggleAutoSkipIntro() {
        val newVal = !_uiState.value.autoSkipIntro
        preferencesManager.setAutoSkipIntro(newVal)
        _uiState.value = _uiState.value.copy(autoSkipIntro = newVal)
    }

    fun toggleAutoSkipCredits() {
        val newVal = !_uiState.value.autoSkipCredits
        preferencesManager.setAutoSkipCredits(newVal)
        _uiState.value = _uiState.value.copy(autoSkipCredits = newVal)
    }

    fun toggleSubtitlesByDefault() {
        val newVal = !_uiState.value.subtitlesByDefault
        preferencesManager.setSubtitlesByDefault(newVal)
        _uiState.value = _uiState.value.copy(subtitlesByDefault = newVal)
    }

    fun toggleAutoDeleteDownloads() {
        val newVal = !_uiState.value.autoDeleteWatchedDownloads
        preferencesManager.setAutoDeleteWatchedDownloads(newVal)
        _uiState.value = _uiState.value.copy(autoDeleteWatchedDownloads = newVal)
    }

    fun toggleWifiOnly() {
        val newVal = !_uiState.value.wifiOnly
        preferencesManager.setWifiOnly(newVal)
        _uiState.value = _uiState.value.copy(wifiOnly = newVal)
    }

    fun toggleBackgroundPlayback() {
        val newVal = !_uiState.value.backgroundPlayback
        preferencesManager.setBackgroundPlayback(newVal)
        _uiState.value = _uiState.value.copy(backgroundPlayback = newVal)
    }

    fun toggleHardwareAcceleration() {
        val newVal = !_uiState.value.hardwareAcceleration
        preferencesManager.setHardwareAcceleration(newVal)
        _uiState.value = _uiState.value.copy(hardwareAcceleration = newVal)
    }

    fun toggleExplicitContent() {
        preferencesManager.checkExplicitContentExpiry()
        if (_uiState.value.explicitContentEnabled) {
            preferencesManager.setExplicitContentEnabled(false)
            _uiState.value = _uiState.value.copy(
                explicitContentEnabled = false,
                explicitContentExpiresAt = 0L,
                showExplicitAgeDialog = false
            )
        } else {
            _uiState.value = _uiState.value.copy(showExplicitAgeDialog = true)
        }
    }

    fun confirmExplicitContent18Plus() {
        preferencesManager.setExplicitContentEnabled(true)
        _uiState.value = _uiState.value.copy(
            explicitContentEnabled = true,
            explicitContentExpiresAt = preferencesManager.explicitContentExpiresAt.value,
            showExplicitAgeDialog = false
        )
    }

    fun dismissExplicitAgeDialog() {
        _uiState.value = _uiState.value.copy(showExplicitAgeDialog = false)
    }

    fun checkExplicitContentExpiry() {
        if (preferencesManager.checkExplicitContentExpiry()) {
            _uiState.value = _uiState.value.copy(
                explicitContentEnabled = false,
                explicitContentExpiresAt = 0L
            )
        }
    }

    fun setPreferredSubtitleLanguage(lang: String) {
        preferencesManager.setPreferredSubtitleLanguage(lang)
        _uiState.value = _uiState.value.copy(
            preferredSubtitleLanguage = lang,
            showSubtitleLanguageDialog = false
        )
    }

    fun setPreferredAudioLanguage(lang: String) {
        preferencesManager.setPreferredAudioLanguage(lang)
        _uiState.value = _uiState.value.copy(
            preferredAudioLanguage = lang,
            showAudioLanguageDialog = false
        )
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        preferencesManager.setDefaultPlaybackSpeed(speed)
        _uiState.value = _uiState.value.copy(
            defaultPlaybackSpeed = speed,
            showPlaybackSpeedDialog = false
        )
    }

    fun setDoubleTapSeekDuration(duration: Int) {
        preferencesManager.setDoubleTapSeekDuration(duration)
        _uiState.value = _uiState.value.copy(
            doubleTapSeekDuration = duration,
            showSeekDurationDialog = false
        )
    }

    fun setDownloadQuality(quality: String) {
        preferencesManager.setDownloadQuality(quality)
        _uiState.value = _uiState.value.copy(
            downloadQuality = quality,
            showDownloadQualityDialog = false
        )
    }

    fun setShowSubtitleLanguageDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSubtitleLanguageDialog = show)
    }

    fun setShowAudioLanguageDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showAudioLanguageDialog = show)
    }

    fun setShowPlaybackSpeedDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showPlaybackSpeedDialog = show)
    }

    fun setShowSeekDurationDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSeekDurationDialog = show)
    }

    fun setShowDownloadQualityDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showDownloadQualityDialog = show)
    }

    fun setDirectPlayerProvider(provider: StreamingServer?) {
        preferencesManager.setDirectPlayerProvider(provider)
        _uiState.value = _uiState.value.copy(directPlayerProvider = provider)
    }

    fun setDirectDownloadProvider(provider: StreamingServer?) {
        preferencesManager.setDirectDownloadProvider(provider)
        _uiState.value = _uiState.value.copy(directDownloadProvider = provider)
    }

    private var cleanupJob: Job? = null

    fun clearData(action: CleanupAction) {
        if (_uiState.value.cleanup?.phase == CleanupPhase.RUNNING) return
        cleanupJob?.cancel()
        _uiState.value = _uiState.value.copy(cleanup = CleanupStatus(action, CleanupPhase.RUNNING))
        cleanupJob = viewModelScope.launch {
            val success = try {
                withContext(Dispatchers.IO) {
                    when (action) {
                        CleanupAction.CACHE -> preferencesManager.clearCache()
                        CleanupAction.SEARCH -> {
                            repository.clearSearchHistory()
                            true
                        }
                        CleanupAction.WATCH -> {
                            repository.clearHistory()
                            true
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            if (action == CleanupAction.CACHE) refreshStorageMetrics()
            val phase = if (success) CleanupPhase.DONE else CleanupPhase.FAILED
            _uiState.value = _uiState.value.copy(cleanup = CleanupStatus(action, phase))
            delay(if (success) 2500L else 5000L)
            _uiState.value = _uiState.value.copy(cleanup = null)
        }
    }

    private var updateDownloadObserverJob: Job? = null
    private var hasRunStartupUpdateCheck = false

    fun checkForUpdatesSilentlyOnLaunch(
        context: Context? = null,
        currentVersion: String = com.sumanonline.sumanmovies.BuildConfig.VERSION_NAME
    ) {
        if (hasRunStartupUpdateCheck) return
        hasRunStartupUpdateCheck = true
        viewModelScope.launch {
            val result = updateManager.checkForUpdates(currentVersion)
            if (result.hasUpdate) {
                _uiState.value = _uiState.value.copy(
                    updateInfo = result,
                    showUpdateDialog = true,
                    showUpToDateDialog = false
                )
                val cleanVer = result.latestVersion.trim().removePrefix("v").removePrefix("V")
                observeUpdateDownload("app_update_v$cleanVer")
                if (context != null) {
                    postUpdateAvailableNotification(context, result.latestVersion)
                }
            }
        }
    }

    private fun postUpdateAvailableNotification(context: Context, latestVersion: String) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val nm = context.getSystemService(android.app.NotificationManager::class.java) ?: return
            val channelId = "sumanmovies_app_updates"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(
                    channelId,
                    "App Updates",
                    android.app.NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifies when a new version of SumanMovies is available"
                }
                nm.createNotificationChannel(channel)
            }
            val tapIntent = Intent(context, com.sumanonline.sumanmovies.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = android.app.PendingIntent.getActivity(
                context,
                4201,
                tapIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val cleanVer = latestVersion.trim().removePrefix("v").removePrefix("V")
            val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(com.sumanonline.sumanmovies.R.drawable.ic_stat_sumanmovies)
                .setColor(0xFFF5A623.toInt())
                .setContentTitle("SumanMovies v$cleanVer Available")
                .setContentText("A new update is ready. Tap to view release notes & download.")
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
                .build()
            nm.notify(4201, notification)
        } catch (_: Exception) {}
    }

    fun checkForUpdates(currentVersion: String = com.sumanonline.sumanmovies.BuildConfig.VERSION_NAME) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCheckingForUpdates = true)
            val result = updateManager.checkForUpdates(currentVersion)
            _uiState.value = _uiState.value.copy(
                isCheckingForUpdates = false,
                updateInfo = result,
                showUpdateDialog = result.hasUpdate,
                showUpToDateDialog = !result.hasUpdate && !result.isError,
                userToastMessage = if (result.isError) result.errorMessage else null
            )
            if (result.hasUpdate) {
                val cleanVer = result.latestVersion.trim().removePrefix("v").removePrefix("V")
                observeUpdateDownload("app_update_v$cleanVer")
            }
        }
    }

    private fun observeUpdateDownload(entityId: String) {
        updateDownloadObserverJob?.cancel()
        _uiState.value = _uiState.value.copy(updateDownloadEntityId = entityId)
        updateDownloadObserverJob = viewModelScope.launch {
            combine(
                repository.getDownloadProgressFlow(),
                repository.getDownloadsFlow()
            ) { progressMap, downloads ->
                val entity = downloads.firstOrNull { it.id == entityId }
                val progress = progressMap[entityId] ?: entity?.let {
                    DownloadProgress(
                        id = it.id,
                        downloadedBytes = it.downloadedBytes,
                        totalBytes = it.fileSizeBytes,
                        speedBytesPerSec = 0L,
                        status = it.status,
                        failureReason = it.failureReason
                    )
                }
                Pair(progress, entity?.localFilePath)
            }.collectLatest { (progress, localPath) ->
                _uiState.value = _uiState.value.copy(
                    updateDownloadProgress = progress,
                    updateLocalApkPath = localPath
                )
            }
        }
    }

    fun startUpdateDownload(context: Context) {
        val info = _uiState.value.updateInfo ?: return
        if (!info.isDirectApk) {
            dismissUpdateDialog()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        viewModelScope.launch {
            val entityId = repository.enqueueAppUpdateDownload(info)
            observeUpdateDownload(entityId)
            _uiState.value = _uiState.value.copy(
                userToastMessage = "Downloading update in Download Manager"
            )
        }
    }

    fun togglePauseResumeUpdateDownload() {
        val entityId = _uiState.value.updateDownloadEntityId ?: return
        val status = _uiState.value.updateDownloadProgress?.status
        viewModelScope.launch {
            if (status == "DOWNLOADING") {
                repository.pauseDownload(entityId)
            } else {
                repository.resumeDownload(entityId)
            }
        }
    }

    fun installDownloadedUpdate(context: Context) {
        ApkInstaller.installApk(context, _uiState.value.updateLocalApkPath)
    }

    fun dismissUpdateDialog() {
        _uiState.value = _uiState.value.copy(
            showUpdateDialog = false,
            showUpToDateDialog = false
        )
    }

    fun clearToastMessage() {
        _uiState.value = _uiState.value.copy(userToastMessage = null)
    }
}
