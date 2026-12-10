package com.sumanonline.sumanmovies.ui.screens.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.data.auth.GoogleSignInResult
import com.sumanonline.sumanmovies.data.download.ApkInstaller
import com.sumanonline.sumanmovies.data.download.DownloadProgress
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import android.content.Intent
import kotlinx.coroutines.Job
import com.sumanonline.sumanmovies.data.remote.backend.BackendRepository
import com.sumanonline.sumanmovies.data.remote.firebase.CloudSyncState
import com.sumanonline.sumanmovies.data.remote.firebase.FirestoreUserSyncManager
import com.sumanonline.sumanmovies.data.remote.firebase.LinkedDevice
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateInfo
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateManager
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.screens.customization.AppearanceMode
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val avatarLetter: String = "",
    val statusBadge: String = "",
    val isSignedIn: Boolean = false,
    val email: String? = null,
    val photoUrl: String? = null,
    val isAuthLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val syncError: String? = null,
    val bookmarksCount: Int = 0,
    val historyCount: Int = 0,
    val downloadsCount: Int = 0,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val selectedAccent: AppAccent = AppAccent.SUNSET_GOLD,
    val isCheckingForUpdates: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val updateDownloadEntityId: String? = null,
    val updateDownloadProgress: DownloadProgress? = null,
    val updateLocalApkPath: String? = null,
    val showUpdateDialog: Boolean = false,
    val showUpToDateDialog: Boolean = false,
    val showEditNameDialog: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val showLinkTvDialog: Boolean = false,
    val tvPairingCode: String = "",
    val tvPairingSessionId: String? = null,
    val tvPairingDeviceName: String? = null,
    val isTvPairingLoading: Boolean = false,
    val tvPairingError: String? = null,
    val tvPairingSuccess: String? = null,
    val linkedDevices: List<LinkedDevice> = emptyList(),
    val currentDeviceId: String = "",
    val removingDeviceId: String? = null,
    val userToastMessage: String? = null
)

