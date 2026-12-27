package com.sumanonline.sumanmovies.ui.screens.profile

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.screens.about.FeedbackMode
import com.sumanonline.sumanmovies.ui.screens.about.FeedbackReportModal
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.components.UpdateAvailableDialog
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.appText

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateCustomization: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateBookmarks: () -> Unit = {},
    onNavigateHistory: () -> Unit = {},
    onNavigateDownloads: () -> Unit = {},
    onNavigateAbout: () -> Unit = {},
    onNavigateUserGuide: () -> Unit = {},
    onNavigateLinkedDevices: () -> Unit = {},
    onNavigateMediaDownloader: (() -> Unit)? = null,
    onNavigateTracker: (() -> Unit)? = null,
    onNavigateTrackerSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as SumanMoviesApp
    var activeFeedbackMode by remember { mutableStateOf<FeedbackMode?>(null) }
    val aniList by app.aniListAuthManager.accountState.collectAsStateWithLifecycle()
    val dark = LocalThemeIsDark.current
    val accent = LocalAppAccent.current.adaptive
    val colors = ProfileColors(
        accent = accent,
        ink = if (dark) Color.White else Color(0xFF15171B),
        muted = if (dark) Color(0xFFCECDD0) else Color(0xFF535863),
        line = if (dark) Color(0xFF39393B) else Color(0xFFD6D9DE),
        panel = if (dark) Color(0xFF0D0D0E) else Color.White,
        action = if (dark) Color(0xFF1D1C1F) else Color(0xFFF1F3F5)
    )
    LaunchedEffect(state.userToastMessage) {
        state.userToastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    Box(
        modifier.fillMaxSize()
            .background(if (dark) Color.Black else MaterialTheme.colorScheme.background)
            .drawWithCache {
                val glow = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = if (dark) .22f else .15f), Color.Transparent),
                    center = Offset(size.width * .76f, 66.dp.toPx()),
                    radius = 106.dp.toPx()
                )
                onDrawBehind { drawRect(glow) }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = 680.dp)
                .fillMaxSize().padding(horizontal = 14.dp)
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(appText(R.string.ui_profile), Modifier.weight(1f).semantics { heading() },
                    color = colors.ink, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
                val badge = RoundedCornerShape(6.dp)
                Text("v" + BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V"),
                    modifier = Modifier.clip(badge).background(accent.copy(alpha = .10f))
                        .border(.7.dp, accent.copy(alpha = .80f), badge)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    color = if (dark || accent.luminance() < .35f) accent else colors.ink,
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp)
            ) {
                item(key = "account") {
                    ProfilePanel(colors, account = true) {
                        if (state.isSignedIn) {
                            MemberCard(state, colors, viewModel, onNavigateLinkedDevices)
                        } else {
                            GuestCard(state.isAuthLoading, colors) { viewModel.signInWithGoogle(context) }
                        }
                    }
                }
                item(key = "activity") {
                    Spacer(Modifier.height(12.dp))
                    ProfilePanel(colors) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 76.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            ProfileStat(colors, Icons.Default.Bookmark, state.bookmarksCount, "Watchlist", onNavigateBookmarks)
                            Spacer(Modifier.width(.6.dp).height(40.dp).background(colors.line))
                            ProfileStat(colors, Icons.Default.History, state.historyCount, "History", onNavigateHistory)
                            Spacer(Modifier.width(.6.dp).height(40.dp).background(colors.line))
                            ProfileStat(colors, Icons.Default.FileDownload, state.downloadsCount,
                                appText(R.string.ui_downloads), onNavigateDownloads)
                        }
                    }
                }
                item(key = "tools") {
                    ProfileHeading("Tracking & tools", colors)
                    ProfilePanel(colors) {
                        ProfileOption(colors, Icons.Outlined.BookmarkBorder, "Watch tracker",
                            onNavigateTracker, subtitle = "Movies, series & anime")
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Default.Refresh, "Connected accounts",
                            onNavigateTrackerSettings, accessory = {
                                Text("AL", color = Color(0xFF28ABF4), fontWeight = FontWeight.Black,
                                    fontSize = 13.sp, letterSpacing = (-1).sp)
                                Spacer(Modifier.width(8.dp))
                                Text("AniList", color = colors.muted, fontSize = 12.5.sp)
                                if (aniList.connected) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.CloudDone, "AniList connected", Modifier.size(12.dp),
                                        tint = Color(0xFF25C884))
                                }
                            })
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Default.FileDownload, "Media downloader",
                            onNavigateMediaDownloader, subtitle = "Social media & WhatsApp status")
                    }
                }
                item(key = "preferences") {
                    ProfileHeading("Preferences", colors)
                    ProfilePanel(colors) {
                        ProfileOption(colors, Icons.Outlined.Palette, appText(R.string.ap_title), onNavigateCustomization,
                            accessory = {
                                Spacer(Modifier.size(16.dp).background(accent, CircleShape)
                                    .border(.5.dp, colors.line, CircleShape))
                            })
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Default.Settings, appText(R.string.ui_settings), onNavigateSettings)
                    }
                }
                item(key = "support") {
                    ProfileHeading("App & support", colors)
                    ProfilePanel(colors) {
                        ProfileOption(colors, Icons.Default.Refresh, "Check for updates",
                            { viewModel.checkForUpdates(BuildConfig.VERSION_NAME) }, busy = state.isCheckingForUpdates)
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Outlined.Info, "About project", onNavigateAbout)
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.AutoMirrored.Filled.HelpOutline, "User guide", onNavigateUserGuide)
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Default.BugReport, "Report an issue", {
                            activeFeedbackMode = FeedbackMode.ISSUE
                        })
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.Default.Lightbulb, "Request a feature", {
                            activeFeedbackMode = FeedbackMode.FEATURE
                        })
                        ProfileRule(colors)
                        ProfileOption(colors, Icons.AutoMirrored.Filled.OpenInNew, "Visit website", {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://sumanmoviesapp.sumanonline.com/"))
                            try {
                                context.startActivity(intent)
                            } catch (_: android.content.ActivityNotFoundException) {
                                Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                }
                item(key = "brand_footer") {
                    BrandFooterWatermark(horizontalPadding = 4.dp)
                    Text(
                        text = "${appText(R.string.app_name)} • v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        color = colors.muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    if (state.showLinkTvDialog) {
        LinkTvDialog(viewModel, state)
    }

    activeFeedbackMode?.let { mode ->
        FeedbackReportModal(
            mode = mode,
            onDismiss = { activeFeedbackMode = null }
        )
    }

    if (state.showSignOutDialog) {
        var keepLocalActivity by rememberSaveable { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { viewModel.setShowSignOutDialog(false) },
            title = {
                Text(
                    text = "Sign out of Google?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Your cloud backup remains safely stored in your Google account.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { keepLocalActivity = !keepLocalActivity }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = keepLocalActivity,
                            onCheckedChange = { keepLocalActivity = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = accent,
                                checkmarkColor = accent.contrastInk,
                                uncheckedColor = TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Keep watchlist & watch history on this device",
                            color = TextPrimary,
                            fontSize = 12.5.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.signOut(keepLocalActivity) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBD2438))
                ) {
                    Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.setShowSignOutDialog(false) }
                ) {
                    Text(appText(R.string.action_cancel), color = TextSecondary)
                }
            },
            containerColor = CardElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }

    if (state.showUpdateDialog && state.updateInfo != null) {
        val info = state.updateInfo!!
        UpdateAvailableDialog(
            info = info,
            accent = accent,
            onDismiss = { viewModel.dismissUpdateDialog() },
            onDownloadNow = { viewModel.startUpdateDownload(context) },
            downloadProgress = state.updateDownloadProgress,
            onPauseResume = { viewModel.togglePauseResumeUpdateDownload() },
            onInstallNow = { viewModel.installDownloadedUpdate(context) }
        )
    }

    if (state.showUpToDateDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdateDialog() },
            title = {
                Text(
                    text = "You're Up to Date",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "SumanMovies v${BuildConfig.VERSION_NAME} is the latest version available on GitHub.",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissUpdateDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text("OK", color = accent.contrastInk, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = CardElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }

    if (state.showEditNameDialog && state.isSignedIn) {
        EditProfileNameDialog(
            name = state.name,
            dismiss = { viewModel.setShowEditNameDialog(false) },
            save = viewModel::setUserName
        )
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.2f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        val barY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, barY),
            end = Offset(size.width - inset * 0.5f, barY),
            strokeWidth = strokeWidth
        )
    }
}

private data class ProfileColors(
    val accent: Color, val ink: Color, val muted: Color,
    val line: Color, val panel: Color, val action: Color
) {
    val onAccent: Color get() = accent.contrastInk
}

@Composable
private fun ProfilePanel(
    colors: ProfileColors,
    account: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(if (account) 18.dp else 16.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(colors.panel.copy(alpha = if (account) .68f else .98f))
            .border(.7.dp, colors.line, shape),
        content = content
    )
}

@Composable
private fun ProfileHeading(title: String, colors: ProfileColors) {
    Text(title, Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp).semantics { heading() },
        color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
}

@Composable
private fun ProfileRule(colors: ProfileColors) {
    Spacer(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(.5.dp).background(colors.line))
}

@Composable
private fun ProfileOption(
    colors: ProfileColors,
    icon: ImageVector,
    title: String,
    onClick: (() -> Unit)?,
    subtitle: String? = null,
    busy: Boolean = false,
    accessory: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (subtitle == null) 54.dp else 64.dp)
            .clickable(enabled = onClick != null && !busy, role = Role.Button) { onClick?.invoke() }
            .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = colors.ink)
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 4.dp)) {
            Text(title, color = colors.ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = colors.muted, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
        accessory()
        Spacer(Modifier.width(12.dp))
        if (busy) CircularProgressIndicator(Modifier.size(15.dp), color = colors.accent, strokeWidth = 2.dp)
        else Icon(Icons.Default.ChevronRight, null, Modifier.size(20.dp), tint = colors.muted)
    }
}

