package com.sumanonline.sumanmovies.data.remote

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ProviderDomainManager {

    private const val PREFS_NAME = "provider_domain_cache"
    private const val KEY_DOMAINS_JSON = "domains_json"
    private const val KEY_LAST_FETCHED_AT = "last_fetched_at"
    private const val DEFAULT_CACHE_TTL_MS = 6L * 60L * 60L * 1000L
    private const val DEFAULT_ENDPOINT_URL = "https://api.sumanmovies.sumanonline.com/api/v1/providers/domains"

    private val domainMap = ConcurrentHashMap<String, String>()
    private val syncMutex = Mutex()

    @Volatile
    private var endpointUrl: String = DEFAULT_ENDPOINT_URL

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var lastFetchedAt: Long = 0L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun init(context: Context, backendBaseUrl: String? = null) {
        if (!backendBaseUrl.isNullOrBlank()) {
            val normalized = backendBaseUrl.trim().trimEnd('/')
            endpointUrl = "$normalized/api/v1/providers/domains"
        }
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        lastFetchedAt = sp.getLong(KEY_LAST_FETCHED_AT, 0L)
        val cachedJson = sp.getString(KEY_DOMAINS_JSON, null)
        if (!cachedJson.isNullOrBlank()) {
            applyJsonString(cachedJson)
        }
    }

    fun getBaseUrl(
        providerKey: String,
        defaultUrl: String = "",
        keepTrailingSlash: Boolean = false
    ): String {
        val raw = domainMap[providerKey.lowercase()] ?: defaultUrl
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (keepTrailingSlash) {
            if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        } else {
            trimmed.trimEnd('/')
        }
    }

    fun getHost(providerKey: String, defaultHost: String = ""): String {
        val url = getBaseUrl(providerKey, if (defaultHost.isNotBlank()) "https://$defaultHost" else "")
        if (url.isBlank()) return ""
        return url.removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
            .ifBlank { defaultHost }
    }

    suspend fun syncIfNeeded(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!force && isCacheFresh()) {
            return@withContext
        }

        syncMutex.withLock {
            if (!force && isCacheFresh()) {
                return@withLock
            }

            try {
                val request = Request.Builder()
                    .url(endpointUrl)
                    .header("Cache-Control", "no-cache")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withLock
                    val body = response.body?.string() ?: return@withLock
                    val root = JSONObject(body)
                    val providersObj = root.optJSONObject("providers") ?: root
                    val serialized = providersObj.toString()
                    if (applyJsonString(serialized)) {
                        val fetchedTime = System.currentTimeMillis()
                        lastFetchedAt = fetchedTime
                        prefs?.edit()
                            ?.putString(KEY_DOMAINS_JSON, serialized)
                            ?.putLong(KEY_LAST_FETCHED_AT, fetchedTime)
                            ?.apply()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun isCacheFresh(): Boolean {
        if (lastFetchedAt <= 0L || domainMap.isEmpty()) return false
        val now = System.currentTimeMillis()
        return now >= lastFetchedAt && (now - lastFetchedAt) < DEFAULT_CACHE_TTL_MS
    }

    private fun applyJsonString(jsonStr: String): Boolean {
        return try {
            val obj = JSONObject(jsonStr)
            val parsed = HashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key, "").trim()
                if (value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true)) {
                    parsed[key.trim().lowercase()] = value
                }
            }
            if (parsed.isNotEmpty()) {
                domainMap.clear()
                domainMap.putAll(parsed)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
