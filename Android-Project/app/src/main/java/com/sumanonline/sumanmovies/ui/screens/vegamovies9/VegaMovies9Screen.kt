package com.sumanonline.sumanmovies.ui.screens.vegamovies9

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.remote.vegamovies9.VegaMovies9Client
import com.sumanonline.sumanmovies.ui.components.FilteredProviderCatalog

@Composable
fun VegaMovies9Screen(
    viewModel: VegaMovies9ViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit
) {
    val groups by viewModel.groups.collectAsState()
    val logos by viewModel.logos.collectAsState()
    FilteredProviderCatalog(
        providerName = "VegaMovies9",
        subtitle = "Movies, series & GDFlix direct streams",
        searchPlaceholder = "Search loaded titles…",
        viewModel = viewModel,
        groups = groups,
        platformFor = { tag ->
            val key = tag.substringAfter(':')
            val logo = when (key) {
                "nf" -> "netflix"
                "jhs" -> "hotstar"
                "amzn" -> "prime"
                else -> key
            }
            logos[logo] ?: HiStreamPlatform(
                key,
                VegaMovies9Client.platforms.getValue(key),
                null,
                key.take(2).uppercase()
            )
        },
        onBack = onBack,
        onMediaClick = onMediaClick
    )
}