@Composable
private fun RowScope.ProfileStat(
    colors: ProfileColors, icon: ImageVector, count: Int, label: String, onClick: () -> Unit
) {
    Column(
        Modifier.weight(1f).heightIn(min = 76.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp), tint = colors.accent)
            Spacer(Modifier.width(6.dp))
            Text(count.toString(), color = colors.ink, fontSize = 19.sp, lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = colors.muted, fontSize = 13.sp, lineHeight = 17.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun GuestCard(loading: Boolean, colors: ProfileColors, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = 198.dp).padding(horizontal = 15.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp).border(1.dp, colors.accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, Modifier.size(36.dp), tint = colors.accent)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Sign in to SumanMovies", color = colors.ink, fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp, lineHeight = 22.sp)
                Spacer(Modifier.height(3.dp))
                Text("Sync your watchlist and history across devices.", color = colors.muted,
                    fontSize = 13.5.sp, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        val shape = RoundedCornerShape(12.dp)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(Color(0xFFF8F8F9))
            .border(.5.dp, Color(0xFFDADCE0), shape)
            .clickable(enabled = !loading, role = Role.Button, onClick = onSignIn).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
            else GoogleGLogo(Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(if (loading) "Signing in…" else "Continue with Google", color = Color.Black,
                fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Smartphone, null, Modifier.size(16.dp), tint = colors.muted)
            Spacer(Modifier.width(7.dp))
            Text("Guest activity stays on this device.", color = colors.muted, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun MemberCard(
    state: ProfileUiState, colors: ProfileColors, viewModel: ProfileViewModel, devices: () -> Unit
) {
    Column(Modifier.fillMaxWidth().heightIn(min = 198.dp)
        .padding(start = 13.dp, end = 13.dp, top = 15.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(66.dp).clip(CircleShape).background(colors.accent.copy(alpha = .14f))
                .border(1.2.dp, colors.accent, CircleShape), contentAlignment = Alignment.Center) {
                Text(state.avatarLetter, color = colors.ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                if (!state.photoUrl.isNullOrBlank()) {
                    AsyncImage(model = state.photoUrl, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            Column(Modifier.weight(1f).padding(start = 15.dp)) {
                Text(state.name, color = colors.ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                    lineHeight = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                state.email?.takeIf { it.isNotBlank() }?.let {
                    Text(it, Modifier.padding(top = 2.dp).basicMarquee(), color = colors.muted,
                        fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1)
                }
                Spacer(Modifier.height(5.dp))
                SyncStatus(state, colors)
            }
            IconButton(onClick = { viewModel.setShowEditNameDialog(true) }, enabled = !state.isAuthLoading,
                modifier = Modifier.size(48.dp).align(Alignment.Top)) {
                Icon(Icons.Default.Edit, "Edit profile name", Modifier.size(20.dp), tint = colors.ink)
            }
        }
        Spacer(Modifier.height(10.dp))
        val shape = RoundedCornerShape(12.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1.05f).heightIn(min = 48.dp).clip(shape)
                .background(Brush.verticalGradient(listOf(lerp(colors.accent, colors.onAccent, .05f), colors.accent)))
                .clickable(enabled = !state.isSyncing && !state.isAuthLoading, role = Role.Button) { viewModel.syncNow() }
                .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                if (state.isSyncing) CircularProgressIndicator(Modifier.size(15.dp), color = colors.onAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Sync, null, Modifier.size(20.dp), tint = colors.onAccent)
                Spacer(Modifier.width(7.dp))
                Text(if (state.isSyncing) "Syncing…" else "Sync now", color = colors.onAccent,
                    fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                .background(Brush.verticalGradient(listOf(lerp(colors.action, Color.White, .07f), colors.action)))
                .border(.7.dp, colors.muted.copy(alpha = .35f), shape)
                .clickable(enabled = !state.isAuthLoading, role = Role.Button) { viewModel.setShowSignOutDialog(true) }
                .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(20.dp), tint = colors.ink)
                Spacer(Modifier.width(7.dp))
                Text("Sign out", color = colors.ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        val linked = state.linkedDevices.count { it.deviceId != state.currentDeviceId }
        Row(Modifier.fillMaxWidth().clip(shape).background(colors.panel.copy(alpha = .75f))
            .border(.7.dp, colors.muted.copy(alpha = .35f), shape), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 48.dp)
                .clickable(enabled = !state.isAuthLoading, role = Role.Button) {
                    if (linked > 0) devices() else viewModel.openLinkTvDialog()
                }.padding(start = 16.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tv, null, Modifier.size(20.dp), tint = colors.accent)
                Spacer(Modifier.width(8.dp))
                Text(if (linked > 0) "Linked devices ($linked)" else "Link Android TV",
                    color = colors.ink, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(.7.dp).height(24.dp).background(colors.muted))
            Box(Modifier.size(52.dp, 48.dp).clickable(enabled = !state.isAuthLoading, role = Role.Button) {
                viewModel.openLinkTvDialog()
            }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.QrCode, "Link Android TV by QR or code", Modifier.size(22.dp), tint = colors.accent)
            }
        }
    }
}

@Composable
private fun SyncStatus(state: ProfileUiState, colors: ProfileColors) {
    val synced = state.lastSyncedAt
    var now by remember(synced) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(synced, state.isSyncing, state.syncError) {
        if (synced > 0 && !state.isSyncing && state.syncError == null) {
            while (true) {
                now = System.currentTimeMillis()
                kotlinx.coroutines.delay(DateUtils.MINUTE_IN_MILLIS)
            }
        }
    }
    val status = when {
        state.isSyncing -> "Syncing…"
        state.syncError != null -> "Sync paused"
        synced <= 0 -> "Ready to sync"
        now - synced < DateUtils.MINUTE_IN_MILLIS -> "Synced just now"
        else -> "Synced " + DateUtils.getRelativeTimeSpanString(synced, now,
            DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val complete = synced > 0 && !state.isSyncing && state.syncError == null
        Icon(if (complete) Icons.Default.CloudDone else Icons.Default.Sync, null, Modifier.size(20.dp),
            tint = when {
                complete -> Color(0xFF25D68A)
                state.syncError != null -> MaterialTheme.colorScheme.error
                else -> colors.accent
            })
        Spacer(Modifier.width(7.dp))
        Text(status, color = colors.muted, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis)
    }
}
