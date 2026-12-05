package com.sumanonline.sumanmovies.tv.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.sumanonline.sumanmovies.tv.R
import com.sumanonline.sumanmovies.tv.data.auth.TvPairingStatus
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.TvError
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary

@Composable
fun TvSignInScreen(
    viewModel: TvSignInViewModel,
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalTvAccent.current.color
    val tokens = LocalTvLayoutTokens.current
    val context = LocalContext.current
    val newCodeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.pairingStatus) {
        if (state.pairingStatus is TvPairingStatus.Approved) {
            onAuthenticated()
        }
    }

    LaunchedEffect(Unit) {
        runCatching { newCodeFocusRequester.requestFocus() }
    }

    val livePairingCode = when (val status = state.pairingStatus) {
        is TvPairingStatus.WaitingForScan -> status.pairingCode
        else -> "------"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF142447),
                        Color(0xFF0A1228),
                        Color(0xFF060B18)
                    )
                )
            )
            .padding(
                horizontal = tokens.overscanHorizontal,
                vertical = tokens.overscanVertical
            )
    ) {
        val compactHeight = maxHeight < 560.dp
        val qrSize = if (compactHeight) 168.dp else 204.dp
        val headingSize = if (compactHeight) 24.sp else 28.sp
        val sectionTitleSize = if (compactHeight) 18.sp else 21.sp
        val codeFontSize = if (compactHeight) 28.sp else 34.sp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Two ways to sign in",
                    color = TvTextPrimary,
                    fontSize = headingSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )

                Image(
                    painter = painterResource(id = R.drawable.tv_banner),
                    contentDescription = "SumanMovies TV",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(if (compactHeight) 42.dp else 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = if (compactHeight) 8.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 28.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Scan QR code",
                        color = TvTextPrimary,
                        fontSize = sectionTitleSize,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Use your camera app or the SumanMovies app on your mobile device.",
                        color = TvTextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(if (compactHeight) 12.dp else 18.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val qrBitmap = state.qrBitmap
                        Box(
                            modifier = Modifier
                                .size(qrSize)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state.pairingStatus is TvPairingStatus.Creating ||
                                    state.pairingStatus is TvPairingStatus.Authenticating -> {
                                    CircularProgressIndicator(color = accent)
                                }

                                qrBitmap != null -> {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "TV Sign-In QR Code",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                else -> {
                                    CircularProgressIndicator(color = accent)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compactHeight) 10.dp else 16.dp))
                    Text(
                        text = "Make sure the QR code is clearly visible on your device's screen. When connected, this page automatically updates.",
                        color = TvTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    when (val status = state.pairingStatus) {
                        is TvPairingStatus.WaitingForScan -> {
                            val mins = status.remainingSeconds / 60
                            val secs = status.remainingSeconds % 60
                            Text(
                                text = String.format("Code expires in %02d:%02d", mins, secs),
                                color = TvTextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        is TvPairingStatus.Authenticating -> {
                            Text(
                                text = "Connecting and syncing your Watch History...",
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        is TvPairingStatus.Expired -> {
                            Text(
                                text = status.message,
                                color = TvError,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        is TvPairingStatus.Error -> {
                            Text(
                                text = status.message,
                                color = TvError,
                                fontSize = 13.sp
                            )
                        }

                        else -> {}
                    }
                }

                Box(
                    modifier = Modifier
                        .height(IntrinsicSize.Max)
                        .fillMaxHeight(0.84f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    Text(
                        text = "OR",
                        color = TvTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0xFF0B142C))
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 28.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "On the mobile app",
                        color = TvTextPrimary,
                        fontSize = sectionTitleSize,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StepLine(number = "1.", text = "Open the SumanMovies app on your Android phone.")
                    Spacer(modifier = Modifier.height(6.dp))
                    StepLine(number = "2.", text = "Sign in and go to Profile -> Link TV.")
                    Spacer(modifier = Modifier.height(6.dp))
                    StepLine(number = "3.", text = "Enter the following code:")

                    Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 12.dp))
                    Text(
                        text = livePairingCode,
                        color = TvTextPrimary,
                        fontSize = codeFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 5.sp
                    )

                    Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 14.dp))
                    PhoneCodePreviewCard(
                        pairingCode = livePairingCode,
                        compact = compactHeight
                    )

                    Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 14.dp))
                    Text(
                        text = "When connected, this page automatically updates.",
                        color = TvTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = TvError,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (!state.isFirebaseConfigured) {
                    Text(
                        text = "Firebase not configured for com.sumanonline.sumanmovies.tv — use Continue as Guest to browse locally.",
                        color = TvTextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionButton(
                        label = "Get a new code",
                        icon = Icons.Default.Refresh,
                        isPrimary = true,
                        onClick = { viewModel.refreshQrCode() },
                        modifier = Modifier.focusRequester(newCodeFocusRequester)
                    )

                    TvActionButton(
                        label = if (state.isGoogleSigningIn) "Signing in..." else "Sign In with Google",
                        icon = Icons.Default.AccountCircle,
                        isPrimary = false,
                        onClick = { viewModel.signInWithGoogle(context, onAuthenticated) }
                    )

                    TvActionButton(
                        label = "Continue as Guest",
                        icon = Icons.Default.PersonOutline,
                        isPrimary = false,
                        onClick = onContinueAsGuest
                    )
                }
            }
        }
    }
}

@Composable
private fun StepLine(
    number: String,
    text: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = number,
            color = TvTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = text,
            color = TvTextPrimary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun PhoneCodePreviewCard(
    pairingCode: String,
    compact: Boolean
) {
    val cardWidth = if (compact) 186.dp else 216.dp
    val cardHeight = if (compact) 98.dp else 118.dp

    Column(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4570B5),
                        Color(0xFF28477D)
                    )
                )
            )
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A2D50))
            )
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF1A2D50))
            )
        }

        Text(
            text = "SumanMovies  •  Link TV",
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.94f))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = pairingCode,
                color = Color(0xFF111827),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
    }
}
