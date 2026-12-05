package com.sumanonline.sumanmovies.tv.ui.screens.search

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvPosterCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvError
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.TvVoiceSearchManager
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface

@Composable
fun TvSearchScreen(
    viewModel: TvSearchViewModel,
    voiceSearchManager: TvVoiceSearchManager,
    autoTriggerVoice: Boolean,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val voiceState by voiceSearchManager.state.collectAsState()
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val inputFocusRequester = remember { FocusRequester() }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            voiceSearchManager.onSystemVoiceResult(matches?.firstOrNull())
        } else {
            voiceSearchManager.onSystemVoiceResult(null)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceSearchManager.startListening {
                runCatching { systemVoiceLauncher.launch(voiceSearchManager.buildSystemVoiceIntent()) }
            }
        } else {
            voiceSearchManager.onPermissionDenied()
            runCatching { inputFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(voiceState.needsPermission) {
        if (voiceState.needsPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceState.finalTranscript) {
        if (voiceState.finalTranscript.isNotBlank()) {
            viewModel.submitQuery(voiceState.finalTranscript)
            voiceSearchManager.consumeFinalTranscript()
        }
    }

    LaunchedEffect(autoTriggerVoice) {
        if (autoTriggerVoice) {
            voiceSearchManager.startListening {
                runCatching { systemVoiceLauncher.launch(voiceSearchManager.buildSystemVoiceIntent()) }
            }
        } else {
            runCatching { contentFocusRequester.requestFocus() }
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceSearchManager.stopListening() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
            .padding(
                start = tokens.overscanHorizontal,
                end = tokens.overscanHorizontal,
                top = tokens.overscanVertical + 12.dp,
                bottom = tokens.overscanVertical
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val ringScale by animateFloatAsState(
                targetValue = if (voiceState.isListening) 1.08f + voiceState.rmsLevel * 0.22f else 1f,
                animationSpec = tween(120),
                label = "voiceRingScale"
            )

            Box(
                modifier = Modifier
                    .scale(ringScale)
                    .focusRequester(contentFocusRequester)
                    .focusProperties { left = railFocusRequester }
                    .tvFocusableSurface(
                        onClick = {
                            if (voiceState.isListening) {
                                voiceSearchManager.stopListening()
                            } else {
                                voiceSearchManager.startListening {
                                    runCatching {
                                        systemVoiceLauncher.launch(voiceSearchManager.buildSystemVoiceIntent())
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        focusedBorderColor = accent,
                        unfocusedBackgroundColor = if (voiceState.isListening) accent else TvSurfaceElevated,
                        focusedBackgroundColor = accent
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Search",
                        tint = if (voiceState.isListening) Color.Black else accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (voiceState.isListening) "Listening..." else "Click to Speak",
                        color = if (voiceState.isListening) Color.Black else TvTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TvSurfaceDark)
                    .border(BorderStroke(1.5.dp, TvBorderSubtle), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicTextField(
                    value = state.query,
                    onValueChange = { viewModel.onQueryChange(it) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submitQuery(state.query) }),
                    singleLine = true,
                    textStyle = TextStyle(color = TvTextPrimary, fontSize = 16.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(inputFocusRequester),
                    decorationBox = { inner ->
                        if (state.query.isEmpty()) {
                            Text(
                                text = if (voiceState.isListening && voiceState.partialTranscript.isNotBlank()) {
                                    voiceState.partialTranscript
                                } else {
                                    "Search movies, series, anime or channels..."
                                },
                                color = TvTextMuted,
                                fontSize = 15.sp
                            )
                        }
                        inner()
                    }
                )
                if (state.query.isNotEmpty()) {
                    TvActionButton(
                        label = "Clear",
                        icon = Icons.Default.Close,
                        onClick = { viewModel.clearQuery() }
                    )
                }
            }
        }

        voiceState.errorMessage?.let { voiceErr ->
            Text(
                text = voiceErr,
                color = TvError,
                fontSize = 13.sp
            )
        }

        if (state.query.isBlank()) {
            if (state.recentSearches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Recent Searches",
                        color = TvTextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(state.recentSearches) { index, term ->
                            TvActionButton(
                                label = term,
                                icon = Icons.Default.History,
                                onClick = { viewModel.submitQuery(term) },
                                modifier = if (index == 0) {
                                    Modifier.focusProperties { left = railFocusRequester }
                                } else {
                                    Modifier
                                }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Genres",
                    color = TvTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(state.quickGenres) { index, genre ->
                        TvActionButton(
                            label = genre,
                            icon = Icons.Default.Search,
                            onClick = { viewModel.submitQuery(genre) },
                            modifier = if (index == 0) {
                                Modifier.focusProperties { left = railFocusRequester }
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(40.dp))
                }
            }

            state.errorMessage != null && state.results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = state.errorMessage ?: "",
                        color = TvTextSecondary,
                        fontSize = 16.sp
                    )
                }
            }

            state.results.isNotEmpty() -> {
                ProvideTvBringIntoViewSpec {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(tokens.gridColumnsPortrait),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        itemsIndexed(
                            items = state.results,
                            key = { idx, item -> "${item.id}_$idx" }
                        ) { index, item ->
                            TvPosterCard(
                                item = item,
                                onClick = { onMediaClick(item) },
                                modifier = if (index % tokens.gridColumnsPortrait == 0) {
                                    Modifier.focusProperties { left = railFocusRequester }
                                } else {
                                    Modifier
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
