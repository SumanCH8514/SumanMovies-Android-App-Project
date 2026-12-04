package com.sumanonline.sumanmovies.ui.screens.dramachi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogScreenContent

@Composable
fun DramachiScreen(
    viewModel: DramachiViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    ProviderCatalogScreenContent(
        providerName = "Dramachi",
        subtitle = "K-Dramas, C-Dramas, Asian Series & Movies",
        searchPlaceholder = "Search Dramachi (e.g. Vincenzo, Goblin, Queen of Tears)...",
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
