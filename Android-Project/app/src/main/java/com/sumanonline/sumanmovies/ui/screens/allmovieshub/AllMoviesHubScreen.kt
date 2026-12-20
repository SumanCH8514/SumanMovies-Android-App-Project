package com.sumanonline.sumanmovies.ui.screens.allmovieshub

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.ui.components.FilteredProviderCatalog

@Composable
fun AllMoviesHubScreen(
    viewModel: AllMoviesHubViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val paths by viewModel.menu.collectAsState()
    val logos by viewModel.logos.collectAsState()
    val groups = remember(paths) { AllMoviesFilters.groups(paths) }
    FilteredProviderCatalog(
        providerName = "AllMoviesHub",
        subtitle = "Movies, series & dual audio",
        searchPlaceholder = "Search AllMoviesHub (movies, series, dual audio)...",
        viewModel = viewModel,
        groups = groups,
        platformFor = { platformFor(it, logos) },
        onBack = onBack,
        onMediaClick = onMediaClick,
        modifier = modifier
    )
}

private fun platformFor(path: String, logos: Map<String, HiStreamPlatform>): HiStreamPlatform =
    logos[AllMoviesFilters.logoKey(path)] ?: AllMoviesFilters.platforms.first { it.key == path }

