package com.sumanonline.sumanmovies.ui.screens.about

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.theme.appText
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.amoledSurface
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@Composable
fun AboutProjectScreen(
    onBack: () -> Unit,
    onCheckForUpdates: (() -> Unit)? = null,
    isCheckingForUpdates: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppAccent.current.adaptive
    val context = LocalContext.current

    var showChangelogDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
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
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "About Project",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    amoledSurface(accent.copy(alpha = 0.22f)),
                                    CardElevated
                                )
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppBrandLogo(
                            accentColor = accent,
                            size = 80.dp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "SumanMovies",
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.18f))
                                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    color = accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, BorderDark, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Build ${BuildConfig.VERSION_CODE}",
                                    color = TextMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (BuildConfig.DEBUG) Color(0xFFEF5350).copy(alpha = 0.2f)
                                        else Color(0xFF66BB6A).copy(alpha = 0.2f)
                                    )
                                    .border(
                                        1.dp,
                                        if (BuildConfig.DEBUG) Color(0xFFEF5350).copy(alpha = 0.5f)
                                        else Color(0xFF66BB6A).copy(alpha = 0.5f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (BuildConfig.DEBUG) "Debug" else "Production",
                                    color = if (BuildConfig.DEBUG) Color(0xFFEF5350) else Color(0xFF66BB6A),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Stream, Download & Track — All in One Place",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "A SumanOnline.Com Project",
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )

                        if (onCheckForUpdates != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { if (!isCheckingForUpdates) onCheckForUpdates() },
                                enabled = !isCheckingForUpdates,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = accent.contrastInk,
                                    disabledContainerColor = accent.copy(alpha = 0.65f),
                                    disabledContentColor = accent.contrastInk
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                            ) {
                                if (isCheckingForUpdates) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        color = accent.contrastInk,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Checking...",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Check for Updates",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            item {
                AboutSectionHeader(title = "ABOUT SUMANMOVIES")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "SumanMovies brings movies, web series, anime, K-dramas, and live TV together in one fast, clean app. " +
                            "Switch effortlessly between multiple streaming sources, enjoy smooth HD/4K playback with subtitles and multi-audio, " +
                            "and save your favorite titles offline whenever you want.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            item {
                AboutSectionHeader(title = "WHAT YOU CAN DO")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserFeatureItem(
                        icon = Icons.Default.Movie,
                        accentColor = accent,
                        title = "Movies, Series, Anime & Live TV",
                        desc = "Browse curated catalogs across multiple providers with smart server fallback and dual-audio support."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.PlayArrow,
                        accentColor = accent,
                        title = "Fast, Smooth Playback",
                        desc = "Quick video startup, lookahead buffering, gesture controls, styled subtitles, audio track switching, and Chromecast."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.CloudDownload,
                        accentColor = accent,
                        title = "Offline Downloads & Local Media",
                        desc = "Save movies and episodes in your preferred quality. Open local audio or video files directly from your File Manager."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.Download,
                        accentColor = accent,
                        title = "Media Downloader",
                        desc = "Download videos and reels from YouTube, YouTube Shorts, Instagram, Facebook, Twitter/X, and LinkedIn in crisp quality."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.MusicNote,
                        accentColor = accent,
                        title = "Spotify & YouTube Music Downloader",
                        desc = "Search and save your favorite songs with embedded audio quality and listen offline inside the built-in music player."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.PhotoLibrary,
                        accentColor = accent,
                        title = "WhatsApp Status Saver",
                        desc = "Quickly preview and save photo and video statuses directly to your device before they disappear."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.Sync,
                        accentColor = accent,
                        title = "Watch Tracker & Cloud Sync",
                        desc = "Keep your watch history, bookmarks, settings, and AniList progress synced across devices — including QR-linked Android TV."
                    )
                    AboutDivider()
                    UserFeatureItem(
                        icon = Icons.Default.Shield,
                        accentColor = accent,
                        title = "Built-In Privacy Controls",
                        desc = "Optional 18+ providers are hidden unless you turn them on, and they are automatically excluded from Continue Watching and Watch Tracker."
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            item {
                AboutSectionHeader(title = "QUICK TIPS")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTipItem(
                        title = "Buffering or link unavailable?",
                        desc = "Tap the server chip inside the player to switch to another available source or retry fetching."
                    )
                    QuickTipItem(
                        title = "Need subtitles?",
                        desc = "Tap the CC button during playback to switch tracks or search OpenSubtitles."
                    )
                    QuickTipItem(
                        title = "Reinstalled the app?",
                        desc = "Your previously saved files inside your Downloads folder are automatically scanned and shown again."
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            item {
                AboutSectionHeader(title = "APP INFO")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                ) {
                    AboutDetailRow(label = "Version", value = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                    AboutDivider()
                    AboutDetailRow(label = "Edition", value = if (BuildConfig.DEBUG) "Beta / Debug" else "Stable Release")
                    AboutDivider()
                    AboutDetailRow(label = "Compatibility", value = "Android 8.0+ (Target API 35)")
                    AboutDivider()
                    AboutDetailRow(label = "Package", value = BuildConfig.APPLICATION_ID)
                    AboutDivider()
                    AboutDetailRow(label = "Made By", value = "SumanOnline.Com")
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }

            item {
                AboutSectionHeader(title = "LINKS & SUPPORT")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                ) {
                    AboutActionRow(
                        icon = Icons.Default.Web,
                        title = "Official Web Companion",
                        subtitle = "sumanmoviesapp.sumanonline.com",
                        accentColor = accent,
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://sumanmoviesapp.sumanonline.com/")
                            )
                            context.startActivity(intent)
                        }
                    )
                    AboutDivider()
                    AboutActionRow(
                        icon = Icons.Default.NewReleases,
                        title = "What's New in v${BuildConfig.VERSION_NAME}",
                        subtitle = "View changes, new providers, and fixes",
                        accentColor = accent,
                        onClick = { showChangelogDialog = true }
                    )
                    AboutDivider()
                    AboutActionRow(
                        icon = Icons.Default.Description,
                        title = "Open Source Licenses",
                        subtitle = "Third-party libraries and licenses",
                        accentColor = accent,
                        onClick = { showLicensesDialog = true }
                    )
                    AboutDivider()
                    AboutActionRow(
                        icon = Icons.Default.Email,
                        title = "Email Support",
                        subtitle = "support_sumanmovies@sumanonline.com",
                        accentColor = accent,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_SENDTO,
                                        Uri.parse("mailto:support_sumanmovies@sumanonline.com")
                                    )
                                )
                            }
                        }
                    )
                    AboutDivider()
                    AboutActionRow(
                        icon = Icons.Default.Policy,
                        title = "Legal Disclaimer",
                        subtitle = "Terms of usage and media indexing policy",
                        accentColor = accent,
                        onClick = { showDisclaimerDialog = true }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "© 2026 SumanOnline.Com • All Rights Reserved",
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "A SumanOnline Project",
                            color = accent.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showChangelogDialog) {
        ChangelogDialog(onDismiss = { showChangelogDialog = false })
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = {
                Text(
                    text = "Open Source Licenses",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "SumanMovies utilizes the following open-source libraries:",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    item {
                        LicenseItem(name = "Jetpack Compose & Material 3", license = "Apache License 2.0")
                        LicenseItem(name = "AndroidX Media3 (ExoPlayer)", license = "Apache License 2.0")
                        LicenseItem(name = "AndroidX Room & KSP", license = "Apache License 2.0")
                        LicenseItem(name = "Square OkHttp & Retrofit", license = "Apache License 2.0")
                        LicenseItem(name = "Coil Compose (Image Loading)", license = "Apache License 2.0")
                        LicenseItem(name = "Kotlinx Coroutines", license = "Apache License 2.0")
                        LicenseItem(name = "Google Gson", license = "Apache License 2.0")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showLicensesDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text(appText(R.string.ap_close), color = accent.contrastInk, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = CardElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }

    if (showDisclaimerDialog) {
        Dialog(
            onDismissRequest = { showDisclaimerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardElevated)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Legal Disclaimer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Terms of use & copyright notice",
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = { showDisclaimerDialog = false }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AboutDivider()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "By using SumanMovies, you acknowledge and agree to the following terms:",
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        )
                    }
                    item {
                        DisclaimerSection(
                            title = "No Hosted Content",
                            body = "SumanMovies is strictly a media player, browser, and client interface. The app and its developer do not host, upload, store, distribute, or control any movies, series, anime, music, live TV streams, or downloadable files on any developer-owned server."
                        )
                    }
                    item { AboutDivider() }
                    item {
                        DisclaimerSection(
                            title = "Third-Party Sources & Links",
                            body = "All streams, metadata, subtitles, and links displayed in the app are fetched directly from independent, publicly accessible third-party websites and services. The developer has no affiliation with, endorsement of, or control over the availability, accuracy, legality, or content of those external sources."
                        )
                    }
                    item { AboutDivider() }
                    item {
                        DisclaimerSection(
                            title = "User Responsibility",
                            body = "You are solely responsible for how you use SumanMovies, including ensuring that any content you stream, download, or save complies with copyright laws and regulations in your jurisdiction. For the Media Downloader, Music Downloader, and WhatsApp Status Saver tools, only save content that you own or have permission to download for personal use."
                        )
                    }
                    item { AboutDivider() }
                    item {
                        DisclaimerSection(
                            title = "Copyright & DMCA",
                            body = "All trademarks, titles, logos, artwork, and media belong exclusively to their respective copyright owners. Because no media is hosted by SumanMovies or its developer, any copyright, takedown, or DMCA requests must be directed to the respective third-party hosting website or CDN provider. For app-related DMCA inquiries or to report a link, reach out below:"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:dmca@sumanonline.com"))
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "dmca@sumanonline.com",
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    item { AboutDivider() }
                    item {
                        DisclaimerSection(
                            title = "Age-Restricted (18+) Sources",
                            body = "Optional 18+ providers are hidden by default. By enabling them, you confirm that you are of legal age in your region to view adult material and assume full responsibility for doing so."
                        )
                    }
                    item { AboutDivider() }
                    item {
                        DisclaimerSection(
                            title = "No Warranty & Limitation of Liability",
                            body = "This application is provided \"as is\" without warranties of any kind. To the maximum extent permitted by applicable law, the developer and contributors shall not be liable for any direct, indirect, incidental, or consequential damages arising from your use of the app or any third-party content or service."
                        )
                    }
                }

                AboutDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = { showDisclaimerDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = accent.contrastInk
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = "Understood",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
    Text(
        text = title,
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun AboutDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 12.5.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 11.sp
            )
        }
        Icon(
            imageVector = Icons.Default.OpenInNew,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun AboutDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BorderDark)
    )
}

@Composable
private fun UserFeatureItem(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                color = TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun QuickTipItem(title: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = LocalAppAccent.current.adaptive,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = desc,
                color = TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun ArchitectureHighlightItem(title: String, desc: String) {
    Column {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = desc,
            color = TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun DisclaimerSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            color = TextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.5.sp
        )
    }
}

@Composable
private fun LicenseItem(name: String, license: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = name, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Text(text = license, color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun AppBrandLogo(
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.35f),
                spotColor = accentColor.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(amoledSurface(Color(0xFF0A1428)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        accentColor.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.38f
                    scaleY = 1.38f
                }
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "SumanMovies Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.38f
                    scaleY = 1.38f
                }
        )
    }
}
