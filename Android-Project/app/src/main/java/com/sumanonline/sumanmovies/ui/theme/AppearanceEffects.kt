package com.sumanonline.sumanmovies.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
internal fun Modifier.posterDepth(shape: Shape): Modifier {
    if (!LocalCard3DDepth.current) return this
    val accent = LocalAppAccent.current.adaptive
    return shadow(10.dp, shape, ambientColor = accent.copy(alpha = .45f),
        spotColor = accent.copy(alpha = .55f)).drawWithCache {
        val sheen = Brush.linearGradient(
            0f to Color.White.copy(alpha = .22f),
            .38f to Color.Transparent,
            .85f to Color.Transparent,
            1f to accent.copy(alpha = .12f)
        )
        onDrawWithContent {
            drawContent()
            drawRect(sheen)
        }
    }
}

@Composable
internal fun Modifier.glassSurface(base: Color): Modifier {
    if (!LocalBlurGlassEnabled.current) return background(base)
    val accent = LocalAppAccent.current.adaptive
    return background(base.copy(alpha = .82f)).background(Brush.linearGradient(listOf(
        Color.White.copy(alpha = .15f), accent.copy(alpha = .11f), Color.Transparent
    )))
}

@Composable
internal fun BoxScope.GlassHeader(model: Any?) {
    if (!LocalBlurGlassEnabled.current || model == null) return
    val mask = Brush.verticalGradient(
        0.0f to Color.Black,
        0.12f to Color.Black.copy(alpha = 0.72f),
        0.24f to Color.Black.copy(alpha = 0.28f),
        0.36f to Color.Transparent
    )
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = mask, blendMode = BlendMode.DstIn)
                }
                .blur(radius = 18.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        )
    }
    Spacer(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.42f),
                    0.16f to Color.Black.copy(alpha = 0.16f),
                    0.36f to Color.Transparent
                )
            )
    )
}
