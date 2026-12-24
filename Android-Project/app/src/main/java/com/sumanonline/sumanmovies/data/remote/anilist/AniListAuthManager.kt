package com.sumanonline.sumanmovies.data.remote.anilist

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AniListAccountState(
    val connected: Boolean = false,
    val userId: Int? = null,
    val username: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val lastSyncedAtMs: Long = 0L,
    val syncLabel: String = "Not connected"
)

class AniListAuthManager(context: Context) {
    private val prefs = context.getSharedPreferences("sumanmovies_anilist_auth", Context.MODE_PRIVATE)
    private val keyAlias = "sumanmovies_anilist_token_key"

    private val _accountState = MutableStateFlow(loadState())
    val accountState: StateFlow<AniListAccountState> = _accountState.asStateFlow()

    private fun loadState(): AniListAccountState {
        val hasToken = !getAccessToken().isNullOrBlank()
        val username = prefs.getString("username", "").orEmpty()
        val uid = prefs.getInt("user_id", -1).takeIf { it > 0 }
        val lastSync = prefs.getLong("last_synced_at", 0L)
        return AniListAccountState(
            connected = hasToken && username.isNotBlank(),
            userId = uid,
            username = username,
            avatarUrl = prefs.getString("avatar_url", null),
            bannerUrl = prefs.getString("banner_url", null),
            lastSyncedAtMs = lastSync,
            syncLabel = if (hasToken && username.isNotBlank()) "Synced" else "Not connected"
        )
    }

    fun getClientId(): String {
        val saved = prefs.getString("client_id", null)?.trim().orEmpty()
        if (saved.isNotBlank()) return saved
        return com.sumanonline.sumanmovies.BuildConfig.ANILIST_CLIENT_ID.trim()
    }

    fun saveClientId(clientId: String) {
        prefs.edit().putString("client_id", clientId.trim()).apply()
    }

    @Volatile
    var lastConfigError: String? = null
        private set

    suspend fun fetchClientIdFromBackend(
        backendBaseUrl: String = com.sumanonline.sumanmovies.BuildConfig.BACKEND_BASE_URL
    ): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        lastConfigError = null
        try {
            val base = backendBaseUrl.trim().trimEnd('/')
            if (base.isBlank()) {
                lastConfigError = "Empty backend URL"
                return@withContext null
            }
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val req = okhttp3.Request.Builder()
                .url("$base/api/v1/anilist/config")
                .header("Accept", "application/json")
                .header("User-Agent", "SumanMovies/1.3.0 (Android)")
                .header("Cache-Control", "no-cache")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    lastConfigError = "HTTP ${resp.code}"
                    return@withContext null
                }
                val body = resp.body?.string() ?: run {
                    lastConfigError = "Empty response"
                    return@withContext null
                }
                val cid = org.json.JSONObject(body).optString("clientId", "").trim()
                if (cid.isNotBlank()) {
                    saveClientId(cid)
                    cid
                } else {
                    lastConfigError = "Missing clientId"
                    null
                }
            }
        } catch (e: Exception) {
            lastConfigError = e.message ?: "Network error"
            null
        }
    }

    fun buildAuthorizeUrl(clientId: String = getClientId()): String {
        val cleanId = clientId.trim()
        return "https://anilist.co/api/v2/oauth/authorize?client_id=$cleanId&response_type=token"
    }

    fun saveTokenAndProfile(
        accessToken: String,
        userId: Int,
        username: String,
        avatarUrl: String?,
        bannerUrl: String?
    ) {
        val encrypted = encryptToken(accessToken)
        prefs.edit()
            .putString("token_enc", encrypted)
            .putInt("user_id", userId)
            .putString("username", username)
            .putString("avatar_url", avatarUrl)
            .putString("banner_url", bannerUrl)
            .putLong("last_synced_at", System.currentTimeMillis())
            .apply()
        _accountState.value = AniListAccountState(
            connected = true,
            userId = userId,
            username = username,
            avatarUrl = avatarUrl,
            bannerUrl = bannerUrl,
            lastSyncedAtMs = System.currentTimeMillis(),
            syncLabel = "Synced"
        )
    }

    fun updateSyncStatus(label: String, syncedNow: Boolean = false) {
        val ts = if (syncedNow) System.currentTimeMillis() else _accountState.value.lastSyncedAtMs
        if (syncedNow) {
            prefs.edit().putLong("last_synced_at", ts).apply()
        }
        _accountState.value = _accountState.value.copy(
            lastSyncedAtMs = ts,
            syncLabel = label
        )
    }

    fun getAccessToken(): String? {
        val enc = prefs.getString("token_enc", null) ?: return null
        return decryptToken(enc)
    }

    fun disconnect() {
        prefs.edit().clear().apply()
        _accountState.value = AniListAccountState()
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encryptToken(plain: String): String {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    private fun decryptToken(encoded: String): String? {
        return try {
            val parts = encoded.split(":")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
