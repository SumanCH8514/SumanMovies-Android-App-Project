package com.sumanonline.sumanmovies.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamDropdownChip
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamOptionGridBottomSheet
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamPlatformLogo
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre

@Composable
internal fun FilteredProviderCatalog(
    providerName: String,
    subtitle: String,
    searchPlaceholder: String,
    viewModel: BaseProviderCatalogViewModel,
    groups: Map<String, List<ProviderCatalogGenre>>,
    platformFor: (String) -> HiStreamPlatform,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    var picker by rememberSaveable { mutableStateOf<String?>(null) }

    ProviderCatalogScreenContent(
        providerName = providerName,
        subtitle = subtitle,
        searchPlaceholder = searchPlaceholder,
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
        additionalFilters = {
            groups.forEach { (group, options) ->
                item(key = "$providerName-$group") {
                    val selected = state.selectedGenre?.takeIf { it in options && state.query.isBlank() }
                    HiStreamDropdownChip(
                        label = selected?.name ?: group,
                        isSelected = selected != null,
                        accent = accent,
                        contentDescription = "Choose $group",
                        leadingIcon = if (group == "Providers" && selected != null) {
                            { HiStreamPlatformLogo(platformFor(selected.filterValue), sizeDp = 18) }
                        } else null,
                        onClick = { picker = group }
                    )
                }
            }
        }
    )
    picker?.let { group ->
        val options = groups[group].orEmpty()
        val subtitle = when {
            options.isEmpty() && state.isLoading -> "Loading categories…"
            options.isEmpty() -> "No categories available. Refresh the catalog to retry."
            group == "Language" -> "Choose a language or audio collection"
            group == "Providers" -> "Choose a streaming collection on $providerName"
            else -> "Choose a release year"
        }
        HiStreamOptionGridBottomSheet(
            title = when (group) {
                "Years" -> "Browse by Year"
                "Providers" -> "Browse by Provider"
                else -> "Browse by Language"
            },
            subtitle = subtitle,
            options = options,
            selectedOption = state.selectedGenre?.takeIf { it in options },
            clearLabel = "Clear filter",
            accent = accent,
            bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            optionIcon = if (group == "Providers") { option ->
                HiStreamPlatformLogo(platformFor(option.filterValue), sizeDp = 28)
            } else null,
            onSelect = { option ->
                picker = null
                viewModel.selectGenre(option)
            },
            onClear = {
                picker = null
                viewModel.selectTab("all")
            },
            onDismiss = { picker = null }
        )
    }
}
