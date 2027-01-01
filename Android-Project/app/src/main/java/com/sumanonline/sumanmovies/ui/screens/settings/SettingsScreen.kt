package com.sumanonline.sumanmovies.ui.screens.settings

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.ui.components.UpdateAvailableDialog
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark

private data class PickerOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null
)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigateAbout: () -> Unit = {},
    onOpenExplicitProviders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val dark = LocalThemeIsDark.current
    val amoled = LocalAmoledBlack.current
    val context = LocalContext.current

    val bg = if (dark) Color.Black else MaterialTheme.colorScheme.background
    val cardBg = if (dark) (if (amoled) Color(0xFF0A0A0D) else Color(0xFF101014)) else MaterialTheme.colorScheme.surface
    val sheetBg = if (dark) Color(0xFF16181F) else MaterialTheme.colorScheme.surface
    val borderColor = if (dark) Color(0xFF282830) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val dividerColor = if (dark) Color(0xFF202028) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val primaryText = if (dark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (dark) Color(0xFFA0A0AC) else MaterialTheme.colorScheme.onSurfaceVariant
    val dangerColor = if (dark) Color(0xFFFF7A7A) else Color(0xFFB42330)
    val onAccent = accent.contrastInk

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showDirectPlayerSheet by remember { mutableStateOf(false) }
    var showDirectDownloadSheet by remember { mutableStateOf(false) }
    var pendingCleanup by rememberSaveable { mutableStateOf<CleanupAction?>(null) }

    val q = searchQuery.trim().lowercase()
    fun matches(label: String): Boolean = q.isEmpty() || label.lowercase().contains(q)

    LaunchedEffect(viewModel) { viewModel.refreshStorageMetrics() }

    LaunchedEffect(state.userToastMessage) {
        state.userToastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    val providerList = remember {
        listOf<StreamingServer?>(null) + listOf(
            StreamingServer.PLAY4U,
            StreamingServer.MOVIEBOX,
            StreamingServer.HISTREAM,
            StreamingServer.VEGAMOVIEZ,
            StreamingServer.ALLMOVIESHUB,
            StreamingServer.HDHUB4U,
            StreamingServer.FOURKHDHUB,
            StreamingServer.ANIMEXIN,
            StreamingServer.REANIME,
            StreamingServer.DRAMACHI,
            StreamingServer.KMDL
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = appText(R.string.ui_settings),
                color = primaryText,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) searchQuery = ""
            }) {
                Icon(
                    imageVector = if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searchOpen) "Close search" else "Search settings",
                    tint = primaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        AnimatedVisibility(visible = searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg)
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = accent, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    textStyle = TextStyle(color = primaryText, fontSize = 14.5.sp),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text("Search settings...", color = secondaryText, fontSize = 14.sp)
                        }
                        inner()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        "Clear",
                        tint = secondaryText,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        ) {
            val playbackVisible = listOf(
                "Auto-play next episode",
                "Skip intros & recaps",
                "Skip end credits",
                "Playback speed",
                "Double-tap seek"
            ).any(::matches)
            if (playbackVisible) {
                item(key = "playback") {
                    SettingsGroupLabel("Playback", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        if (matches("Auto-play next episode")) {
                            SettingsToggleRow(
                                icon = Icons.Outlined.PlayCircleOutline,
                                title = "Auto-play next episode",
                                checked = state.autoPlayNextEpisode,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleAutoPlay() }
                            )
                            added = true
                        }
                        if (matches("Skip intros & recaps")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Default.FastForward,
                                title = "Skip intros & recaps",
                                checked = state.autoSkipIntro,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleAutoSkipIntro() }
                            )
                            added = true
                        }
                        if (matches("Skip end credits")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Default.SkipNext,
                                title = "Skip end credits",
                                checked = state.autoSkipCredits,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleAutoSkipCredits() }
                            )
                            added = true
                        }
                        if (matches("Playback speed")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Default.Speed,
                                title = "Playback speed",
                                value = "${formatSpeed(state.defaultPlaybackSpeed)}×",
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.setShowPlaybackSpeedDialog(true) }
                            )
                            added = true
                        }
                        if (matches("Double-tap seek")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Outlined.Replay10,
                                title = "Double-tap seek",
                                value = "${state.doubleTapSeekDuration} sec",
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.setShowSeekDurationDialog(true) }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            val audioVisible = listOf(
                "Audio language",
                "Subtitle language",
                "Subtitles by default"
            ).any(::matches)
            if (audioVisible) {
                item(key = "audio") {
                    SettingsGroupLabel("Audio & subtitles", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        if (matches("Audio language")) {
                            SettingsChevronRow(
                                icon = Icons.Outlined.VolumeUp,
                                title = "Audio language",
                                value = state.preferredAudioLanguage,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.setShowAudioLanguageDialog(true) }
                            )
                            added = true
                        }
                        if (matches("Subtitle language")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Outlined.Subtitles,
                                title = "Subtitle language",
                                value = state.preferredSubtitleLanguage,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.setShowSubtitleLanguageDialog(true) }
                            )
                            added = true
                        }
                        if (matches("Subtitles by default")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Default.ClosedCaption,
                                title = "Subtitles by default",
                                checked = state.subtitlesByDefault,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleSubtitlesByDefault() }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            val playerVisible = listOf(
                "Background playback",
                "Hardware acceleration",
                "Direct player",
                "Explicit content (18+)"
            ).any(::matches)
            if (playerVisible) {
                item(key = "player") {
                    SettingsGroupLabel("Player & content", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        if (matches("Background playback")) {
                            SettingsToggleRow(
                                icon = Icons.Outlined.PictureInPictureAlt,
                                title = "Background playback",
                                checked = state.backgroundPlayback,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleBackgroundPlayback() }
                            )
                            added = true
                        }
                        if (matches("Hardware acceleration")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Default.Memory,
                                title = "Hardware acceleration",
                                checked = state.hardwareAcceleration,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleHardwareAcceleration() }
                            )
                            added = true
                        }
                        if (matches("Direct player")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Outlined.PlayCircleOutline,
                                title = "Direct player",
                                value = state.directPlayerProvider?.displayName ?: "None",
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { showDirectPlayerSheet = true }
                            )
                            added = true
                        }
                        if (matches("Explicit content (18+)")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            var remainingSec by remember(state.explicitContentEnabled, state.explicitContentExpiresAt) {
                                mutableStateOf(
                                    if (state.explicitContentEnabled && state.explicitContentExpiresAt > 0L) {
                                        ((state.explicitContentExpiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                                    } else 0L
                                )
                            }
                            LaunchedEffect(state.explicitContentEnabled, state.explicitContentExpiresAt) {
                                while (state.explicitContentEnabled && state.explicitContentExpiresAt > 0L) {
                                    val left = ((state.explicitContentExpiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                                    remainingSec = left
                                    if (left <= 0L) {
                                        viewModel.checkExplicitContentExpiry()
                                        break
                                    }
                                    kotlinx.coroutines.delay(1000L)
                                }
                            }
                            val explicitSubtitle = if (state.explicitContentEnabled && remainingSec > 0L) {
                                val mins = remainingSec / 60L
                                val secs = remainingSec % 60L
                                "Auto-turns off in ${mins}m ${secs.toString().padStart(2, '0')}s"
                            } else {
                                "18+ confirmation required · Auto-locks after 30 min"
                            }
                            SettingsToggleRow(
                                icon = Icons.Default.VisibilityOff,
                                title = "Explicit content (18+)",
                                subtitle = explicitSubtitle,
                                checked = state.explicitContentEnabled,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleExplicitContent() }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            val storageVisible = listOf(
                "Download quality",
                "Direct download",
                "Wi-Fi only",
                "Auto-delete watched files",
                "Download folder",
                "Download storage"
            ).any(::matches)
            if (storageVisible) {
                item(key = "storage") {
                    SettingsGroupLabel("Storage & downloads", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        if (matches("Download quality")) {
                            SettingsChevronRow(
                                icon = Icons.Outlined.CloudDownload,
                                title = "Download quality",
                                value = shortQualityLabel(state.downloadQuality),
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.setShowDownloadQualityDialog(true) }
                            )
                            added = true
                        }
                        if (matches("Direct download")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Default.Download,
                                title = "Direct download",
                                value = state.directDownloadProvider?.displayName ?: "None",
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { showDirectDownloadSheet = true }
                            )
                            added = true
                        }
                        if (matches("Wi-Fi only")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Default.Wifi,
                                title = "Wi-Fi only",
                                checked = state.wifiOnly,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleWifiOnly() }
                            )
                            added = true
                        }
                        if (matches("Auto-delete watched files")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsToggleRow(
                                icon = Icons.Outlined.DeleteOutline,
                                title = "Auto-delete watched files",
                                checked = state.autoDeleteWatchedDownloads,
                                accent = accent,
                                dark = dark,
                                primaryText = primaryText,
                                onToggle = { viewModel.toggleAutoDeleteDownloads() }
                            )
                            added = true
                        }
                        if (matches("Download folder")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Outlined.FolderOpen,
                                title = "Download folder",
                                subtitle = state.downloadsFolder.ifBlank { "Download/SumanOnline Web Services/SumanMovies" },
                                value = null,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = {
                                    Toast.makeText(context, state.downloadsFolder, Toast.LENGTH_SHORT).show()
                                }
                            )
                            added = true
                        }
                        if (matches("Download storage")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Default.Storage,
                                title = "Download storage",
                                value = state.downloadStorage,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = { viewModel.refreshStorageMetrics() }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            val cacheVisible = listOf(
                "Clear image & network cache",
                "Clear search history",
                "Clear watch history"
            ).any(::matches)
            if (cacheVisible) {
                item(key = "cache") {
                    SettingsGroupLabel("Cache & history", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        val running = state.cleanup?.phase == CleanupPhase.RUNNING
                        if (matches("Clear image & network cache")) {
                            val cacheActive = state.cleanup?.action == CleanupAction.CACHE && running
                            SettingsChevronRow(
                                icon = Icons.Default.Storage,
                                title = "Clear image & network cache",
                                subtitle = if (cacheActive) "Clearing..." else state.cacheSize,
                                value = null,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                trailingLoader = cacheActive,
                                accent = accent,
                                onClick = {
                                    if (!running) viewModel.clearData(CleanupAction.CACHE)
                                }
                            )
                            added = true
                        }
                        if (matches("Clear search history")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            val searchActive = state.cleanup?.action == CleanupAction.SEARCH && running
                            SettingsChevronRow(
                                icon = Icons.Default.Search,
                                iconTint = dangerColor,
                                title = "Clear search history",
                                value = null,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                trailingLoader = searchActive,
                                accent = dangerColor,
                                onClick = {
                                    if (!running) pendingCleanup = CleanupAction.SEARCH
                                }
                            )
                            added = true
                        }
                        if (matches("Clear watch history")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            val watchActive = state.cleanup?.action == CleanupAction.WATCH && running
                            SettingsChevronRow(
                                icon = Icons.Default.History,
                                iconTint = dangerColor,
                                title = "Clear watch history",
                                value = null,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                trailingLoader = watchActive,
                                accent = dangerColor,
                                onClick = {
                                    if (!running) pendingCleanup = CleanupAction.WATCH
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            val aboutVisible = listOf(
                "Check for updates",
                "About project",
                "Visit website"
            ).any(::matches)
            if (aboutVisible) {
                item(key = "about") {
                    SettingsGroupLabel("Updates & about", accent)
                    SettingsGroupCard(cardBg, borderColor) {
                        var added = false
                        if (matches("Check for updates")) {
                            SettingsChevronRow(
                                icon = Icons.Default.Refresh,
                                title = "Check for updates",
                                value = if (state.isCheckingForUpdates) null else "v${BuildConfig.VERSION_NAME}",
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                trailingLoader = state.isCheckingForUpdates,
                                accent = accent,
                                onClick = {
                                    if (!state.isCheckingForUpdates) {
                                        viewModel.checkForUpdates(BuildConfig.VERSION_NAME)
                                    }
                                }
                            )
                            added = true
                        }
                        if (matches("About project")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.Outlined.Info,
                                title = "About project",
                                value = null,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = onNavigateAbout
                            )
                            added = true
                        }
                        if (matches("Visit website")) {
                            if (added) SettingsInnerDivider(dividerColor)
                            SettingsChevronRow(
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                title = "Visit website",
                                value = null,
                                trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://sumanmoviesapp.sumanonline.com/"))
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item(key = "footer") {
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SumanMovies · Build ${BuildConfig.VERSION_CODE}",
                        color = secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (state.showDownloadQualityDialog) {
        val options = remember {
            listOf(
                PickerOption("Auto (Best Available)", "Auto", "Best available quality"),
                PickerOption("4K Ultra HD (2160p)", "2160p", "4K Ultra HD"),
                PickerOption("Full HD (1080p)", "1080p", "Full HD"),
                PickerOption("Standard HD (720p)", "720p", "HD"),
                PickerOption("Data Saver (480p)", "480p", "SD")
            )
        }
        OptionPickerSheet(
            title = "Download quality",
            options = options,
            selectedValue = state.downloadQuality,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { viewModel.setShowDownloadQualityDialog(false) },
            onApply = { viewModel.setDownloadQuality(it) }
        )
    }

    if (state.showPlaybackSpeedDialog) {
        val options = remember {
            listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).map { sp ->
                PickerOption(
                    value = sp,
                    title = "${formatSpeed(sp)}×",
                    subtitle = if (sp == 1.0f) "Normal speed" else null
                )
            }
        }
        OptionPickerSheet(
            title = "Playback speed",
            options = options,
            selectedValue = state.defaultPlaybackSpeed,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { viewModel.setShowPlaybackSpeedDialog(false) },
            onApply = { viewModel.setDefaultPlaybackSpeed(it) }
        )
    }

    if (state.showSeekDurationDialog) {
        val options = remember {
            listOf(5, 10, 15, 20, 30).map { dur ->
                PickerOption(
                    value = dur,
                    title = "$dur sec",
                    subtitle = if (dur == 10) "Default" else null
                )
            }
        }
        OptionPickerSheet(
            title = "Double-tap seek",
            options = options,
            selectedValue = state.doubleTapSeekDuration,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { viewModel.setShowSeekDurationDialog(false) },
            onApply = { viewModel.setDoubleTapSeekDuration(it) }
        )
    }

    if (state.showAudioLanguageDialog) {
        val options = remember {
            listOf("English", "Hindi", "Spanish", "French", "Arabic", "German", "Japanese", "Korean", "Chinese", "Tamil", "Telugu", "Bengali")
                .map { PickerOption(it, it) }
        }
        OptionPickerSheet(
            title = "Audio language",
            options = options,
            selectedValue = state.preferredAudioLanguage,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { viewModel.setShowAudioLanguageDialog(false) },
            onApply = { viewModel.setPreferredAudioLanguage(it) }
        )
    }

    if (state.showSubtitleLanguageDialog) {
        val options = remember {
            listOf("English", "Hindi", "Spanish", "French", "Arabic", "German", "Japanese", "None")
                .map { PickerOption(it, it) }
        }
        OptionPickerSheet(
            title = "Subtitle language",
            options = options,
            selectedValue = state.preferredSubtitleLanguage,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { viewModel.setShowSubtitleLanguageDialog(false) },
            onApply = { viewModel.setPreferredSubtitleLanguage(it) }
        )
    }

    if (showDirectPlayerSheet) {
        val options = remember(providerList) {
            providerList.map { srv ->
                PickerOption(srv, srv?.displayName ?: "None", if (srv == null) "Ask before playing" else null)
            }
        }
        OptionPickerSheet(
            title = "Direct player",
            options = options,
            selectedValue = state.directPlayerProvider,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { showDirectPlayerSheet = false },
            onApply = { viewModel.setDirectPlayerProvider(it) }
        )
    }

    if (showDirectDownloadSheet) {
        val options = remember(providerList) {
            providerList.map { srv ->
                PickerOption(srv, srv?.displayName ?: "None", if (srv == null) "Choose manually" else null)
            }
        }
        OptionPickerSheet(
            title = "Direct download",
            options = options,
            selectedValue = state.directDownloadProvider,
            accent = accent,
            onAccent = onAccent,
            sheetBg = sheetBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            dividerColor = dividerColor,
            onDismiss = { showDirectDownloadSheet = false },
            onApply = { viewModel.setDirectDownloadProvider(it) }
        )
    }

    pendingCleanup?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingCleanup = null },
            containerColor = sheetBg,
            icon = {
                Icon(
                    imageVector = if (action == CleanupAction.SEARCH) Icons.Default.Search else Icons.Default.History,
                    contentDescription = null,
                    tint = dangerColor
                )
            },
            title = {
                Text(
                    text = if (action == CleanupAction.SEARCH) "Clear search history?" else "Clear watch history?",
                    color = primaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (action == CleanupAction.SEARCH) {
                        "This removes all saved searches. You can't undo this action."
                    } else {
                        "This removes your watch history and playback progress. Tracker records remain intact."
                    },
                    color = secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingCleanup = null
                        viewModel.clearData(action)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = dangerColor, contentColor = dangerColor.contrastInk)
                ) {
                    Text(if (action == CleanupAction.SEARCH) "Clear searches" else "Clear history", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCleanup = null }) {
                    Text(appText(R.string.action_cancel), color = primaryText)
                }
            }
        )
    }

    if (state.showUpdateDialog && state.updateInfo != null) {
        UpdateAvailableDialog(
            info = state.updateInfo!!,
            accent = accent,
            onDismiss = { viewModel.dismissUpdateDialog() },
            onDownloadNow = { viewModel.startUpdateDownload(context) },
            downloadProgress = state.updateDownloadProgress,
            onPauseResume = { viewModel.togglePauseResumeUpdateDownload() },
            onInstallNow = { viewModel.installDownloadedUpdate(context) }
        )
    }

    if (state.showExplicitAgeDialog) {
        val dialogBg = if (dark) (if (amoled) Color.Black else sheetBg) else MaterialTheme.colorScheme.surface
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { viewModel.dismissExplicitAgeDialog() },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(22.dp),
                color = dialogBg,
                border = BorderStroke(1.dp, borderColor),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE11D48).copy(alpha = 0.16f))
                                .border(BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.45f)), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "18+",
                                color = Color(0xFFFB7185),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Age Verification",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = primaryText
                            )
                            Text(
                                text = "Explicit content (R-18+)",
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissExplicitAgeDialog() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Are you 18 years of age or older? Confirming will enable 18+ providers and open the 18+ filter.",
                        color = primaryText.copy(alpha = 0.9f),
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.04f))
                            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "For safety, this toggle will automatically turn off after 30 minutes.",
                            color = secondaryText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.dismissExplicitAgeDialog() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(
                                text = appText(R.string.action_cancel),
                                color = primaryText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.confirmExplicitContent18Plus()
                                onOpenExplicitProviders()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(
                                text = "Yes, I am 18+",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showUpToDateDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdateDialog() },
            containerColor = sheetBg,
            title = {
                Text("You're up to date", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = primaryText)
            },
            text = {
                Text(
                    text = "SumanMovies v${BuildConfig.VERSION_NAME} is the latest version available on GitHub.",
                    color = secondaryText,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissUpdateDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupLabel(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    background: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun SettingsInnerDivider(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(0.6.dp)
            .background(color)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    accent: Color,
    dark: Boolean,
    primaryText: Color,
    subtitle: String? = null,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = primaryText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = if (checked) accent else TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        SettingsPillSwitch(checked = checked, accent = accent, dark = dark)
    }
}

@Composable
private fun SettingsPillSwitch(
    checked: Boolean,
    accent: Color,
    dark: Boolean
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = tween(160),
        label = "switch_thumb"
    )
    val trackBg = if (checked) accent else if (dark) Color(0xFF1F2128) else Color(0xFFDDE1E8)
    val trackBorder = if (checked) Color.Transparent else if (dark) Color(0xFF3E404B) else Color(0xFFBCC2CD)
    val thumbColor = if (checked) accent.contrastInk else if (dark) Color(0xFF7B7F8C) else Color.White

    Box(
        modifier = Modifier
            .width(48.dp)
            .height(27.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, trackBorder, CircleShape),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(21.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    trailingIcon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    trailingLoader: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint ?: primaryText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = secondaryText,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingLoader) {
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(
                color = accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            if (!value.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = value,
                    color = secondaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> OptionPickerSheet(
    title: String,
    options: List<PickerOption<T>>,
    selectedValue: T,
    accent: Color,
    onAccent: Color,
    sheetBg: Color,
    primaryText: Color,
    secondaryText: Color,
    dividerColor: Color,
    onDismiss: () -> Unit,
    onApply: (T) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(selectedValue) { mutableStateOf(selectedValue) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = primaryText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(secondaryText.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = title,
                        color = primaryText,
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(start = 36.dp)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close", tint = primaryText, modifier = Modifier.size(22.dp))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEachIndexed { idx, opt ->
                    val selected = draft == opt.value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { draft = opt.value }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = opt.title,
                                color = primaryText,
                                fontSize = 15.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            )
                            if (!opt.subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = opt.subtitle,
                                    color = secondaryText,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.5.dp,
                                    color = if (selected) accent else secondaryText.copy(alpha = 0.7f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }
                    }
                    if (idx < options.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.6.dp)
                                .background(dividerColor)
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onApply(draft)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent
                )
            ) {
                Text(appText(R.string.ap_apply), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) String.format("%.1f", speed) else speed.toString().trimEnd('0').trimEnd('.')
}

private fun shortQualityLabel(full: String): String {
    return when {
        full.contains("Auto", ignoreCase = true) -> "Auto"
        full.contains("2160") -> "2160p"
        full.contains("1080") -> "1080p"
        full.contains("720") -> "720p"
        full.contains("480") -> "480p"
        full.contains("360") -> "360p"
        else -> full
    }
}
