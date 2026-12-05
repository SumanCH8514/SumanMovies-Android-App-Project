package com.sumanonline.sumanmovies.tv.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.R
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TvSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalTvAccent.current.color
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, animationSpec = tween(220)) }
        scale.animateTo(1f, animationSpec = tween(260))
        delay(260L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.14f),
                        TvBgDark
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1A2540),
                                Color(0xFF0E1424)
                            )
                        )
                    )
                    .border(BorderStroke(1.5.dp, accent.copy(alpha = 0.5f)), CircleShape)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "SumanMovies TV",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "SumanMovies TV",
                color = TvTextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Cinema • Series • Anime • Live TV",
                color = TvTextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Designed and Developed by SumanOnline.Com Web Services",
                color = TvTextMuted.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.4.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(30.dp))
            CinematicTvSpinner(
                accent = accent,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
private fun CinematicTvSpinner(
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "tv_splash_spinner")
    val outerRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing)
        ),
        label = "outer_rotation"
    )
    val innerRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing)
        ),
        label = "inner_rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val outerStroke = 3.2.dp.toPx()
        val innerStroke = 2.2.dp.toPx()
        val outerInset = outerStroke / 2f
        val innerInset = size.minDimension * 0.22f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.18f * pulse),
                    Color.Transparent
                )
            ),
            radius = size.minDimension * 0.52f
        )

        drawCircle(
            color = accent.copy(alpha = 0.14f),
            radius = (size.minDimension - outerStroke) / 2f,
            style = Stroke(width = outerStroke)
        )

        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.45f),
                    accent
                )
            ),
            startAngle = outerRotation,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(outerInset, outerInset),
            size = Size(size.width - outerStroke, size.height - outerStroke),
            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
        )

        drawArc(
            color = Color.White.copy(alpha = 0.72f * pulse),
            startAngle = innerRotation,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(innerInset, innerInset),
            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
        )

        drawCircle(
            color = accent.copy(alpha = 0.9f * pulse),
            radius = 3.dp.toPx()
        )
    }
}
