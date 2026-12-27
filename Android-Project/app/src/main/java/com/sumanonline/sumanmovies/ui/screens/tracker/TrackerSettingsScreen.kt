package com.sumanonline.sumanmovies.ui.screens.tracker

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import android.content.Intent
import android.app.NotificationManager
import android.provider.Settings
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.saveable.rememberSaveable
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import com.sumanonline.sumanmovies.data.remote.anilist.AniListAccountState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun TrackerSettingsScreen(
    viewModel: TrackerViewModel,
    onBack: () -> Unit
) {
    val palette = trackerColors()
    val colors = if (LocalAmoledBlack.current) palette.copy(surface = Color.Black, elevated = Color.Black) else palette
    val buttonText = if (colors.accent.luminance() > .18f) Color.Black else Color.White
    val syncing by viewModel.isSyncing.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsState()
    val manager = context.getSystemService(NotificationManager::class.java)
    fun alertsBlocked(): Boolean {
        if (manager == null || !manager.areNotificationsEnabled()) return true
        return listOf("MOVIE" to prefs.notifyMovieReleases, "SERIES" to prefs.notifyNewEpisodes,
            "ANIME" to prefs.notifyAnimeReleases).any { (category, enabled) ->
            enabled && manager.getNotificationChannel("tracker_$category")?.importance == NotificationManager.IMPORTANCE_NONE
        }
    }
    var blocked by remember(prefs) { mutableStateOf(alertsBlocked()) }
    val systemSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        blocked = alertsBlocked()
    }
    val aniList by viewModel.aniListAccount.collectAsState()
    val unmatched by viewModel.unmatchedActivity.collectAsState()
    val autoMatching by viewModel.autoMatchingUnmatched.collectAsState()

    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, "Tracker backup exported", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp).fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.primary)
            }
            Text("Tracker settings", color = colors.primary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "anilist_card") {
                SettingsGroup(colors) {
                    if (aniList.connected) {
                        key(aniList.userId, aniList.username) {
                            ConnectedAniListCard(
                                account = aniList,
                                syncing = syncing,
                                colors = colors,
                                buttonText = buttonText,
                                onImport = { viewModel.importAniListLibrary() },
                                onDisconnect = { viewModel.disconnectAniList() }
                            )
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AniListAvatar(null, colors)
                                Column(Modifier.weight(1f)) {
                                    Text("AniList", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("Connect to sync your anime library.", color = colors.secondary, fontSize = 13.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val authMgr = viewModel.repository.aniListAuthManager
                                        val cid = authMgr.getClientId().ifBlank {
                                            authMgr.fetchClientIdFromBackend().orEmpty()
                                        }
                                        if (cid.isNotBlank()) {
                                            val authUrl = authMgr.buildAuthorizeUrl(cid)
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
                                        } else {
                                            val err = authMgr.lastConfigError?.takeIf { it.isNotBlank() }
                                            Toast.makeText(
                                                context,
                                                if (err != null) "Unable to reach AniList config ($err)"
                                                else "AniList login is not configured on the backend yet",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = buttonText)
                            ) { Text("Connect AniList", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            item(key = "tracking_prefs") {
                SectionTitle("Automatic tracking", colors)
                SettingsGroup(colors) {
                    SettingSwitch("Track playback", Icons.Outlined.PlayCircle, prefs.autoTrackEnabled, colors,
                        description = "Update progress as you watch in SumanMovies.") {
                        viewModel.updatePreferences { p -> p.copy(autoTrackEnabled = it) }
                    }
                    HorizontalDivider(color = colors.border)
                    SettingSwitch("Movies", Icons.Outlined.Movie, prefs.autoTrackMovies, colors, prefs.autoTrackEnabled) {
                        viewModel.updatePreferences { p -> p.copy(autoTrackMovies = it) }
                    }
                    SettingSwitch("Series", Icons.Outlined.Tv, prefs.autoTrackSeries, colors, prefs.autoTrackEnabled) {
                        viewModel.updatePreferences { p -> p.copy(autoTrackSeries = it) }
                    }
                    SettingSwitch("Anime", Icons.Outlined.AutoAwesome, prefs.autoTrackAnime, colors, prefs.autoTrackEnabled) {
                        viewModel.updatePreferences { p -> p.copy(autoTrackAnime = it) }
                    }
                    SettingSwitch("Offline downloads", Icons.Outlined.FileDownload, prefs.autoTrackOffline, colors, prefs.autoTrackEnabled) {
                        viewModel.updatePreferences { p -> p.copy(autoTrackOffline = it) }
                    }
                    HorizontalDivider(color = colors.border)
                    SettingSwitch("Add new titles", Icons.Outlined.PlaylistAdd, prefs.autoCreateEntries, colors,
                        enabled = prefs.autoTrackEnabled, description = "Add titles to Tracker when you start watching.") {
                        viewModel.updatePreferences { p -> p.copy(autoCreateEntries = it) }
                    }
                }
            }

            item(key = "notif_prefs") {
                SectionTitle("Notifications", colors)
                SettingsGroup(colors) {
                    if (blocked && (prefs.notifyNewEpisodes || prefs.notifyAnimeReleases || prefs.notifyMovieReleases)) {
                        DataAction("Allow blocked alerts in Android settings", Icons.Outlined.Notifications, colors) {
                            systemSettings.launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        }
                        HorizontalDivider(color = colors.border)
                    }
                    SettingSwitch("New series episodes", Icons.Outlined.Tv, prefs.notifyNewEpisodes, colors) {
                        viewModel.updatePreferences { p -> p.copy(notifyNewEpisodes = it) }
                    }
                    SettingSwitch("New anime releases", Icons.Outlined.AutoAwesome, prefs.notifyAnimeReleases, colors) {
                        viewModel.updatePreferences { p -> p.copy(notifyAnimeReleases = it) }
                    }
                    SettingSwitch("Upcoming movies", Icons.Outlined.Movie, prefs.notifyMovieReleases, colors,
                        description = "Remind me the day before release.") {
                        viewModel.updatePreferences { p -> p.copy(notifyMovieReleases = it) }
                    }
                }
            }

            if (unmatched.isNotEmpty()) {
                item(key = "unmatched_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionTitle("Unmatched activity (${unmatched.size})", colors)
                        TextButton(
                            enabled = !autoMatching,
                            onClick = {
                                viewModel.autoMatchUnmatched { matched, total ->
                                    val msg = if (matched > 0) {
                                        "Auto-matched $matched of $total items & updated tracker"
                                    } else {
                                        "No confident matches found for remaining items"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        ) {
                            if (autoMatching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accent
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (autoMatching) "Matching..." else "Auto-Match",
                                color = colors.accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                items(unmatched, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${item.providerName} · S${item.seasonNumber}E${item.episodeNumber}", color = colors.secondary, fontSize = 12.sp)
                        }
                        IconButton(onClick = { viewModel.dismissUnmatched(item.id) }) {
                            Icon(Icons.Default.Close, "Dismiss", tint = colors.muted)
                        }
                    }
                }
            }

            item(key = "data_mgmt") {
                SectionTitle("Tracker data", colors)
                SettingsGroup(colors) {
                    DataAction("Import from Watch History", Icons.Outlined.History, colors) {
                        viewModel.importWatchHistory()
                    }
                    DataAction("Export backup (JSON)", Icons.Outlined.FileUpload, colors) {
                        exportLauncher.launch("sumanmovies_tracker_backup.json")
                    }
                    HorizontalDivider(color = colors.border)
                    DataAction("Reset Tracker library", Icons.Outlined.Delete, colors, destructive = true) {
                        showResetConfirm = true
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.elevated,
            title = { Text("Reset Tracker library?", color = colors.primary, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes all local Tracker entries. Downloads, Favorites, and Watch History are not affected.", color = colors.secondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.destructive)
                ) { Text(appText(R.string.action_reset), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(appText(R.string.action_cancel), color = colors.secondary) }
            }
        )
    }
}

@Composable
private fun AniListAvatar(url: String?, colors: TrackerColors) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(colors.border.copy(alpha = .45f)),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNullOrBlank() || failed) {
            Text("AL", color = Color(0xFF4CA8FF), fontWeight = FontWeight.Black, fontSize = 19.sp)
        } else {
            AsyncImage(
                model = url, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, onError = { failed = true }
            )
        }
    }
}

@Composable
private fun ConnectedAniListCard(
    account: AniListAccountState,
    syncing: Boolean,
    colors: TrackerColors,
    buttonText: Color,
    onImport: () -> Unit,
    onDisconnect: () -> Unit
) {
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    val username = account.username.ifBlank { "AniList account" }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(14.dp)) {
        val compact = maxWidth < 270.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AniListAvatar(account.avatarUrl, colors)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(username, color = colors.primary, fontWeight = FontWeight.Bold,
                        fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("AniList", color = colors.secondary, fontSize = 13.sp)
                    if (compact) SyncBadge(account.syncLabel, syncing, colors)
                }
                if (!compact) SyncBadge(account.syncLabel, syncing, colors)
            }
            HorizontalDivider(color = colors.border)
            val importButton: @Composable (Modifier) -> Unit = { modifier ->
                Button(
                    onClick = onImport, enabled = !syncing, modifier = modifier,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = buttonText)
                ) {
                    Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import library", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            val disconnectButton: @Composable (Modifier) -> Unit = { modifier ->
                TextButton(
                    onClick = { confirmDisconnect = true }, enabled = !syncing, modifier = modifier,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.destructive)
                ) { Text("Disconnect", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            }
            if (compact) {
                Column {
                    importButton(Modifier.fillMaxWidth())
                    disconnectButton(Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    importButton(Modifier.weight(1f))
                    disconnectButton(Modifier)
                }
            }
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            containerColor = colors.elevated,
            title = { Text("Disconnect AniList?", color = colors.primary) },
            text = { Text("Syncing with $username will stop. Your Tracker entries will stay on this device.",
                color = colors.secondary) },
            confirmButton = {
                TextButton(enabled = !syncing, onClick = {
                    confirmDisconnect = false
                    onDisconnect()
                }) { Text("Disconnect", color = colors.destructive) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) { Text(appText(R.string.action_cancel), color = colors.primary) }
            }
        )
    }
}

@Composable
private fun SyncBadge(label: String, syncing: Boolean, colors: TrackerColors) {
    val synced = !syncing && label == "Synced"
    val tint = if (synced) colors.completed else colors.primary
    Row(
        Modifier.background(tint.copy(alpha = .10f), CircleShape).padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (syncing) {
            CircularProgressIndicator(Modifier.size(14.dp), color = tint, strokeWidth = 1.5.dp)
        } else {
            Icon(if (synced) Icons.Outlined.CheckCircle else Icons.Outlined.Sync,
                null, Modifier.size(15.dp), tint = tint)
        }
        Text(if (syncing) "Syncing…" else label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SectionTitle(title: String, colors: TrackerColors) {
    Text(title, Modifier.padding(start = 3.dp, bottom = 8.dp), color = colors.primary,
        fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun SettingsGroup(colors: TrackerColors, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.surface)
        .border(1.dp, colors.border, shape), content = content)
}

@Composable
private fun SettingSwitch(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    colors: TrackerColors,
    enabled: Boolean = true,
    description: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 50.dp)
            .padding(horizontal = 14.dp, vertical = if (description == null) 4.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (enabled) colors.secondary else colors.muted)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = if (enabled) colors.primary else colors.muted, fontSize = 14.sp,
                fontWeight = if (description == null) FontWeight.Medium else FontWeight.SemiBold)
            if (description != null) {
                Text(description, color = if (enabled) colors.secondary else colors.muted,
                    fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (colors.accent.luminance() > .18f) Color.Black else Color.White,
                checkedTrackColor = colors.accent
            )
        )
    }
}

@Composable
private fun DataAction(
    label: String, icon: ImageVector, colors: TrackerColors,
    destructive: Boolean = false, onClick: () -> Unit
) {
    val tint = if (destructive) colors.destructive else colors.primary
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (destructive) tint else colors.secondary)
        Text(label, Modifier.weight(1f), color = tint, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        if (!destructive) Icon(Icons.Outlined.ChevronRight, null, Modifier.size(20.dp), tint = colors.muted)
    }
}