class ProfileViewModel(
    private val repository: MediaRepository,
    private val preferencesManager: AppPreferencesManager,
    private val updateManager: AppUpdateManager = AppUpdateManager(),
    private val googleAuthManager: GoogleAuthManager? = null,
    private val userSyncManager: FirestoreUserSyncManager? = null,
    private val backendRepository: BackendRepository = BackendRepository(BuildConfig.BACKEND_BASE_URL)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            appearanceMode = preferencesManager.appearanceMode.value,
            selectedAccent = preferencesManager.selectedAccent.value,
            lastSyncedAt = preferencesManager.lastCloudSyncAt.value,
            currentDeviceId = userSyncManager?.currentDeviceId.orEmpty()
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesManager.appearanceMode.collectLatest { mode ->
                _uiState.value = _uiState.value.copy(appearanceMode = mode)
            }
        }
        viewModelScope.launch {
            preferencesManager.selectedAccent.collectLatest { accent ->
                _uiState.value = _uiState.value.copy(selectedAccent = accent)
            }
        }
        viewModelScope.launch {
            repository.getFavoritesFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(bookmarksCount = list.size)
            }
        }
        viewModelScope.launch {
            repository.getAllHistoryFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(historyCount = list.size)
            }
        }
        viewModelScope.launch {
            repository.getDownloadsFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(downloadsCount = list.size)
            }
        }
        viewModelScope.launch {
            userSyncManager?.linkedDevices?.collectLatest { devices ->
                _uiState.value = _uiState.value.copy(linkedDevices = devices)
            }
        }
        viewModelScope.launch {
            val authFlow = googleAuthManager?.currentUser ?: flowOf(null)
            val syncFlow = userSyncManager?.syncState ?: flowOf(CloudSyncState())
            combine(
                preferencesManager.userName,
                authFlow,
                syncFlow
            ) { prefName, user, cloud ->
                Triple(prefName, user, cloud)
            }.collectLatest { (prefName, user, cloud) ->
                if (user != null) {
                    val resolvedName = prefName.trim().takeIf { it.isNotBlank() }
                        ?: user.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Member"
                    val letter = resolvedName.firstOrNull()?.uppercase() ?: "M"
                    val badge = when {
                        cloud.isSyncing -> "Syncing activity..."
                        cloud.lastError != null -> "Cloud Sync paused"
                        else -> "Cloud Sync Active"
                    }
                    _uiState.value = _uiState.value.copy(
                        name = resolvedName,
                        avatarLetter = letter,
                        statusBadge = badge,
                        isSignedIn = true,
                        email = user.email,
                        photoUrl = user.photoUrl,
                        isSyncing = cloud.isSyncing,
                        lastSyncedAt = cloud.lastSyncedAt,
                        syncError = cloud.lastError
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        name = "",
                        avatarLetter = "",
                        statusBadge = "",
                        isSignedIn = false,
                        email = null,
                        photoUrl = null,
                        isSyncing = false,
                        lastSyncedAt = 0L,
                        syncError = null,
                        showEditNameDialog = false
                    )
                }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        val auth = googleAuthManager ?: return
        if (_uiState.value.isAuthLoading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAuthLoading = true, syncError = null)
            when (val result = auth.signInWithGoogle(activityContext)) {
                is GoogleSignInResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isAuthLoading = false,
                        userToastMessage = "Signed in as ${result.user.displayName ?: result.user.email ?: "Google User"}"
                    )
                }
                is GoogleSignInResult.Cancelled -> {
                    _uiState.value = _uiState.value.copy(isAuthLoading = false)
                }
                is GoogleSignInResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isAuthLoading = false,
                        syncError = result.message,
                        userToastMessage = result.message
                    )
                }
            }
        }
    }

    fun syncNow() {
        val sync = userSyncManager ?: return
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            sync.syncNow()
            _uiState.value = _uiState.value.copy(
                userToastMessage = _uiState.value.syncError ?: "Activity synced to cloud"
            )
        }
    }

    fun setShowSignOutDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSignOutDialog = show)
    }

    fun signOut(keepLocalActivity: Boolean) {
        val auth = googleAuthManager ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(showSignOutDialog = false, isAuthLoading = true)
            userSyncManager?.onUserSignedOut(clearLocalActivity = !keepLocalActivity)
            auth.signOut()
            _uiState.value = _uiState.value.copy(
                isAuthLoading = false,
                userToastMessage = "Signed out"
            )
        }
    }

    fun setUserName(name: String) {
        if (!_uiState.value.isSignedIn) return
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        preferencesManager.setUserName(trimmed)
        _uiState.value = _uiState.value.copy(showEditNameDialog = false)
    }

    fun setShowEditNameDialog(show: Boolean) {
        if (show && !_uiState.value.isSignedIn) return
        _uiState.value = _uiState.value.copy(showEditNameDialog = show)
    }

    private var updateDownloadObserverJob: Job? = null

    fun checkForUpdates(currentVersion: String = BuildConfig.VERSION_NAME) {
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

    fun removeLinkedDevice(deviceId: String) {
        val syncMgr = userSyncManager ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(removingDeviceId = deviceId)
            syncMgr.removeLinkedDevice(deviceId)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        removingDeviceId = null,
                        userToastMessage = "Access removed from device."
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        removingDeviceId = null,
                        userToastMessage = err.message ?: "Failed to remove device access."
                    )
                }
        }
    }

    fun openLinkTvDialog() {
        if (!_uiState.value.isSignedIn) return
        _uiState.value = _uiState.value.copy(
            showLinkTvDialog = true,
            tvPairingCode = "",
            tvPairingSessionId = null,
            tvPairingDeviceName = null,
            isTvPairingLoading = false,
            tvPairingError = null,
            tvPairingSuccess = null
        )
    }

    fun dismissLinkTvDialog() {
        _uiState.value = _uiState.value.copy(
            showLinkTvDialog = false,
            isTvPairingLoading = false,
            tvPairingError = null
        )
    }

    fun onTvPairingCodeChange(code: String) {
        val cleaned = code.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _uiState.value = _uiState.value.copy(
            tvPairingCode = cleaned,
            tvPairingSessionId = null,
            tvPairingDeviceName = null,
            tvPairingError = null
        )
    }

    fun onTvQrScanned(rawPayload: String) {
        val uri = runCatching { Uri.parse(rawPayload.trim()) }.getOrNull()
        val session = uri?.getQueryParameter("session").orEmpty().trim()
        val code = uri?.getQueryParameter("code").orEmpty().trim().uppercase()
        if (session.isNotBlank() && code.length == 6) {
            _uiState.value = _uiState.value.copy(
                tvPairingSessionId = session,
                tvPairingCode = code,
                tvPairingDeviceName = "Android TV",
                tvPairingError = null
            )
            approveTvPairing()
        } else {
            val fallbackCode = rawPayload.trim().uppercase().filter { it.isLetterOrDigit() }.take(6)
            if (fallbackCode.length == 6) {
                _uiState.value = _uiState.value.copy(tvPairingCode = fallbackCode, tvPairingError = null)
                lookupTvPairingByCode()
            } else {
                _uiState.value = _uiState.value.copy(tvPairingError = "Unrecognized TV QR code.")
            }
        }
    }

    fun lookupTvPairingByCode() {
        val code = _uiState.value.tvPairingCode.trim().uppercase()
        if (code.length != 6) {
            _uiState.value = _uiState.value.copy(tvPairingError = "Enter the 6-character code shown on TV.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTvPairingLoading = true, tvPairingError = null)
            val idToken = googleAuthManager?.getIdToken()
            if (idToken.isNullOrBlank()) {
                _uiState.value = _uiState.value.copy(
                    isTvPairingLoading = false,
                    tvPairingError = "Please sign in with Google first."
                )
                return@launch
            }
            backendRepository.lookupTvPairingSession(code, idToken)
                .onSuccess { info ->
                    _uiState.value = _uiState.value.copy(
                        isTvPairingLoading = false,
                        tvPairingSessionId = info.sessionId,
                        tvPairingCode = info.code,
                        tvPairingDeviceName = info.deviceName,
                        tvPairingError = null
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isTvPairingLoading = false,
                        tvPairingError = err.message ?: "Code not found or expired."
                    )
                }
        }
    }

    fun approveTvPairing() {
        val state = _uiState.value
        val code = state.tvPairingCode.trim().uppercase().takeIf { it.length == 6 }
        val sessionId = state.tvPairingSessionId
        if (sessionId.isNullOrBlank() && code == null) {
            _uiState.value = state.copy(tvPairingError = "Scan the TV QR code or enter the 6-character code.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTvPairingLoading = true, tvPairingError = null)
            val idToken = googleAuthManager?.getIdToken()
            if (idToken.isNullOrBlank()) {
                _uiState.value = _uiState.value.copy(
                    isTvPairingLoading = false,
                    tvPairingError = "Authentication token unavailable. Re-sign in and try again."
                )
                return@launch
            }
            backendRepository.approveTvPairingSession(sessionId, code, idToken)
                .onSuccess { resp ->
                    val deviceLabel = resp.deviceName ?: state.tvPairingDeviceName ?: "Android TV"
                    userSyncManager?.let { syncMgr ->
                        viewModelScope.launch {
                            syncMgr.registerApprovedTvDevice(resp.sessionId ?: sessionId, deviceLabel)
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isTvPairingLoading = false,
                        tvPairingSuccess = "Signed in on $deviceLabel",
                        showLinkTvDialog = false,
                        userToastMessage = "Approved sign-in on $deviceLabel"
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isTvPairingLoading = false,
                        tvPairingError = err.message ?: "Failed to approve TV sign-in."
                    )
                }
        }
    }
}
