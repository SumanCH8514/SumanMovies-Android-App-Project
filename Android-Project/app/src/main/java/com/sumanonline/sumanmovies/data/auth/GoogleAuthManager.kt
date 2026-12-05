package com.sumanonline.sumanmovies.data.auth

import android.content.Context
import android.content.MutableContextWrapper
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom

data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val isEmailVerified: Boolean
)

sealed class GoogleSignInResult {
    data class Success(val user: AuthUser) : GoogleSignInResult()
    data object Cancelled : GoogleSignInResult()
    data class Error(val message: String) : GoogleSignInResult()
}

class GoogleAuthManager(context: Context) {

    private val appContext = context.applicationContext
    private val firebaseAuth: FirebaseAuth = Firebase.auth
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    private val _currentUser = MutableStateFlow(firebaseAuth.currentUser?.toAuthUser())
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _currentUser.value = auth.currentUser?.toAuthUser()
    }

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
    }

    fun getCurrentUid(): String? = firebaseAuth.currentUser?.uid

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInResult {
        val webClientId = resolveWebClientId()
        if (webClientId.isNullOrBlank()) {
            return GoogleSignInResult.Error(
                "Google Sign-In is not configured yet. Enable Google provider in Firebase Console and update google-services.json."
            )
        }

        val wrappedContext = MutableContextWrapper(activityContext)
        val rawNonce = generateSecureNonce()
        val hashedNonce = sha256Hex(rawNonce)

        return try {
            val authorizedOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .setNonce(hashedNonce)
                .build()

            val credential = requestGoogleCredential(wrappedContext, authorizedOption)
            exchangeGoogleCredentialForFirebase(credential)
        } catch (_: NoCredentialException) {
            try {
                val allAccountsOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setNonce(hashedNonce)
                    .build()

                val credential = requestGoogleCredential(wrappedContext, allAccountsOption)
                exchangeGoogleCredentialForFirebase(credential)
            } catch (_: NoCredentialException) {
                try {
                    val buttonFlowOption = GetSignInWithGoogleOption.Builder(webClientId)
                        .setNonce(hashedNonce)
                        .build()
                    val credential = requestGoogleCredential(wrappedContext, buttonFlowOption)
                    exchangeGoogleCredentialForFirebase(credential)
                } catch (_: GetCredentialCancellationException) {
                    GoogleSignInResult.Cancelled
                } catch (e: GetCredentialException) {
                    GoogleSignInResult.Error(e.errorMessage?.toString() ?: "No Google account found on this device.")
                } catch (e: Exception) {
                    GoogleSignInResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
                }
            } catch (_: GetCredentialCancellationException) {
                GoogleSignInResult.Cancelled
            } catch (e: GetCredentialException) {
                GoogleSignInResult.Error(e.errorMessage?.toString() ?: "Google Sign-In failed.")
            } catch (e: Exception) {
                GoogleSignInResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(e.errorMessage?.toString() ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    suspend fun signOut() {
        firebaseAuth.signOut()
        _currentUser.value = null
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
        }
    }

    private suspend fun requestGoogleCredential(
        context: Context,
        option: androidx.credentials.CredentialOption
    ): Credential {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val response = credentialManager.getCredential(
            request = request,
            context = context
        )
        return response.credential
    }

    private suspend fun exchangeGoogleCredentialForFirebase(credential: Credential): GoogleSignInResult {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleSignInResult.Error("Unsupported credential type returned.")
        }

        val googleIdTokenCredential = try {
            GoogleIdTokenCredential.createFrom(credential.data)
        } catch (e: GoogleIdTokenParsingException) {
            return GoogleSignInResult.Error(e.localizedMessage ?: "Invalid Google ID token.")
        }

        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
        val user = authResult.user?.toAuthUser()
            ?: return GoogleSignInResult.Error("Authentication succeeded but user profile is unavailable.")

        _currentUser.value = user
        return GoogleSignInResult.Success(user)
    }

    private fun resolveWebClientId(): String? {
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        if (resId == 0) return null
        return runCatching { appContext.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun generateSecureNonce(): String {
        val randomBytes = ByteArray(32)
        SecureRandom().nextBytes(randomBytes)
        return Base64.encodeToString(
            randomBytes,
            Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun FirebaseUser.toAuthUser(): AuthUser {
        return AuthUser(
            uid = uid,
            email = email,
            displayName = displayName,
            photoUrl = photoUrl?.toString(),
            isEmailVerified = isEmailVerified
        )
    }

    suspend fun getIdToken(forceRefresh: Boolean = false): String? {
        return runCatching {
            firebaseAuth.currentUser?.getIdToken(forceRefresh)?.await()?.token
        }.getOrNull()
    }
}
