package com.sumanonline.sumanmovies.ui.components

import androidx.compose.runtime.*
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.withoutAllMoviesHubTag
import com.sumanonline.sumanmovies.data.remote.allmovieshub.DirectFileMetadata
import com.sumanonline.sumanmovies.data.remote.allmovieshub.DirectFileProbe

internal data class DirectFileInfo(val name: String?, val size: String)

@Composable
internal fun rememberDirectFileInfo(
    stream: StreamSource,
    overrideUrl: String = stream.url
): DirectFileInfo? {
    val targetUrl = overrideUrl.trim()
    val lowUrl = targetUrl.lowercase()
    if (targetUrl.isBlank() || !stream.directFile ||
        stream.format.equals("HLS", true) ||
        stream.format.equals("DASH", true) ||
        lowUrl.contains(".m3u8") ||
        lowUrl.contains(".mpd")
    ) {
        return null
    }
    val hint = remember(targetUrl) { DirectFileProbe.hint(targetUrl) }
    var result by remember(targetUrl, stream.headers) { mutableStateOf<DirectFileMetadata?>(null) }
    LaunchedEffect(targetUrl, stream.headers) {
        result = try {
            DirectFileProbe.lookup(targetUrl, stream.headers)
        } catch (_: IllegalArgumentException) {
            null
        } ?: DirectFileMetadata(null, null)
    }
    val rawName = result?.name ?: hint
    val cleanedName = rawName?.let {
        if (stream.provider.equals("allmovieshub", true)) withoutAllMoviesHubTag(it) else it
    }
    return DirectFileInfo(
        cleanedName,
        result?.size ?: if (result == null) "Checking…" else "Size unavailable"
    )
}
