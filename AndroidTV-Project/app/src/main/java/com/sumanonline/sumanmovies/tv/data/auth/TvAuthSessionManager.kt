package com.sumanonline.sumanmovies.tv.data.auth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

sealed class TvPairingStatus {
    data object Idle : TvPairingStatus()
    data object Creating : TvPairingStatus()
    data class WaitingForScan(
        val sessionId: String,
        val pairingCode: String,
        val qrPayload: String,
        val remainingSeconds: Int
    ) : TvPairingStatus()

    data object Authenticating : TvPairingStatus()
    data class Approved(val user: AuthUser) : TvPairingStatus()
    data class Expired(val message: String) : TvPairingStatus()
    data class Error(val message: String) : TvPairingStatus()
}

class TvAuthSessionManager(
    context: Context,
    private val googleAuthManager: GoogleAuthManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val firestore: FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) Firebase.firestore else null
    }.getOrNull()

    private val _pairingStatus = MutableStateFlow<TvPairingStatus>(TvPairingStatus.Idle)
    val pairingStatus: StateFlow<TvPairingStatus> = _pairingStatus.asStateFlow()

    private var sessionListener: ListenerRegistration? = null
    private var countdownJob: Job? = null

    fun startNewSession() {
        stopSession()
        val sessionId = UUID.randomUUID().toString()
        val pairingCode = generatePairingCode()
        val qrPayload = "sumanmovies://tv-login?session=$sessionId&code=$pairingCode"
        val now = System.currentTimeMillis()
        val expiresAt = now + SESSION_TTL_MS

        val db = firestore
        if (db == null) {
            _pairingStatus.value = TvPairingStatus.WaitingForScan(
                sessionId = sessionId,
                pairingCode = pairingCode,
                qrPayload = qrPayload,
                remainingSeconds = (SESSION_TTL_MS / 1000L).toInt()
            )
            startCountdown(expiresAt)
            return
        }

        _pairingStatus.value = TvPairingStatus.Creating
        scope.launch {
            try {
                db.collection(COLLECTION_TV_SESSIONS)
                    .document(sessionId)
                    .set(
                        mapOf(
                            "sessionId" to sessionId,
                            "code" to pairingCode,
                            "status" to STATUS_PENDING,
                            "deviceName" to "${Build.MANUFACTURER} ${Build.MODEL}",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "expiresAtMs" to expiresAt
                        )
                    )
                    .await()

                _pairingStatus.value = TvPairingStatus.WaitingForScan(
                    sessionId = sessionId,
                    pairingCode = pairingCode,
                    qrPayload = qrPayload,
                    remainingSeconds = (SESSION_TTL_MS / 1000L).toInt()
                )
                attachSessionListener(db, sessionId)
                startCountdown(expiresAt)
            } catch (e: Exception) {
                _pairingStatus.value = TvPairingStatus.Error(
                    e.message ?: "Unable to start QR pairing session."
                )
            }
        }
    }

    fun stopSession() {
        sessionListener?.remove()
        sessionListener = null
        countdownJob?.cancel()
        countdownJob = null
    }

    private fun attachSessionListener(db: FirebaseFirestore, sessionId: String) {
        sessionListener?.remove()
        sessionListener = db.collection(COLLECTION_TV_SESSIONS)
            .document(sessionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _pairingStatus.value = TvPairingStatus.Error(
                        error.message ?: "Lost connection to pairing session."
                    )
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) return@addSnapshotListener

                val status = snapshot.getString("status") ?: return@addSnapshotListener
                if (status == STATUS_APPROVED) {
                    val customToken = snapshot.getString("customToken")
                    if (!customToken.isNullOrBlank()) {
                        completePairingWithToken(db, sessionId, customToken)
                    } else {
                        _pairingStatus.value = TvPairingStatus.Error(
                            "Mobile approval missing verification token."
                        )
                    }
                } else if (status == STATUS_EXPIRED) {
                    stopSession()
                    _pairingStatus.value = TvPairingStatus.Expired("Pairing code expired.")
                }
            }
    }

    private fun completePairingWithToken(
        db: FirebaseFirestore,
        sessionId: String,
        customToken: String
    ) {
        stopSession()
        _pairingStatus.value = TvPairingStatus.Authenticating
        scope.launch {
            when (val result = googleAuthManager.signInWithCustomToken(customToken)) {
                is GoogleSignInResult.Success -> {
                    runCatching {
                        db.collection(COLLECTION_TV_SESSIONS)
                            .document(sessionId)
                            .update(
                                mapOf(
                                    "status" to STATUS_CONSUMED,
                                    "customToken" to FieldValue.delete(),
                                    "consumedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            .await()
                    }
                    _pairingStatus.value = TvPairingStatus.Approved(result.user)
                }

                is GoogleSignInResult.Error -> {
                    _pairingStatus.value = TvPairingStatus.Error(result.message)
                }

                GoogleSignInResult.Cancelled -> {
                    _pairingStatus.value = TvPairingStatus.Expired("Sign-in cancelled.")
                }
            }
        }
    }

    private fun startCountdown(expiresAtMs: Long) {
        countdownJob?.cancel()
        countdownJob = scope.launch {
            while (true) {
                val remaining = ((expiresAtMs - System.currentTimeMillis()) / 1000L).toInt()
                val current = _pairingStatus.value
                if (remaining <= 0) {
                    stopSession()
                    _pairingStatus.value = TvPairingStatus.Expired("QR code expired. Generate a new code.")
                    break
                }
                if (current is TvPairingStatus.WaitingForScan) {
                    _pairingStatus.value = current.copy(remainingSeconds = remaining)
                }
                delay(1_000L)
            }
        }
    }

    private fun generatePairingCode(): String {
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(PAIRING_ALPHABET[random.nextInt(PAIRING_ALPHABET.length)])
            }
        }
    }

    companion object {
        private const val COLLECTION_TV_SESSIONS = "tv_login_sessions"
        private const val STATUS_PENDING = "pending"
        private const val STATUS_APPROVED = "approved"
        private const val STATUS_CONSUMED = "consumed"
        private const val STATUS_EXPIRED = "expired"
        private const val SESSION_TTL_MS = 5 * 60 * 1000L
        private const val PAIRING_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }
}

object QrCodeGenerator {
    fun generateBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1
            )
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }
}
