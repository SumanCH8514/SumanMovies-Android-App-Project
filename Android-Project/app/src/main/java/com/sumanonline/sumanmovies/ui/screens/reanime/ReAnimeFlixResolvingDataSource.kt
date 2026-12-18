package com.sumanonline.sumanmovies.ui.screens.reanime

import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource

@OptIn(UnstableApi::class)
class ReAnimeFlixResolvingDataSourceFactory(
    upstreamFactory: DataSource.Factory,
    private val accessId: String,
    initialUrl: String,
    private val refreshUrl: (String) -> String?,
    private val refreshMarginSeconds: Long = 90L,
    private val failureBackoffMs: Long = 10_000L
) : DataSource.Factory {

    private val initialUri: Uri = initialUrl.toUri()
    private val lock = Any()

    @Volatile
    private var currentUrl: String = initialUrl

    @Volatile
    private var lastFailureAtMs: Long = 0L

    private val expRegex = Regex("""[?&]exp=(\d+)""")

    private val delegate = ResolvingDataSource.Factory(
        upstreamFactory,
        ResolvingDataSource.Resolver { dataSpec: DataSpec ->
            resolveSpec(dataSpec)
        }
    )

    override fun createDataSource(): DataSource {
        return delegate.createDataSource()
    }

    private fun resolveSpec(dataSpec: DataSpec): DataSpec {
        val requestUri = dataSpec.uri
        if (!matchesVideoTarget(requestUri)) {
            return dataSpec
        }

        val activeUrl = currentUrl
        if (!isExpiringSoon(activeUrl)) {
            return if (requestUri.toString() != activeUrl) {
                dataSpec.buildUpon().setUri(activeUrl.toUri()).build()
            } else {
                dataSpec
            }
        }

        val resolvedUrl = synchronized(lock) {
            val latest = currentUrl
            if (!isExpiringSoon(latest)) {
                return@synchronized latest
            }
            val nowMs = System.currentTimeMillis()
            if (lastFailureAtMs > 0L && nowMs - lastFailureAtMs < failureBackoffMs) {
                return@synchronized latest
            }
            val fresh = try {
                refreshUrl(accessId)
            } catch (_: Throwable) {
                null
            }
            if (!fresh.isNullOrBlank()) {
                currentUrl = fresh
                lastFailureAtMs = 0L
                fresh
            } else {
                lastFailureAtMs = nowMs
                latest
            }
        }

        return if (resolvedUrl != requestUri.toString()) {
            dataSpec.buildUpon().setUri(resolvedUrl.toUri()).build()
        } else {
            dataSpec
        }
    }

    private fun matchesVideoTarget(uri: Uri): Boolean {
        val targetHost = initialUri.host?.lowercase()
        val requestHost = uri.host?.lowercase()
        if (targetHost.isNullOrBlank() || requestHost.isNullOrBlank()) {
            return false
        }
        return requestHost == targetHost && uri.encodedPath == initialUri.encodedPath
    }

    private fun isExpiringSoon(url: String): Boolean {
        val match = expRegex.find(url) ?: return false
        val expSec = match.groupValues[1].toLongOrNull() ?: return false
        val nowSec = System.currentTimeMillis() / 1000L
        return (expSec - nowSec) <= refreshMarginSeconds
    }
}
