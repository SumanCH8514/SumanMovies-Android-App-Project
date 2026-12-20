package com.sumanonline.sumanmovies.ui.screens.vegamovies9

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.remote.vegamovies9.VegaMovies9Client
import com.sumanonline.sumanmovies.ui.components.FilteredProviderCatalog
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException

@Composable
fun VegaMovies9Screen(viewModel: VegaMovies9ViewModel, onBack: () -> Unit) {
    val groups by viewModel.groups.collectAsState()
    val logos by viewModel.logos.collectAsState()
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    FilteredProviderCatalog(
        providerName = "VegaMovies9",
        subtitle = "Movies, series & multi-audio titles",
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
            logos[logo] ?: HiStreamPlatform(key, VegaMovies9Client.platforms.getValue(key),
                null, key.take(2).uppercase())
        },
        onBack = onBack,
        onMediaClick = { selected = it }
    )
    selected?.let { QualitySheet(it) { selected = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QualitySheet(media: MediaItem, dismiss: () -> Unit) {
    val context = LocalContext.current
    val handler = LocalUriHandler.current
    val accent = LocalAppAccent.current.color
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember(attempt) { mutableStateOf<Pair<String, List<VegaMovies9Client.Link>>?>(null) }
    var error by remember(attempt) { mutableStateOf<String?>(null) }
    LaunchedEffect(media.id, attempt) {
        try {
            result = VegaMovies9Client.links(media)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Could not load quality options."
        }
    }
    fun open(url: String) {
        runCatching { handler.openUri(url) }.onFailure {
            Toast.makeText(context, "Unable to open this link.", Toast.LENGTH_SHORT).show()
        }
    }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = CardDark) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 550.dp),
            contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(media.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("VegaMovies9 · Links open in your browser", color = TextSecondary)
            }
            val loaded = result
            if (loaded == null) {
                item {
                    if (error == null) LinearProgressIndicator(color = accent)
                    else Column {
                        Text(error.orEmpty(), color = TextSecondary)
                        TextButton(onClick = { attempt++ }) { Text("Retry", color = accent) }
                    }
                }
            } else {
                if (loaded.second.isEmpty()) item {
                    Text("No quality links found. Check the original page.", color = TextSecondary)
                }
                items(loaded.second, key = { it.url }) { link ->
                    OutlinedCard(onClick = { open(link.url) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(link.title, style = MaterialTheme.typography.titleMedium)
                            Text(link.label.ifBlank { "Open link" }, color = accent)
                        }
                    }
                }
                item {
                    TextButton(onClick = { open(loaded.first) }) {
                        Text("Open original page", color = accent)
                    }
                }
            }
        }
    }
}
