package com.sumanonline.sumanmovies.tv.ui.screens.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.BuildConfig
import com.sumanonline.sumanmovies.tv.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.tv.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.tv.data.remote.firebase.FirestoreUserSyncManager
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.theme.AppAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvSettingsScreen(
    preferencesManager: AppPreferencesManager,
    googleAuthManager: GoogleAuthManager,
    userSyncManager: FirestoreUserSyncManager,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onOpenSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val scope = rememberCoroutineScope()

    val user by googleAuthManager.currentUser.collectAsState()
    val syncState by userSyncManager.syncState.collectAsState()
    val selectedAccent by preferencesManager.selectedAccent.collectAsState()
    val autoPlayNext by preferencesManager.autoPlayNextEpisode.collectAsState()
    val autoSkipIntro by preferencesManager.autoSkipIntro.collectAsState()
    val autoSkipCredits by preferencesManager.autoSkipCredits.collectAsState()
    val subtitlesByDefault by preferencesManager.subtitlesByDefault.collectAsState()
    val hardwareAccel by preferencesManager.hardwareAcceleration.collectAsState()
    var cacheClearedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { contentFocusRequester.requestFocus() }
    }

    val listState = rememberLazyListState()
    ProvideTvBringIntoViewSpec {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .background(TvBgDark),
            contentPadding = PaddingValues(
                start = tokens.overscanHorizontal,
                end = tokens.overscanHorizontal,
                top = tokens.overscanVertical + 18.dp,
                bottom = tokens.overscanVertical + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Settings & Profile",
                        color = TvTextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Account sync, TV appearance, playback & storage",
                        color = TvTextMuted,
                        fontSize = 14.sp
                    )
                }
            }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvScrollToTopOnFocus(listState)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurfaceDark)
                    .border(BorderStroke(1.dp, TvBorderSubtle), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = user?.displayName ?: "Guest Profile",
                            color = TvTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = user?.email ?: "Not linked to a SumanMovies account",
                            color = TvTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                if (user != null) {
                    val syncTimeLabel = if (syncState.lastSyncedAt > 0L) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                            .format(Date(syncState.lastSyncedAt))
                    } else {
                        "Not yet synced"
                    }
                    Text(
                        text = if (syncState.isSyncing) "Syncing cloud data..." else "Last Cloud Sync: $syncTimeLabel",
                        color = TvTextMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            label = "Sync Now",
                            icon = Icons.Default.Sync,
                            isPrimary = true,
                            onClick = { scope.launch { userSyncManager.syncNow() } },
                            modifier = Modifier
                                .focusRequester(contentFocusRequester)
                                .focusProperties { left = railFocusRequester }
                        )
                        TvActionButton(
                            label = "Sign Out",
                            icon = Icons.Default.Logout,
                            onClick = { scope.launch { googleAuthManager.signOut() } }
                        )
                    }
                } else {
                    TvActionButton(
                        label = "Sign In with Google or QR Code",
                        icon = Icons.Default.QrCode2,
                        isPrimary = true,
                        onClick = onOpenSignIn,
                        modifier = Modifier
                            .focusRequester(contentFocusRequester)
                            .focusProperties { left = railFocusRequester }
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvScrollToTopOnFocus(listState)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurfaceDark)
                    .border(BorderStroke(1.dp, TvBorderSubtle), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "TV Accent Color",
                        color = TvTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(AppAccent.entries) { index, option ->
                        val active = option == selectedAccent
                        Row(
                            modifier = Modifier
                                .then(
                                    if (index == 0) {
                                        Modifier.focusProperties { left = railFocusRequester }
                                    } else {
                                        Modifier
                                    }
                                )
                                .tvFocusableSurface(
                                    onClick = { preferencesManager.setSelectedAccent(option) },
                                    shape = RoundedCornerShape(12.dp),
                                    focusedBorderColor = option.color
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                            )
                            Text(
                                text = option.displayName,
                                color = TvTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = option.color,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvScrollToTopOnFocus(listState)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurfaceDark)
                    .border(BorderStroke(1.dp, TvBorderSubtle), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Playback & Subtitles",
                        color = TvTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                TvToggleRow(
                    title = "Auto-Play Next Episode",
                    subtitle = "Automatically launch the next episode with countdown",
                    checked = autoPlayNext,
                    onToggle = { preferencesManager.setAutoPlayNextEpisode(!autoPlayNext) },
                    modifier = Modifier.focusProperties { left = railFocusRequester }
                )
                TvToggleRow(
                    title = "Auto-Skip Intro",
                    subtitle = "Skip opening sequences when intro markers are available",
                    checked = autoSkipIntro,
                    onToggle = { preferencesManager.setAutoSkipIntro(!autoSkipIntro) },
                    modifier = Modifier.focusProperties { left = railFocusRequester }
                )
                TvToggleRow(
                    title = "Auto-Skip Credits / Outro",
                    subtitle = "Jump to next episode when end credits begin",
                    checked = autoSkipCredits,
                    onToggle = { preferencesManager.setAutoSkipCredits(!autoSkipCredits) },
                    modifier = Modifier.focusProperties { left = railFocusRequester }
                )
                TvToggleRow(
                    title = "Subtitles Enabled by Default",
                    subtitle = "Enable preferred subtitle track automatically",
                    checked = subtitlesByDefault,
                    onToggle = { preferencesManager.setSubtitlesByDefault(!subtitlesByDefault) },
                    modifier = Modifier.focusProperties { left = railFocusRequester }
                )
                TvToggleRow(
                    title = "Hardware Video Decoding",
                    subtitle = "Prefer MediaCodec hardware acceleration for 4K/HEVC streams",
                    checked = hardwareAccel,
                    onToggle = { preferencesManager.setHardwareAcceleration(!hardwareAccel) },
                    modifier = Modifier.focusProperties { left = railFocusRequester }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurfaceDark)
                    .border(BorderStroke(1.dp, TvBorderSubtle), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SumanMovies TV v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        color = TvTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (cacheClearedBanner) "Image & player cache cleared." else "Package: ${BuildConfig.APPLICATION_ID}",
                        color = if (cacheClearedBanner) accent else TvTextMuted,
                        fontSize = 12.sp
                    )
                }
                TvActionButton(
                    label = "Clear Cache",
                    icon = Icons.Default.CleaningServices,
                    onClick = {
                        preferencesManager.clearCache()
                        cacheClearedBanner = true
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun TvToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalTvAccent.current.color
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusableSurface(
                onClick = onToggle,
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.01f,
                focusedBorderColor = accent
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = TvTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = TvTextMuted,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.size(16.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (checked) accent else Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = if (checked) Color.Black else TvTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
