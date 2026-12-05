package com.sumanonline.sumanmovies.tv.ui.screens.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.ui.screens.home.TvProviderShortcut
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface

@Composable
fun TvProvidersScreen(
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onProviderClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color

    val providers = listOf(
        TvProviderShortcut("moviebox", "MovieBox", "Default", "Global HD Movies & Series"),
        TvProviderShortcut("hdhub4u", "HDHub4u", "1080p / 4K", "Bollywood, Hollywood & Dual Audio"),
        TvProviderShortcut("fourkhdhub", "4KHDHub", "4K HDR", "2160p Remux & Multi-Audio"),
        TvProviderShortcut("moviesleech", "MoviesLeech", "Fast CDN", "Indian & South Cinema"),
        TvProviderShortcut("dramachi", "Dramachi", "K-Drama", "K-Dramas, C-Dramas & Asian Series"),
        TvProviderShortcut("reanime", "ReAnime", "Anime HD", "Sub & Dub Anime with Skip Intro"),
        TvProviderShortcut("animexin", "AnimeXin", "Donghua", "3D Donghua & Anime Series"),
        TvProviderShortcut("moviesmod", "MoviesMod", "Dual Audio", "Multi-Language Web Series & Films"),
        TvProviderShortcut("play4u", "Play4U", "1080p HLS", "Fast HLS Streaming Mirrors"),
        TvProviderShortcut("kmdl", "KMDL", "Cloud Drive", "Direct Cloud Index Streams")
    )

    LaunchedEffect(Unit) {
        runCatching { contentFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
            .padding(
                horizontal = tokens.overscanHorizontal,
                vertical = tokens.overscanVertical
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Streaming Providers",
                color = TvTextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Browse live catalogs directly from each integrated source",
                color = TvTextMuted,
                fontSize = 14.sp
            )
        }

        val gridState = rememberLazyGridState()
        ProvideTvBringIntoViewSpec {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(tokens.gridColumnsLandscape),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 14.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            itemsIndexed(providers, key = { _, p -> p.id }) { index, provider ->
                Box(
                    modifier = Modifier
                        .height(132.dp)
                        .then(if (index < tokens.gridColumnsLandscape) Modifier.tvScrollToTopOnFocus(gridState) else Modifier)
                        .then(if (index == 0) Modifier.focusRequester(contentFocusRequester) else Modifier)
                        .then(
                            if (index % tokens.gridColumnsLandscape == 0) {
                                Modifier.focusProperties { left = railFocusRequester }
                            } else {
                                Modifier
                            }
                        )
                        .tvFocusableSurface(
                            onClick = { onProviderClick(provider.id) },
                            shape = RoundedCornerShape(16.dp),
                            focusedBorderColor = accent
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = provider.badge,
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = provider.name,
                                color = TvTextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = provider.subtitle,
                                color = TvTextMuted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
