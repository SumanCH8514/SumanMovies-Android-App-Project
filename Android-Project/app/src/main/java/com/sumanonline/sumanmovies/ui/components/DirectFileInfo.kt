package com.sumanonline.sumanmovies.ui.components

import androidx.compose.runtime.*
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.withoutAllMoviesHubTag
import com.sumanonline.sumanmovies.data.remote.allmovieshub.DirectFileMetadata
import com.sumanonline.sumanmovies.data.remote.allmovieshub.DirectFileProbe

internal data class DirectFileInfo(val name: String?, val size: String)

@Composable
internal fun rememberDirectFileInfo(stream: StreamSource): DirectFileInfo? {
    if (stream.provider != "allmovieshub" || !stream.directFile || stream.format.equals("HLS", true)) return null
    val url = stream.url
    val hint = remember(url) { DirectFileProbe.hint(url) }
    var result by remember(url, stream.headers) { mutableStateOf<DirectFileMetadata?>(null) }
    LaunchedEffect(url, stream.headers) {
        result = try {
            DirectFileProbe.lookup(url, stream.headers)
        } catch (_: IllegalArgumentException) {
            null
        } ?: DirectFileMetadata(null, null)
    }
    return DirectFileInfo(
        (result?.name ?: hint ?: stream.title)?.let(::withoutAllMoviesHubTag),
        result?.size ?: if (result == null) "Checking…" else "Size unavailable"
    )
}
