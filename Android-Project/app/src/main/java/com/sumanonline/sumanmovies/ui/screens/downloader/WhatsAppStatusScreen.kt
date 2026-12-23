package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private data class WaStatusItem(
    val key: String,
    val name: String,
    val uri: Uri,
    val localFile: File? = null,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val lastModified: Long = 0L,
    val isSaved: Boolean = false
)

private enum class WaAppMode(
    val label: String,
    val prefKey: String,
    val safDocPath: String,
    val legacyDir: String
) {
    WHATSAPP(
        label = "WhatsApp",
        prefKey = "wa_tree_uri_standard",
        safDocPath = "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
        legacyDir = "WhatsApp/Media/.Statuses"
    ),
    BUSINESS(
        label = "WA Business",
        prefKey = "wa_tree_uri_business",
        safDocPath = "primary:Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses",
        legacyDir = "WhatsApp Business/Media/.Statuses"
    )
}

@Composable
fun WhatsAppStatusScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("wa_status_prefs", Context.MODE_PRIVATE)
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 6.dp
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val waGreen = Color(0xFF1FC45B)

    var appMode by remember { mutableStateOf(WaAppMode.WHATSAPP) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var hasFolderAccess by remember { mutableStateOf(true) }
    var recentItems by remember { mutableStateOf<List<WaStatusItem>>(emptyList()) }
    var savedItems by remember { mutableStateOf<List<WaStatusItem>>(emptyList()) }
    var previewItem by remember { mutableStateOf<WaStatusItem?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: Exception) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
            }
            prefs.edit().putString(appMode.prefKey, treeUri.toString()).apply()
            refreshTrigger++
        }
    }

    fun requestFolderPermission(mode: WaAppMode) {
        val initialUri = try {
            DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                mode.safDocPath
            )
        } catch (_: Exception) {
            null
        }
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && initialUri != null) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
            }
        }
        try {
            folderPicker.launch(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) initialUri else null
            )
        } catch (_: Exception) {
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open folder picker", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(appMode, refreshTrigger) {
        isLoading = true
        val saved = withContext(Dispatchers.IO) { loadSavedStatuses(context) }
        val savedNames = saved.map { it.name.lowercase() }.toSet()
        savedItems = saved

        val (granted, recents) = withContext(Dispatchers.IO) {
            loadRecentStatuses(context, prefs, appMode, savedNames)
        }
        hasFolderAccess = granted
        recentItems = recents
        isLoading = false
    }

    fun saveStatus(item: WaStatusItem) {
        scope.launch {
            val savedFile = withContext(Dispatchers.IO) {
                saveStatusToDevice(context, item)
            }
            if (savedFile != null) {
                Toast.makeText(context, "Saved to Downloads", Toast.LENGTH_SHORT).show()
                if (previewItem?.key == item.key) {
                    previewItem = item.copy(isSaved = true, localFile = savedFile)
                }
                refreshTrigger++
            } else {
                Toast.makeText(context, "Failed to save status", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun deleteSavedStatus(item: WaStatusItem) {
        val file = item.localFile ?: return
        try {
            file.delete()
            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
            previewItem = null
            refreshTrigger++
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to delete file", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareStatus(item: WaStatusItem) {
        try {
            val shareUri = if (item.localFile != null && item.localFile.exists()) {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    item.localFile
                )
            } else {
                item.uri
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (item.isVideo) "video/*" else "image/*"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Status"))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share status", Toast.LENGTH_SHORT).show()
        }
    }

    val activeList = if (selectedTab == 0) recentItems else savedItems

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(topInset))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }

                WaBrandTogglePill(
                    mode = appMode,
                    onToggle = { next ->
                        if (appMode != next) appMode = next
                    },
                    accentGreen = waGreen
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = appMode.label,
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showInfoDialog = true },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "How does it work?",
                        tint = TextPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }

                IconButton(
                    onClick = { refreshTrigger++ },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = TextPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Recent", "Saved").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    val textColor by animateColorAsState(
                        targetValue = if (active) Color.White else Color(0xFF9CA3AF),
                        animationSpec = tween(180),
                        label = "waTabText"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (active) Color.White else amoledSurface(Color(0xFF1F2229)))
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = waGreen,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    selectedTab == 0 && !hasFolderAccess -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = if (appMode == WaAppMode.WHATSAPP) R.drawable.ic_brand_whatsapp
                                        else R.drawable.ic_brand_whatsapp_business
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(58.dp)
                                )
                                Text(
                                    text = "Grant ${appMode.label} Status Access",
                                    color = TextPrimary,
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap below and select \"Use this folder\" on the .Statuses folder to view and save cached statuses.",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(waGreen)
                                        .clickable { requestFolderPermission(appMode) }
                                        .padding(horizontal = 22.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Use Status Folder",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    activeList.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (selectedTab == 0) "No recent statuses found" else "No saved statuses yet",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (selectedTab == 0) {
                                        "View a status in ${appMode.label}, then tap refresh here."
                                    } else {
                                        "Tap the download icon on any status to save it here."
                                    },
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 10.dp,
                                end = 10.dp,
                                top = 12.dp,
                                bottom = navInset + 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeList, key = { it.key }) { item ->
                                WaStatusGridCard(
                                    item = item,
                                    onClick = { previewItem = item },
                                    onDownloadClick = {
                                        if (item.isSaved && selectedTab == 1) {
                                            previewItem = item
                                        } else {
                                            saveStatus(item)
                                        }
                                    }
                                )
                            }
                            item(span = { GridItemSpan(3) }, key = "wa_brand_footer") {
                                BrandFooterWatermark()
                            }
                        }
                    }
                }
            }
        }
        previewItem?.let { current ->
            WaStatusPreviewDialog(
                item = current,
                isSavedTab = selectedTab == 1,
                accentGreen = waGreen,
                onDismiss = { previewItem = null },
                onSave = { saveStatus(current) },
                onShare = { shareStatus(current) },
                onDelete = { deleteSavedStatus(current) }
            )
        }
    }

    if (showInfoDialog) {
        Dialog(onDismissRequest = { showInfoDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(amoledSurface(Color(0xFF212121)))
                    .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "How does it work?",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "We are not affiliated or officially connected with WhatsApp Inc in any way. And, we do not have any access to your WhatsApp messages.",
                    color = Color(0xFFE0E0E0),
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "This feature is intended to provide you with a more convenient way to explore, save and share the status videos cached in your device storage.",
                    color = Color(0xFFE0E0E0),
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text(
                            text = "GOT IT",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaBrandTogglePill(
    mode: WaAppMode,
    onToggle: (WaAppMode) -> Unit,
    accentGreen: Color
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (mode == WaAppMode.WHATSAPP) 2.dp else 30.dp,
        animationSpec = tween(200),
        label = "waToggleThumb"
    )
    Box(
        modifier = Modifier
            .width(62.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(accentGreen)
            .clickable {
                onToggle(if (mode == WaAppMode.WHATSAPP) WaAppMode.BUSINESS else WaAppMode.WHATSAPP)
            }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 2.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_whatsapp),
                contentDescription = "WhatsApp",
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
            )
            Image(
                painter = painterResource(id = R.drawable.ic_brand_whatsapp_business),
                contentDescription = "WhatsApp Business",
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun WaStatusGridCard(
    item: WaStatusItem,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val context = LocalContext.current
    var videoThumb by remember(item.key) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.key) {
        if (item.isVideo) {
            videoThumb = withContext(Dispatchers.IO) {
                loadVideoThumb(context, item.uri, item.localFile)
            }
        }
    }

    val isNew = !item.isSaved && (System.currentTimeMillis() - item.lastModified) <= 24L * 60L * 60L * 1000L

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(8.dp))
            .background(amoledSurface(Color(0xFF15171B)))
            .clickable { onClick() }
    ) {
        if (item.isVideo) {
            val bmp = videoThumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            AsyncImage(
                model = item.localFile ?: item.uri,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable { onDownloadClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.isSaved) Icons.Default.CheckCircle else Icons.Outlined.ArrowCircleDown,
                contentDescription = if (item.isSaved) "Saved" else "Save",
                tint = if (item.isSaved) Color(0xFF25D366) else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        if (isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFEC4899))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = "NEW",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
            }
        }

        if (item.isVideo && item.durationMs > 0L) {
            val sec = (item.durationMs / 1000L).coerceAtLeast(0L)
            Text(
                text = String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun WaStatusPreviewDialog(
    item: WaStatusItem,
    isSavedTab: Boolean,
    accentGreen: Color,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (item.isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(item.localFile?.let { Uri.fromFile(it) } ?: item.uri)
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-16).dp)
                )
            } else {
                AsyncImage(
                    model = item.localFile ?: item.uri,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(y = (-16).dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
                if (!item.isSaved && !isSavedTab) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accentGreen)
                            .clickable { onSave() }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Save",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(amoledSurface(Color(0xFF1F242C)))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(50))
                        .clickable { onShare() }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Share",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isSavedTab && item.localFile != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2B1416))
                            .border(BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)), RoundedCornerShape(50))
                            .clickable { onDelete() }
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Delete",
                            color = Color(0xFFF87171),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
        }
    }
}

