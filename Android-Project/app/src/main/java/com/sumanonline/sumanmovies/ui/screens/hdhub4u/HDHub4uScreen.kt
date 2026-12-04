package com.sumanonline.sumanmovies.ui.screens.hdhub4u

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogScreenContent

@Composable
fun HDHub4uScreen(
    viewModel: HDHub4uViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    ProviderCatalogScreenContent(
        providerName = "HDHub4u",
        subtitle = "Bollywood, Hollywood & Dual Audio • Direct Streams",
        searchPlaceholder = "Search HDHub4u (e.g. Pushpa, Stree, Batman)...",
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
