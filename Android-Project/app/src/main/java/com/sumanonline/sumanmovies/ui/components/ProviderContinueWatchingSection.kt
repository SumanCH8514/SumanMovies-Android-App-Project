package com.sumanonline.sumanmovies.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary

fun WatchHistoryEntity.toResumeMediaItem(): MediaItem {
    val parsedType = when (mediaType.uppercase()) {
        "SERIES" -> MediaType.SERIES
        "ANIME" -> MediaType.ANIME
        "DRAMA" -> MediaType.DRAMA
        "TV_CHANNEL" -> MediaType.TV_CHANNEL
        else -> MediaType.MOVIE
    }
    return MediaItem(
        id = mediaId,
        title = title,
        mediaType = parsedType,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        provider = providerName?.lowercase() ?: mediaId.substringBefore(":")
    )
}

@Composable
fun ProviderContinueWatchingSection(
    providerKey: String,
    mediaIdPrefix: String = providerKey.lowercase(),
    onResume: (WatchHistoryEntity) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Continue Watching"
) {
    val repository = remember { SumanMoviesApp.get().mediaRepository }
    val itemsFlow = remember(providerKey, mediaIdPrefix) {
        repository.getContinueWatchingByProviderFlow(providerKey, mediaIdPrefix)
    }
    val items by itemsFlow.collectAsState(initial = emptyList())

    AnimatedVisibility(
        visible = items.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    text = "${items.size} in progress",
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { entity ->
                    ContinueWatchingCard(
                        item = entity,
                        onResumeClick = { onResume(entity) }
                    )
                }
            }
        }
    }
}
