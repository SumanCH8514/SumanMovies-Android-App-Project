package com.sumanonline.sumanmovies.ui.screens.uhdmovies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogScreenContent

@Composable
fun UHDMoviesScreen(
    viewModel: UHDMoviesViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    ProviderCatalogScreenContent(
        providerName = "UHDMovies",
        subtitle = "4K HDR, 2160p HEVC & 1080p 10Bit Direct",
        searchPlaceholder = "Search UHDMovies (4K movies, series, dual audio)...",
        tabs = viewModel.tabs,
        state = state,
        onBack = onBack,
        onRefresh = { viewModel.refresh() },
        onQueryChange = { viewModel.onQueryChange(it) },
        onSearchImmediately = { viewModel.searchImmediately() },
        onClearSearch = { viewModel.clearSearch() },
        onSelectTab = { viewModel.selectTab(it) },
        onOpenGenreSheet = { viewModel.openGenreSheet() },
        onCloseGenreSheet = { viewModel.closeGenreSheet() },
        onSelectGenre = { viewModel.selectGenre(it) },
        onClearGenre = { viewModel.clearGenre() },
        onLoadNextPage = { viewModel.loadNextPage() },
        onMediaClick = onMediaClick,
        modifier = modifier,
        genreChipInsertIndex = 3
    )
}
