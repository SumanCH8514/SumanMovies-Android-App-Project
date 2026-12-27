package com.sumanonline.sumanmovies.ui.screens.mmsbunny

import android.graphics.Matrix
import android.net.Uri
import android.view.TextureView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyMobileClient
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyScopeType
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoCard
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MMSBunnyDetailsScreen(
    videoIdOrUrl: String,
    initialThumbUrl: String?,
    initialPreviewUrl: String?,
    viewModel: MMSBunnyViewModel,
    onBack: () -> Unit,
    onPlayVideo: (MediaItem) -> Unit,
    onOpenScope: (MMSBunnyScopeType, String, String) -> Unit,
    onRelatedClick: (MMSBunnyVideoCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailsState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPreviewVideo by remember(videoIdOrUrl) { mutableStateOf(true) }
    var isLoadingDownload by remember { mutableStateOf(false) }
    var downloadOptions by remember { mutableStateOf<List<StreamSource>>(emptyList()) }
    var showDownloadSheet by remember { mutableStateOf(false) }

    LaunchedEffect(videoIdOrUrl) {
        viewModel.loadVideoDetails(videoIdOrUrl)
    }

    val resolvedThumb = state.details?.thumbnailUrl ?: initialThumbUrl
    val resolvedPreview = initialPreviewUrl?.takeIf { it.isNotBlank() }
        ?: state.details?.previewVideoUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .navigationBarsPadding()
    ) {
        when {
            state.isLoading && state.details == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(CardDark)
                    ) {
                        if (!resolvedThumb.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedThumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            }

            state.details == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error ?: "Failed to load details", color = TextSecondary)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.loadVideoDetails(videoIdOrUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            else -> {
                val details = state.details!!
                val mediaItem = remember(details) {
                    MediaItem(
                        id = details.id,
                        title = details.title,
                        posterUrl = details.thumbnailUrl ?: initialThumbUrl,
                        backdropUrl = details.thumbnailUrl ?: initialThumbUrl,
                        overview = details.description,
                        mediaType = MediaType.MOVIE,
                        provider = "mmsbunny"
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clipToBounds()
                                .background(Color.Black)
                        ) {
                            if (!resolvedThumb.isNullOrBlank()) {
                                AsyncImage(
                                    model = resolvedThumb,
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (showPreviewVideo && !resolvedPreview.isNullOrBlank()) {
                                MMSBunnyPreviewPlayer(
                                    previewUrl = resolvedPreview,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.45f),
                                                Color.Transparent,
                                                BgDark.copy(alpha = 0.92f)
                                            )
                                        )
                                    )
                            )

                            if (!resolvedPreview.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .statusBarsPadding()
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                        .clickable { showPreviewVideo = !showPreviewVideo }
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = if (showPreviewVideo) accent else TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (showPreviewVideo) "Preview" else "Thumb",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            details.duration?.takeIf { it.isNotBlank() }?.let { dur ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(dur, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = details.title,
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 25.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                details.uploadDate?.let {
                                    Text(it, color = TextSecondary, fontSize = 12.sp)
                                }
                                details.views?.let {
                                    Text("$it views", color = TextSecondary, fontSize = 12.sp)
                                }
                                details.rating?.let {
                                    Text(
                                        "★ $it",
                                        color = Color(0xFFFACC15),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlayVideo(mediaItem) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Watch Now", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = !isLoadingDownload,
                                onClick = {
                                    isLoadingDownload = true
                                    scope.launch {
                                        val fetched = runCatching {
                                            MMSBunnyMobileClient().getStreams(details.url)
                                        }.getOrDefault(emptyList())
                                        isLoadingDownload = false
                                        if (fetched.isNotEmpty()) {
                                            downloadOptions = fetched
                                            showDownloadSheet = true
                                        } else {
                                            Toast.makeText(context, "No download links found", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                border = BorderStroke(1.dp, BorderDark),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardDark,
                                    contentColor = TextPrimary
                                )
                            ) {
                                if (isLoadingDownload) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = accent
                                    )
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Download", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    if (details.actors.isNotEmpty()) {
                        item {
                            Text(
                                text = "Models",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(details.actors, key = { it.url }) { actor ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(CardDark)
                                            .border(1.dp, BorderDark, RoundedCornerShape(24.dp))
                                            .clickable {
                                                onOpenScope(MMSBunnyScopeType.MODEL, actor.name, actor.url)
                                            }
                                            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CardElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!actor.avatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = actor.avatarUrl,
                                                    contentDescription = actor.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = TextMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = actor.name,
                                            color = TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (details.description.isNotBlank()) {
                        item {
                            Text(
                                text = details.description,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (details.categories.isNotEmpty()) {
                        item {
                            Text(
                                text = "Categories",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(details.categories, key = { it.url }) { cat ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CardDark)
                                            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                                            .clickable {
                                                onOpenScope(MMSBunnyScopeType.CATEGORY, cat.name, cat.url)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = cat.name,
                                            color = TextPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (details.tags.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tags",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(details.tags, key = { it.url }) { tag ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CardElevated)
                                            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                                            .clickable {
                                                onOpenScope(MMSBunnyScopeType.TAG, tag.name, tag.url)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Tag,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = tag.name,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    details.uploader?.let { uploader ->
                        item {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CardDark)
                                    .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onOpenScope(MMSBunnyScopeType.UPLOADER, uploader.name, uploader.url)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Normal)) {
                                            append("Uploaded by ")
                                        }
                                        withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                                            append(uploader.name)
                                        }
                                    },
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (details.relatedVideos.isNotEmpty()) {
                        item {
                            Text(
                                text = "Related Videos (${details.relatedVideos.size})",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        val rows = details.relatedVideos.chunked(2)
                        items(rows, key = { row -> row.joinToString(",") { it.url } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { related ->
                                    MMSBunnyVideoCardItem(
                                        video = related,
                                        onClick = { onRelatedClick(related) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        if (showDownloadSheet && state.details != null) {
            val details = state.details!!
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showDownloadSheet = false },
                sheetState = sheetState,
                containerColor = Color(0xFF0B0B0F)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = details.thumbnailUrl ?: initialThumbUrl,
                            contentDescription = details.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(78.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardDark)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = details.title,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "MMSBunny Direct MP4",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { showDownloadSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = BorderDark)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Download options",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))

                    downloadOptions.forEach { stream ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardDark)
                                .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stream.quality.ifBlank { "HD" },
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val subtitle = buildString {
                                    stream.sizeFormatted?.takeIf { it.isNotBlank() }?.let {
                                        append(it)
                                        append(" • ")
                                    }
                                    append(stream.mirrorName?.takeIf { it.isNotBlank() } ?: "MMSBunny CDN")
                                }
                                Text(subtitle, color = TextSecondary, fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = {
                                    val app = context.applicationContext as? SumanMoviesApp
                                    val downloadItem = MediaItem(
                                        id = details.id,
                                        title = details.title,
                                        posterUrl = details.thumbnailUrl ?: initialThumbUrl,
                                        backdropUrl = details.thumbnailUrl ?: initialThumbUrl,
                                        overview = details.description,
                                        mediaType = MediaType.MOVIE,
                                        provider = "mmsbunny"
                                    )
                                    showDownloadSheet = false
                                    scope.launch {
                                        val queued = runCatching {
                                            app?.downloadManager?.enqueueDownload(downloadItem, stream)
                                        }.getOrNull()
                                        Toast.makeText(
                                            context,
                                            if (queued != null) "Download started (${stream.quality})" else "Unable to start download",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Download", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MMSBunnyPreviewPlayer(
    previewUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textureRef = remember { mutableStateOf<TextureView?>(null) }
    val player = remember(previewUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(Uri.parse(previewUrl)))
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val tv = textureRef.value ?: return
                if (tv.width == 0 || tv.height == 0 || videoSize.width == 0 || videoSize.height == 0) return
                val viewRatio = tv.width.toFloat() / tv.height.toFloat()
                val videoRatio = videoSize.width.toFloat() / videoSize.height.toFloat()
                val scaleX: Float
                val scaleY: Float
                if (videoRatio > viewRatio) {
                    scaleX = videoRatio / viewRatio
                    scaleY = 1f
                } else {
                    scaleX = 1f
                    scaleY = viewRatio / videoRatio
                }
                val matrix = Matrix()
                matrix.setScale(scaleX, scaleY, tv.width / 2f, tv.height / 2f)
                tv.setTransform(matrix)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.clearVideoTextureView(textureRef.value)
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                textureRef.value = this
                player.setVideoTextureView(this)
            }
        },
        update = { view ->
            textureRef.value = view
            player.setVideoTextureView(view)
        },
        modifier = modifier.clipToBounds()
    )
}
