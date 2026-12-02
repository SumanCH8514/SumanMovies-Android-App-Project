package com.sumanonline.sumanmovies.ui.screens.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.sumanonline.sumanmovies.R
import kotlinx.coroutines.delay

@Composable
fun CinematicSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1400)
        visible = false
        delay(300)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(300)),
        modifier = modifier
    ) {
        val painter = painterResource(id = R.drawable.sumanmovies_splash)
        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF010B2E),
                            Color(0xFF031954),
                            Color(0xFF031445),
                            Color(0xFF010924)
                        )
                    )
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    visible = false
                    onFinished()
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF0B46B5).copy(alpha = 0.36f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.08f),
                                radius = size.width * 0.85f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFB84700).copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.96f),
                                radius = size.width * 0.65f
                            )
                        )
                    }
            )

            Image(
                painter = painter,
                contentDescription = "SumanMovies",
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val intrinsic = painter.intrinsicSize
                        val imageAspect = if (intrinsic.width > 0f && intrinsic.height > 0f) {
                            intrinsic.width / intrinsic.height
                        } else {
                            9f / 16f
                        }
                        val boxAspect = if (size.height > 0f) size.width / size.height else imageAspect
                        val fittedWidth: Float
                        val fittedHeight: Float
                        if (boxAspect < imageAspect) {
                            fittedWidth = size.width
                            fittedHeight = size.width / imageAspect
                        } else {
                            fittedHeight = size.height
                            fittedWidth = size.height * imageAspect
                        }
                        val left = (size.width - fittedWidth) * 0.5f
                        val top = (size.height - fittedHeight) * 0.5f
                        val rectSize = Size(fittedWidth, fittedHeight)

                        if (fittedHeight < size.height - 2f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.07f to Color.Black,
                                    0.93f to Color.Black,
                                    1f to Color.Transparent,
                                    startY = top,
                                    endY = top + fittedHeight
                                ),
                                topLeft = Offset(left, top),
                                size = rectSize,
                                blendMode = BlendMode.DstIn
                            )
                        }
                        if (fittedWidth < size.width - 2f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    0.07f to Color.Black,
                                    0.93f to Color.Black,
                                    1f to Color.Transparent,
                                    startX = left,
                                    endX = left + fittedWidth
                                ),
                                topLeft = Offset(left, top),
                                size = rectSize,
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
            )
        }
    }
}
