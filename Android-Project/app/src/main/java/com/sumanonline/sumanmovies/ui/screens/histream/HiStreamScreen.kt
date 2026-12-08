package com.sumanonline.sumanmovies.ui.screens.histream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogScreenContent

@Composable
fun HiStreamScreen(
    viewModel: HiStreamViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    ProviderCatalogScreenContent(
        providerName = "HiStream",
        subtitle = "Direct High-Speed MKV, Multi-Audio & OTT Releases",
        searchPlaceholder = "Search HiStream (movies, web series, anime)...",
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
        modifier = modifier
    )
}
