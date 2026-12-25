package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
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

    var appMode by rememberSaveable { mutableStateOf(WaAppMode.WHATSAPP) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var hasFolderAccess by remember { mutableStateOf(true) }
    var recentItems by remember { mutableStateOf<List<WaStatusItem>>(emptyList()) }
    var savedItems by remember { mutableStateOf<List<WaStatusItem>>(emptyList()) }
    var previewKey by rememberSaveable { mutableStateOf<String?>(null) }
    var savingKey by remember { mutableStateOf<String?>(null) }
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
        if (savingKey != null) return
        savingKey = item.key
        scope.launch {
            try {
                val savedFile = withContext(Dispatchers.IO) {
                    saveStatusToDevice(context, item)
                }
                if (savedFile != null) {
                    Toast.makeText(
                        context,
                        if (item.isVideo) "Video saved" else "Image saved",
                        Toast.LENGTH_SHORT
                    ).show()
                    recentItems = recentItems.map { if (it.key == item.key) it.copy(isSaved = true) else it }
                    refreshTrigger++
                } else {
                    Toast.makeText(context, "Failed to save status", Toast.LENGTH_SHORT).show()
                }
            } finally {
                savingKey = null
            }
        }
    }

    fun saveStatusAsImage(item: WaStatusItem, position: Long) {
        if (savingKey != null) return
        savingKey = item.key
        scope.launch {
            try {
                val savedFile = withContext(Dispatchers.IO) {
                    saveVideoFrameAsImage(context, item, position)
                }
                if (savedFile != null) {
                    Toast.makeText(context, "Image saved", Toast.LENGTH_SHORT).show()
                    refreshTrigger++
                } else {
                    Toast.makeText(context, "Failed to extract image", Toast.LENGTH_SHORT).show()
                }
            } finally {
                savingKey = null
            }
        }
    }

    fun deleteSavedStatus(item: WaStatusItem) {
        val file = item.localFile ?: return
        scope.launch {
            val deleted = withContext(Dispatchers.IO) { runCatching { file.delete() }.getOrDefault(false) }
            if (deleted) {
                if (previewKey == item.key) previewKey = null
                refreshTrigger++
            }
            Toast.makeText(context, if (deleted) "Deleted" else "Unable to delete file", Toast.LENGTH_SHORT).show()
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
                clipData = android.content.ClipData.newRawUri(item.name, shareUri)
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
                                    onClick = { previewKey = item.key },
                                    onDownloadClick = {
                                        if (item.isSaved) {
                                            previewKey = item.key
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
        val selectedIndex = previewKey?.let { key -> activeList.indexOfFirst { it.key == key } } ?: -1
        if (selectedIndex >= 0) {
            WaStatusPreviewDialog(
                statuses = activeList,
                initialPage = selectedIndex,
                savedTab = selectedTab == 1,
                savingKey = savingKey,
                onSelect = { previewKey = it },
                onDismiss = { previewKey = null },
                onSave = ::saveStatus,
                onFrame = ::saveStatusAsImage,
                onShare = ::shareStatus,
                onDelete = ::deleteSavedStatus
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

private val statusGreen = Color(0xFF1CDD63)

@Composable
private fun WaStatusPreviewDialog(
    statuses: List<WaStatusItem>,
    initialPage: Int,
    savedTab: Boolean,
    savingKey: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (WaStatusItem) -> Unit,
    onFrame: (WaStatusItem, Long) -> Unit,
    onShare: (WaStatusItem) -> Unit,
    onDelete: (WaStatusItem) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
            onDispose { }
        }
        val pager = rememberPagerState(initialPage = initialPage) { statuses.size }
        val index = pager.currentPage.coerceIn(statuses.indices)
        val item = statuses[index]
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val prefs = remember(context) { context.getSharedPreferences("wa_status_prefs", Context.MODE_PRIVATE) }
        val favoriteKey = "favorite_${item.name}"
        var favorite by remember(favoriteKey) { mutableStateOf(prefs.getBoolean(favoriteKey, false)) }
        var menu by remember(item.key) { mutableStateOf(false) }
        var confirmDelete by remember(item.key) { mutableStateOf(false) }
        var details by remember(item.key) { mutableStateOf(false) }
        var videoPosition by remember(item.key) { mutableStateOf(0L) }
        val timestamp = statusTimestamp(item.lastModified)
        val count = statuses.size
        LaunchedEffect(item.key) { onSelect(item.key) }

        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val compact = maxHeight < 490.dp
            val short = maxHeight < 360.dp
            key(item.key, item.lastModified) {
                StatusArtwork(item, Modifier.fillMaxSize().blur(32.dp), backdrop = true)
            }
            Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Black, .14f to Color.Black, .32f to Color(0x8C000000),
                .53f to Color(0x66000000), .68f to Color(0x99000000),
                .81f to Color(0xFA000000), 1f to Color.Black
            )))
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 60.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, appText(R.string.ap_back), tint = Color.White)
                    }
                    Column(Modifier.weight(1f).padding(start = 2.dp)) {
                        Text("Status preview", color = Color.White, fontSize = 18.sp,
                            lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(timestamp, color = Color(0xFF969699), fontSize = 12.sp,
                            lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconToggleButton(checked = favorite, onCheckedChange = {
                        favorite = it
                        prefs.edit().putBoolean(favoriteKey, it).apply()
                    }) {
                        Icon(if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            "Favorite", Modifier.size(23.dp), tint = if (favorite) statusGreen else Color.White)
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Default.MoreVert, "More options", tint = Color.White)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(appText(R.string.action_details)) },
                                onClick = { menu = false; details = true })
                            if (item.isVideo) {
                                DropdownMenuItem(text = { Text("Save frame as image") },
                                    enabled = savingKey == null,
                                    onClick = { menu = false; onFrame(item, videoPosition) })
                            }
                            if (savedTab) {
                                DropdownMenuItem(text = { Text(appText(R.string.action_delete)) },
                                    enabled = savingKey == null,
                                    onClick = { menu = false; confirmDelete = true })
                            }
                        }
                    }
                }
                // Window the segments so even a large folder keeps legible progress markers.
                val segments = minOf(count, 24)
                val first = (index - segments / 2).coerceIn(0, count - segments)
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 2.dp else 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (segments > 12) 2.dp else 5.dp)) {
                    repeat(segments) { n ->
                        Spacer(Modifier.weight(1f).height(4.dp).background(
                            if (first + n == index) statusGreen else Color(0xFF636466), CircleShape))
                    }
                }
                HorizontalPager(
                    state = pager, key = { statuses[it].key },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { page ->
                    val status = statuses[page]
                    Box(Modifier.fillMaxSize().padding(4.dp),
                        contentAlignment = BiasAlignment(0f, if (compact) 0f else .36f)) {
                        if (status.isVideo && page == pager.settledPage) {
                            StatusVideo(status, paused = menu || details || confirmDelete || pager.isScrollInProgress) {
                                videoPosition = it
                            }
                        } else {
                            StatusArtwork(status, Modifier.fillMaxSize(), backdrop = false)
                        }
                    }
                }
                Text("${index + 1} of $count", Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    color = Color(0xFFC6C6C8), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                if (!short) {
                    StatusStrip(statuses, index, compact) { target ->
                        scope.launch {
                            if (kotlin.math.abs(target - pager.currentPage) > 3) pager.scrollToPage(target)
                            else pager.animateScrollToPage(target)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp,
                    top = if (compact) 6.dp else 40.dp, bottom = if (compact) 4.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val saved = savedTab || item.isSaved
                    val saving = savingKey == item.key
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                        .background(statusGreen)
                        .clickable(enabled = !saved && savingKey == null, role = Role.Button) { onSave(item) }
                        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(if (saved) Icons.Default.CheckCircle else Icons.Default.Download,
                            null, Modifier.size(23.dp), tint = Color.Black)
                        Text(if (saving) "Saving…" else if (saved) "Saved" else appText(R.string.action_save),
                            color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                        .background(Color(0xFF101011)).border(1.dp, Color(0xFF737373), CircleShape)
                        .clickable(role = Role.Button) { onShare(item) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(22.dp), tint = Color.White)
                        Text(appText(R.string.action_share), color = Color.White, fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        if (confirmDelete || details) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false; details = false },
                title = { Text(if (confirmDelete) "Delete saved status?" else appText(R.string.action_details)) },
                text = { Text(if (confirmDelete) item.name else "${item.name}\n$timestamp" +
                    if (item.durationMs > 0) "\n${android.text.format.DateUtils.formatElapsedTime(item.durationMs / 1000)}" else "") },
                confirmButton = {
                    TextButton(onClick = {
                        if (confirmDelete) onDelete(item)
                        confirmDelete = false
                        details = false
                    }) { Text(appText(if (confirmDelete) R.string.action_delete else R.string.ap_close)) }
                },
                dismissButton = {
                    if (confirmDelete) TextButton(onClick = { confirmDelete = false }) {
                        Text(appText(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun statusTimestamp(millis: Long): String {
    if (millis <= 0) return "Date unavailable"
    val context = LocalContext.current
    val date = java.util.Date(millis)
    val day = when (java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()) {
        java.time.LocalDate.now() -> "Today"
        java.time.LocalDate.now().minusDays(1) -> "Yesterday"
        else -> android.text.format.DateFormat.getMediumDateFormat(context).format(date)
    }
    return "$day, ${android.text.format.DateFormat.getTimeFormat(context).format(date)}"
}

@Composable
private fun StatusStrip(
    statuses: List<WaStatusItem>, index: Int, compact: Boolean, select: (Int) -> Unit
) {
    val strip = rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = if (compact) 4.dp else 22.dp)) {
        val side = if (compact) 42.dp else (maxWidth * .153f).coerceIn(48.dp, 72.dp)
        val gap = 6.dp
        val visible = minOf(5, statuses.size)
        val inset = ((maxWidth - side * visible - gap * (visible - 1)) / 2).coerceAtLeast(8.dp)
        LaunchedEffect(index, statuses.size, side) {
            val first = (index - visible / 2).coerceIn(0, statuses.size - visible)
            if (kotlin.math.abs(first - strip.firstVisibleItemIndex) > 5) strip.scrollToItem(first)
            else strip.animateScrollToItem(first)
        }
        LazyRow(state = strip, modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = inset),
            horizontalArrangement = Arrangement.spacedBy(gap)) {
            items(statuses.size, key = { statuses[it].key }) { i ->
                val active = i == index
                val shape = RoundedCornerShape(9.dp)
                Box(Modifier.size(side, side * 1.04f).clip(shape)
                    .border(if (active) 2.dp else .5.dp, if (active) statusGreen else Color.Gray, shape)
                    .selectable(active, role = Role.Button) { select(i) }
                    .padding(if (active) 3.dp else .5.dp).clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF202123))) {
                    StatusArtwork(statuses[i], Modifier.fillMaxSize(), backdrop = false, thumbnail = true)
                    if (statuses[i].isVideo) Icon(Icons.Default.Videocam, "Video",
                        Modifier.align(Alignment.BottomEnd).padding(3.dp).size(16.dp)
                            .background(Color.Black.copy(alpha = .55f), CircleShape).padding(2.dp),
                        tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StatusArtwork(
    item: WaStatusItem, modifier: Modifier, backdrop: Boolean, thumbnail: Boolean = false
) {
    val context = LocalContext.current
    var failed by remember(item.key, item.lastModified) { mutableStateOf(false) }
    val model = if (item.isVideo) {
        val frame by produceState<Bitmap?>(null, item.key, item.lastModified) {
            value = withContext(Dispatchers.IO) { loadVideoThumb(context, item.uri, item.localFile) }
            failed = value == null
        }
        frame
    } else item.localFile ?: item.uri
    if (failed) {
        if (!backdrop) Box(modifier, contentAlignment = Alignment.Center) {
            if (thumbnail) Icon(Icons.Default.Image, "Unavailable", tint = Color.Gray)
            else Text("Status unavailable", color = Color.White)
        }
        return
    }
    if (model == null) return
    val request = remember(model, item.lastModified, backdrop) {
        coil.request.ImageRequest.Builder(context).data(model).apply {
            if (backdrop) {
                // A tiny filtered image also softens the backdrop before Android 12.
                size(14, 28)
                precision(coil.size.Precision.EXACT)
            }
        }.build()
    }
    var ratio by remember(item.key, item.lastModified) { mutableStateOf<Float?>(null) }
    val full = !backdrop && !thumbnail
    val bounds = ratio?.takeIf { full }?.let { Modifier.aspectRatio(it).clip(RoundedCornerShape(6.dp)) } ?: modifier
    AsyncImage(request, if (backdrop) null else item.name, bounds,
        contentScale = if (full) ContentScale.Fit else ContentScale.Crop,
        onSuccess = { state ->
            val drawable = state.result.drawable
            if (full && drawable.intrinsicHeight > 0 && drawable.intrinsicWidth > 0) {
                ratio = drawable.intrinsicWidth.toFloat() / drawable.intrinsicHeight
            }
        },
        onError = { failed = true })
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun StatusVideo(item: WaStatusItem, paused: Boolean, onPaused: (Long) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var resumed by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var failed by remember(item.key) { mutableStateOf(false) }
    var playing by remember(item.key) { mutableStateOf(true) }
    var scrubPosition by remember(item.key) { mutableStateOf(0f) }
    var ratio by remember(item.key) { mutableStateOf(16f / 9f) }
    val player = remember(item.key) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player, owner) {
        val observer = LifecycleEventObserver { source, _ ->
            resumed = source.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (!resumed) player.pause()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(player) {
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { failed = true }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
        })
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        onDispose { player.release() }
    }
    LaunchedEffect(player, resumed, paused, playing) {
        player.playWhenReady = resumed && !paused && playing
        if (!playing) scrubPosition = player.currentPosition.coerceAtLeast(0L).toFloat()
        if (paused) onPaused(player.currentPosition.coerceAtLeast(0L))
    }
    if (failed) {
        TextButton(onClick = { failed = false; player.prepare() }) {
            Text("Video unavailable · Retry", color = Color.White)
        }
    } else {
        Box(Modifier.aspectRatio(ratio).clip(RoundedCornerShape(6.dp))
            .background(Color.Black).clickable(role = Role.Button,
                onClickLabel = if (playing) "Pause" else "Play") { playing = !playing },
            contentAlignment = Alignment.Center) {
            AndroidView(factory = { ctx -> PlayerView(ctx).also { video ->
                video.useController = false
                video.isClickable = false
                video.player = player
            } }, modifier = Modifier.fillMaxSize(), onRelease = { it.player = null })
            if (!playing) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(48.dp)
                    .background(Color.Black.copy(alpha = .6f), CircleShape).padding(8.dp), tint = Color.White)
                val duration = player.duration.takeIf { it > 0 } ?: item.durationMs
                if (duration > 0) {
                    Slider(
                        value = scrubPosition.coerceIn(0f, duration.toFloat()),
                        onValueChange = { scrubPosition = it },
                        onValueChangeFinished = { player.seekTo(scrubPosition.toLong()) },
                        valueRange = 0f..duration.toFloat(),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp),
                        colors = SliderDefaults.colors(thumbColor = statusGreen, activeTrackColor = statusGreen)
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

// Publish only complete files so failed copies do not appear as saved statuses.
private fun writeStatusFile(dir: File, name: String, write: (FileOutputStream) -> Unit): File {
    require(name.isNotBlank() && File(name).name == name && name != "." && name != "..")
    val pending = File.createTempFile(".status-", ".tmp", dir)
    try {
        FileOutputStream(pending).use(write)
        check(pending.length() > 0)
        val target = File(dir, name)
        java.nio.file.Files.move(pending.toPath(), target.toPath())
        return target
    } finally {
        pending.delete()
    }
}

private fun saveStatusToDevice(context: Context, item: WaStatusItem): File? {
    return try {
        val base = getSavedStatusBaseDir(context)
        val sub = File(base, if (item.isVideo) "Videos" else "Images").apply {
            if (!exists()) mkdirs()
        }
        val dest = writeStatusFile(sub, item.name) { output ->
            val source = item.localFile?.inputStream() ?: context.contentResolver.openInputStream(item.uri)
            checkNotNull(source).use { it.copyTo(output) }
        }
        MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), null, null)
        dest
    } catch (_: Exception) {
        null
    }
}

private fun saveVideoFrameAsImage(context: Context, item: WaStatusItem, positionMs: Long): File? {
    val retriever = MediaMetadataRetriever()
    var frame: Bitmap? = null
    var upscaled: Bitmap? = null
    return try {
        val file = item.localFile
        if (file != null && file.exists()) retriever.setDataSource(file.absolutePath)
        else retriever.setDataSource(context, item.uri)

        frame = retriever.getFrameAtTime(positionMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(-1L)
            ?: return null

        upscaled = upscaleStatusBitmap(frame)
        val outputBitmap = upscaled ?: frame

        val base = getSavedStatusBaseDir(context)
        val sub = File(base, "Images").apply {
            if (!exists()) mkdirs()
        }
        val baseName = item.name.substringBeforeLast('.').ifBlank { "status_${System.currentTimeMillis()}" }
        val dest = writeStatusFile(sub, baseName + "_" + System.currentTimeMillis() + ".jpg") { out ->
            check(outputBitmap.compress(Bitmap.CompressFormat.JPEG, 100, out))
        }
        MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("image/jpeg"), null)
        dest
    } catch (_: Exception) {
        null
    } finally {
        if (upscaled != null && upscaled !== frame) {
            try { upscaled.recycle() } catch (_: Exception) {}
        }
        try { frame?.recycle() } catch (_: Exception) {}
        try { retriever.release() } catch (_: Exception) {}
    }
}

private fun upscaleStatusBitmap(src: Bitmap): Bitmap? {
    val srcW = src.width
    val srcH = src.height
    if (srcW <= 0 || srcH <= 0) return null
    val maxDim = maxOf(srcW, srcH)
    val scale = when {
        maxDim < 1280 -> 2.0f
        maxDim < 2160 -> (2560f / maxDim).coerceAtMost(2.0f)
        else -> 1.0f
    }
    if (scale <= 1.01f) return null
    val targetW = (srcW * scale).toInt().coerceAtLeast(srcW)
    val targetH = (srcH * scale).toInt().coerceAtLeast(srcH)
    return try {
        val scaled = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(scaled)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(src, Rect(0, 0, srcW, srcH), Rect(0, 0, targetW, targetH), paint)
        val sharpened = sharpenStatusBitmap(scaled)
        if (sharpened != null && sharpened !== scaled) {
            scaled.recycle()
            sharpened
        } else {
            scaled
        }
    } catch (_: OutOfMemoryError) {
        null
    }
}

private fun sharpenStatusBitmap(src: Bitmap): Bitmap? {
    val w = src.width
    val h = src.height
    if (w < 3 || h < 3) return null
    return try {
        val total = w * h
        val pixels = IntArray(total)
        val outPixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        System.arraycopy(pixels, 0, outPixels, 0, total)
        val strength = 0.22f
        val centerWeight = 1f + 4f * strength
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val up = pixels[idx - w]
                val down = pixels[idx + w]
                val left = pixels[idx - 1]
                val right = pixels[idx + 1]

                val a = (c ushr 24) and 0xFF
                val r = (((c ushr 16) and 0xFF) * centerWeight -
                    (((up ushr 16) and 0xFF) + ((down ushr 16) and 0xFF) +
                        ((left ushr 16) and 0xFF) + ((right ushr 16) and 0xFF)) * strength)
                    .toInt().coerceIn(0, 255)
                val g = (((c ushr 8) and 0xFF) * centerWeight -
                    (((up ushr 8) and 0xFF) + ((down ushr 8) and 0xFF) +
                        ((left ushr 8) and 0xFF) + ((right ushr 8) and 0xFF)) * strength)
                    .toInt().coerceIn(0, 255)
                val b = ((c and 0xFF) * centerWeight -
                    ((up and 0xFF) + (down and 0xFF) +
                        (left and 0xFF) + (right and 0xFF)) * strength)
                    .toInt().coerceIn(0, 255)

                outPixels[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(outPixels, 0, w, 0, 0, w, h)
        result
    } catch (_: OutOfMemoryError) {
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
        if (Build.VERSION.SDK_INT >= 27) {
            retriever.getScaledFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320)
        } else {
            retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
    } catch (_: Exception) {
        null
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}
