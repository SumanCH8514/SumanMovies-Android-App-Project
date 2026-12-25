package com.sumanonline.sumanmovies.ui.theme

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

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

// Keep the original image sharp outside the header and never blur text or controls.
@Composable
internal fun BoxScope.GlassHeader(model: Any?) {
    if (!LocalBlurGlassEnabled.current || model == null) return
    val strip = Modifier.matchParentSize().drawWithContent {
        clipRect(bottom = size.height * .23f) { this@drawWithContent.drawContent() }
    }
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        AsyncImage(model, null, strip.blur(14.dp), contentScale = ContentScale.Crop)
    }
    Spacer(strip.background(Brush.verticalGradient(
        0f to Color.Black.copy(alpha = .30f),
        .23f to Color.White.copy(alpha = .08f),
        .231f to Color.Transparent
    )))
}
