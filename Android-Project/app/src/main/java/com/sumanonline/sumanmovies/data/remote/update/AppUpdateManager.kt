package com.sumanonline.sumanmovies.data.remote.update

import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.google.gson.annotations.SerializedName
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val assetName: String = "",
    val assetSizeBytes: Long = 0L,
    val isError: Boolean = false,
    val errorMessage: String? = null
) {
    val isDirectApk: Boolean
        get() = downloadUrl.endsWith(".apk", ignoreCase = true) ||
            assetName.endsWith(".apk", ignoreCase = true)
}

internal data class Changelog(
    val notes: String? = null,
    val message: String? = null,
    val canRetry: Boolean = false
)

private data class GithubRelease(
    @SerializedName("tag_name") val tag: String?,
    @SerializedName("body") val body: String?
)

class AppUpdateManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
    private val repoOwner: String = "SumanCH8514",
    private val repoName: String = "SumanMovies-Android-App-Project"
) {
    internal fun releasePage(version: String) =
        "https://github.com/$repoOwner/$repoName/releases/tag/v$version"

    internal suspend fun changelog(version: String, cache: SharedPreferences): Changelog =
        withContext(Dispatchers.IO) {
            val tag = "v$version"
            val cached = cache.getString("notes", null)?.takeIf {
                cache.getString("tag", null) == tag && it.isNotBlank()
            }
            val age = System.currentTimeMillis() - cache.getLong("updated", 0L)
            if (cached != null && age in 0 until TimeUnit.HOURS.toMillis(6)) {
                return@withContext Changelog(cached)
            }
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoOwner/$repoName/releases/tags/$tag")
                .header("User-Agent", "SumanMovies-Android-App")
                .header("Accept", "application/vnd.github+json")
                .build()
            val failure = if (cached != null) "Showing saved notes. GitHub couldn’t be refreshed."
                else "Couldn’t load release notes from GitHub. Check your connection and try again."
            try {
                client.newCall(request).execute().use { response ->
                    if (response.code == 404 && cached == null) {
                        return@withContext Changelog(message = "No GitHub release is available for $tag yet.")
                    }
                    if (!response.isSuccessful) throw IOException("GitHub HTTP ${response.code}")
                    val release = Gson().fromJson(response.body?.string(), GithubRelease::class.java)
                    if (release?.tag != tag) throw IOException("Unexpected release tag")
                    val body = release.body?.trim().orEmpty()
                    if (body.isBlank()) {
                        return@withContext Changelog(message = "This release has no published notes.")
                    }
                    cache.edit().putString("tag", tag).putString("notes", body)
                        .putLong("updated", System.currentTimeMillis()).apply()
                    Changelog(body)
                }
            } catch (_: IOException) {
                Changelog(cached, failure, canRetry = true)
            } catch (_: JsonSyntaxException) {
                Changelog(cached, failure, canRetry = true)
            }
        }

    suspend fun checkForUpdates(
        currentVersion: String = com.sumanonline.sumanmovies.BuildConfig.VERSION_NAME
    ): AppUpdateInfo = withContext(Dispatchers.IO) {
        val apiUrl = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
        val fallbackWebUrl = "https://github.com/$repoOwner/$repoName/releases"

        try {
            val request = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "SumanMovies-Android-App")
                .header("Accept", "application/vnd.github.v3+json")
                .build()

            val response = client.newCall(request).execute()

            if (response.code == 404) {
                return@withContext AppUpdateInfo(
                    hasUpdate = false,
                    currentVersion = currentVersion,
                    latestVersion = currentVersion,
                    releaseTitle = "SumanMovies v$currentVersion",
                    releaseNotes = "You have the latest official version installed."
                )
            }

            if (!response.isSuccessful) {
                return@withContext AppUpdateInfo(
                    hasUpdate = false,
                    currentVersion = currentVersion,
                    latestVersion = currentVersion,
                    isError = true,
                    errorMessage = "Server returned code ${response.code}"
                )
            }

            val body = response.body?.string() ?: return@withContext AppUpdateInfo(
                hasUpdate = false,
                currentVersion = currentVersion,
                latestVersion = currentVersion
            )

            val json = JsonParser.parseString(body).asJsonObject
            val rawTag = json.get("tag_name")?.asString ?: currentVersion
            val cleanLatest = rawTag.trim().removePrefix("v").removePrefix("V")
            val releaseTitle = json.get("name")?.asString ?: "SumanMovies v$cleanLatest"
            val releaseNotes = json.get("body")?.asString ?: "Performance improvements and new streaming features."
            val htmlUrl = json.get("html_url")?.asString ?: fallbackWebUrl

            var downloadUrl = htmlUrl
            var assetName = ""
            var assetSizeBytes = 0L
            val assets = json.getAsJsonArray("assets")
            if (assets != null) {
                val apkAssets = assets.mapNotNull { elem ->
                    val asset = elem.asJsonObject
                    val name = asset.get("name")?.asString ?: ""
                    if (name.endsWith(".apk", ignoreCase = true)) asset else null
                }
                val preferredAsset = apkAssets.firstOrNull { asset ->
                    val lower = (asset.get("name")?.asString ?: "").lowercase()
                    !lower.contains("-tv-") &&
                        !lower.contains("_tv_") &&
                        !lower.contains("android-tv") &&
                        !lower.contains("leanback") &&
                        !lower.contains("debug") &&
                        !lower.contains("unsigned")
                } ?: apkAssets.firstOrNull { asset ->
                    val lower = (asset.get("name")?.asString ?: "").lowercase()
                    !lower.contains("-tv-") &&
                        !lower.contains("_tv_") &&
                        !lower.contains("android-tv") &&
                        !lower.contains("leanback")
                } ?: apkAssets.firstOrNull()

                if (preferredAsset != null) {
                    downloadUrl = preferredAsset.get("browser_download_url")?.asString ?: htmlUrl
                    assetName = preferredAsset.get("name")?.asString ?: ""
                    assetSizeBytes = preferredAsset.get("size")?.asLong ?: 0L
                }
            }

            val hasUpdate = isNewerVersion(cleanLatest, currentVersion)

            AppUpdateInfo(
                hasUpdate = hasUpdate,
                currentVersion = currentVersion,
                latestVersion = cleanLatest,
                releaseTitle = releaseTitle,
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl,
                assetName = assetName,
                assetSizeBytes = assetSizeBytes
            )
        } catch (e: Exception) {
            AppUpdateInfo(
                hasUpdate = false,
                currentVersion = currentVersion,
                latestVersion = currentVersion,
                isError = true,
                errorMessage = e.localizedMessage ?: "Network connection failed"
            )
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        return try {
            val latestParts = latest.split(Regex("[^0-9]")).filter { it.isNotBlank() }.map { it.toInt() }
            val currentParts = current.split(Regex("[^0-9]")).filter { it.isNotBlank() }.map { it.toInt() }
            val maxLen = maxOf(latestParts.size, currentParts.size)

            for (i in 0 until maxLen) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l > c) return true
                if (l < c) return false
            }
            false
        } catch (_: Exception) {
            false
        }
    }
}