private fun getSavedStatusBaseDir(context: Context): File {
    val publicDl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val primary = File(publicDl, "SumanOnline Web Services/SumanMovies/MediaDownloader/WhatsApp Status")
    val ok = try {
        if (!primary.exists()) primary.mkdirs()
        primary.exists() && primary.canWrite()
    } catch (_: Exception) {
        false
    }
    if (ok) return primary
    val fallbackBase = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
    return File(fallbackBase, "SumanOnline Web Services/SumanMovies/MediaDownloader/WhatsApp Status").apply {
        if (!exists()) mkdirs()
    }
}

private fun loadSavedStatuses(context: Context): List<WaStatusItem> {
    val base = getSavedStatusBaseDir(context)
    val subDirs = listOf(File(base, "Videos"), File(base, "Images"), base)
    val list = mutableListOf<WaStatusItem>()
    val seen = mutableSetOf<String>()
    for (dir in subDirs) {
        val files = dir.listFiles() ?: continue
        for (f in files) {
            if (!f.isFile || !isSupportedStatusFile(f.name) || !seen.add(f.absolutePath)) continue
            val isVideo = isVideoName(f.name)
            val dur = if (isVideo) readDurationMs(context, Uri.fromFile(f), f) else 0L
            list.add(
                WaStatusItem(
                    key = "saved_${f.absolutePath}",
                    name = f.name,
                    uri = Uri.fromFile(f),
                    localFile = f,
                    isVideo = isVideo,
                    durationMs = dur,
                    lastModified = f.lastModified(),
                    isSaved = true
                )
            )
        }
    }
    return list.sortedByDescending { it.lastModified }
}

