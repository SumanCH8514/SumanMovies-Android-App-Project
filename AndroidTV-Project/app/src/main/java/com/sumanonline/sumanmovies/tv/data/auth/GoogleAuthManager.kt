package com.sumanonline.sumanmovies.tv.data.auth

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
import com.google.firebase.FirebaseApp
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
    private val firebaseAuth: FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) Firebase.auth else null
    }.getOrNull()
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    private val _currentUser = MutableStateFlow(firebaseAuth?.currentUser?.toAuthUser())
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    val isFirebaseConfigured: Boolean
        get() = firebaseAuth != null

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _currentUser.value = auth.currentUser?.toAuthUser()
    }

    init {
        firebaseAuth?.addAuthStateListener(authStateListener)
    }

    fun getCurrentUid(): String? = firebaseAuth?.currentUser?.uid

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInResult {
        val auth = firebaseAuth ?: return GoogleSignInResult.Error(
            "Firebase is not configured for com.sumanonline.sumanmovies.tv yet. Add google-services.json and rebuild."
        )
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
            exchangeGoogleCredentialForFirebase(auth, credential)
        } catch (_: NoCredentialException) {
            try {
                val allAccountsOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .setNonce(hashedNonce)
                    .build()

                val credential = requestGoogleCredential(wrappedContext, allAccountsOption)
                exchangeGoogleCredentialForFirebase(auth, credential)
            } catch (_: GetCredentialCancellationException) {
                GoogleSignInResult.Cancelled
            } catch (_: NoCredentialException) {
                signInWithExplicitButtonFlow(wrappedContext, webClientId, hashedNonce, auth)
            } catch (e: GetCredentialException) {
                GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
            } catch (e: Exception) {
                GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
        }
    }

    suspend fun signInWithCustomToken(customToken: String): GoogleSignInResult {
        val auth = firebaseAuth ?: return GoogleSignInResult.Error(
            "Firebase is not configured for com.sumanonline.sumanmovies.tv."
        )
        return try {
            val authResult = auth.signInWithCustomToken(customToken).await()
            val user = authResult.user?.toAuthUser()
            if (user != null) {
                _currentUser.value = user
                GoogleSignInResult.Success(user)
            } else {
                GoogleSignInResult.Error("Failed to authenticate paired TV session.")
            }
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.message ?: "QR session sign-in failed.")
        }
    }

    private suspend fun signInWithExplicitButtonFlow(
        context: Context,
        webClientId: String,
        hashedNonce: String,
        auth: FirebaseAuth
    ): GoogleSignInResult {
        return try {
            val explicitOption = GetSignInWithGoogleOption.Builder(webClientId)
                .setNonce(hashedNonce)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(explicitOption)
                .build()
            val response = credentialManager.getCredential(
                request = request,
                context = context
            )
            exchangeGoogleCredentialForFirebase(auth, response.credential)
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(e.message ?: "No Google account available on this TV.")
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
        }
    }

    private suspend fun requestGoogleCredential(
        context: Context,
        googleIdOption: GetGoogleIdOption
    ): Credential {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return credentialManager.getCredential(
            request = request,
            context = context
        ).credential
    }

    private suspend fun exchangeGoogleCredentialForFirebase(
        auth: FirebaseAuth,
        credential: Credential
    ): GoogleSignInResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user?.toAuthUser()
                if (user != null) {
                    _currentUser.value = user
                    GoogleSignInResult.Success(user)
                } else {
                    GoogleSignInResult.Error("Firebase sign-in returned no user.")
                }
            } catch (e: GoogleIdTokenParsingException) {
                GoogleSignInResult.Error(e.message ?: "Invalid Google ID token.")
            } catch (e: Exception) {
                GoogleSignInResult.Error(e.message ?: "Firebase authentication failed.")
            }
        }
        return GoogleSignInResult.Error("Unsupported credential type returned.")
    }

    suspend fun signOut() {
        firebaseAuth?.signOut()
        _currentUser.value = null
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
        } catch (_: Exception) {
        }
    }

    private fun resolveWebClientId(): String? {
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        if (resId == 0) return null
        return appContext.getString(resId).trim().takeIf { it.isNotEmpty() }
    }

    private fun generateSecureNonce(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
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
}
