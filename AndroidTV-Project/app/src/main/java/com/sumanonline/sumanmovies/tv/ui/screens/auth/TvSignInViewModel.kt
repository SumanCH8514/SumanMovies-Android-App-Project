package com.sumanonline.sumanmovies.tv.ui.screens.auth

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.auth.AuthUser
import com.sumanonline.sumanmovies.tv.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.tv.data.auth.GoogleSignInResult
import com.sumanonline.sumanmovies.tv.data.auth.QrCodeGenerator
import com.sumanonline.sumanmovies.tv.data.auth.TvAuthSessionManager
import com.sumanonline.sumanmovies.tv.data.auth.TvPairingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class TvSignInUiState(
    val pairingStatus: TvPairingStatus = TvPairingStatus.Idle,
    val qrBitmap: Bitmap? = null,
    val isGoogleSigningIn: Boolean = false,
    val errorMessage: String? = null,
    val signedInUser: AuthUser? = null,
    val isFirebaseConfigured: Boolean = false
)

class TvSignInViewModel(
    private val googleAuthManager: GoogleAuthManager,
    private val tvAuthSessionManager: TvAuthSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TvSignInUiState(
            signedInUser = googleAuthManager.currentUser.value,
            isFirebaseConfigured = googleAuthManager.isFirebaseConfigured
        )
    )
    val uiState: StateFlow<TvSignInUiState> = _uiState.asStateFlow()

    private var lastPayloadRendered: String? = null

    init {
        tvAuthSessionManager.startNewSession()

        viewModelScope.launch {
            tvAuthSessionManager.pairingStatus.collectLatest { status ->
                var bitmap = _uiState.value.qrBitmap
                if (status is TvPairingStatus.WaitingForScan && status.qrPayload != lastPayloadRendered) {
                    lastPayloadRendered = status.qrPayload
                    bitmap = QrCodeGenerator.generateBitmap(status.qrPayload, 520)
                }
                _uiState.value = _uiState.value.copy(
                    pairingStatus = status,
                    qrBitmap = bitmap
                )
            }
        }

        viewModelScope.launch {
            googleAuthManager.currentUser.collectLatest { user ->
                _uiState.value = _uiState.value.copy(signedInUser = user)
            }
        }
    }

    fun refreshQrCode() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
        tvAuthSessionManager.startNewSession()
    }

    fun signInWithGoogle(activityContext: Context, onSuccess: () -> Unit) {
        if (_uiState.value.isGoogleSigningIn) return
        _uiState.value = _uiState.value.copy(isGoogleSigningIn = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = googleAuthManager.signInWithGoogle(activityContext)) {
                is GoogleSignInResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isGoogleSigningIn = false,
                        signedInUser = result.user,
                        errorMessage = null
                    )
                    onSuccess()
                }

                GoogleSignInResult.Cancelled -> {
                    _uiState.value = _uiState.value.copy(isGoogleSigningIn = false)
                }

                is GoogleSignInResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isGoogleSigningIn = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        tvAuthSessionManager.stopSession()
    }
}