private fun loadRecentStatuses(
    context: Context,
    prefs: android.content.SharedPreferences,
    mode: WaAppMode,
    savedNames: Set<String>
): Pair<Boolean, List<WaStatusItem>> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val savedUriStr = prefs.getString(mode.prefKey, null)
        if (!savedUriStr.isNullOrBlank()) {
            val treeUri = Uri.parse(savedUriStr)
            val hasPerm = context.contentResolver.persistedUriPermissions.any {
                it.uri == treeUri && it.isReadPermission
            }
            if (hasPerm) {
                val docDir = DocumentFile.fromTreeUri(context, treeUri)
                if (docDir != null && docDir.exists() && docDir.canRead()) {
                    val items = docDir.listFiles()
                        .filter { it.isFile && !it.name.isNullOrBlank() && isSupportedStatusFile(it.name!!) }
                        .map { df ->
                            val name = df.name!!
                            val isVideo = isVideoName(name)
                            val dur = if (isVideo) readDurationMs(context, df.uri, null) else 0L
                            WaStatusItem(
                                key = "saf_${df.uri}",
                                name = name,
                                uri = df.uri,
                                isVideo = isVideo,
                                durationMs = dur,
                                lastModified = df.lastModified(),
                                isSaved = savedNames.contains(name.lowercase())
                            )
                        }
                        .sortedByDescending { it.lastModified }
                    return true to items
                }
            }
        }
        return false to emptyList()
    }

    val ext = Environment.getExternalStorageDirectory()
    val dir = File(ext, mode.legacyDir)
    if (!dir.exists() || !dir.canRead()) return true to emptyList()
    val items = dir.listFiles()
        .orEmpty()
        .filter { it.isFile && isSupportedStatusFile(it.name) }
        .map { f ->
            val isVideo = isVideoName(f.name)
            val dur = if (isVideo) readDurationMs(context, Uri.fromFile(f), f) else 0L
            WaStatusItem(
                key = "legacy_${f.absolutePath}",
                name = f.name,
                uri = Uri.fromFile(f),
                localFile = f,
                isVideo = isVideo,
                durationMs = dur,
                lastModified = f.lastModified(),
                isSaved = savedNames.contains(f.name.lowercase())
            )
        }
        .sortedByDescending { it.lastModified }
    return true to items
}

private fun saveStatusToDevice(context: Context, item: WaStatusItem): File? {
    return try {
        val base = getSavedStatusBaseDir(context)
        val sub = File(base, if (item.isVideo) "Videos" else "Images").apply {
            if (!exists()) mkdirs()
        }
        val dest = File(sub, item.name)
        if (item.localFile != null && item.localFile.exists()) {
            item.localFile.copyTo(dest, overwrite = true)
        } else {
            context.contentResolver.openInputStream(item.uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
        }
        MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), null, null)
        dest
    } catch (_: Exception) {
        null
    }
}

private fun isSupportedStatusFile(name: String): Boolean {
    val l = name.lowercase()
    return !l.startsWith(".") && (
        l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".png") ||
            l.endsWith(".webp") || l.endsWith(".mp4") || l.endsWith(".mkv") || l.endsWith(".3gp")
        )
}

private fun isVideoName(name: String): Boolean {
    val l = name.lowercase()
    return l.endsWith(".mp4") || l.endsWith(".mkv") || l.endsWith(".3gp")
}

private fun readDurationMs(context: Context, uri: Uri, file: File?): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        if (file != null && file.exists()) retriever.setDataSource(file.absolutePath)
        else retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}

private fun loadVideoThumb(context: Context, uri: Uri, file: File?): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        if (file != null && file.exists()) retriever.setDataSource(file.absolutePath)
        else retriever.setDataSource(context, uri)
        retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) {
        null
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}
