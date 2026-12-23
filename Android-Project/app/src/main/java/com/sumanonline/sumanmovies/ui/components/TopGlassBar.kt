package com.sumanonline.sumanmovies.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AmbientBarPalette(
    val leftColor: Color,
    val centerColor: Color,
    val rightColor: Color,
    val borderColor: Color,
    val iconTint: Color
)

private val DefaultAmbientPalette = AmbientBarPalette(
    leftColor = Color(0xDB161820),
    centerColor = Color(0xDB1D202B),
    rightColor = Color(0xDB242733),
    borderColor = Color.White.copy(alpha = 0.16f),
    iconTint = Color(0xFF38BDF8)
)

private fun relativeLuminance(color: Color): Float {
    return 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
}

private fun tuneAmbientColorForContrast(sampled: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(sampled.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    val boostedSat = if (sat > 0.08f) {
        (sat * 1.35f).coerceIn(0.32f, 0.88f)
    } else {
        sat
    }
    val clampedVal = value.coerceIn(0.24f, 0.52f)
    val tuned = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, boostedSat, clampedVal)))

    val lum = relativeLuminance(tuned)
    val finalColor = if (lum > 0.22f) {
        lerp(tuned, Color(0xFF101218), ((lum - 0.22f) / 0.5f).coerceIn(0.15f, 0.55f))
    } else {
        tuned
    }
    return finalColor.copy(alpha = 0.88f)
}

private fun extractVibrantColorForRegion(
    bitmap: Bitmap,
    startX: Int,
    endX: Int,
    startY: Int,
    endY: Int
): Color? {
    val binCount = 12
    val binWeights = FloatArray(binCount)
    val binR = FloatArray(binCount)
    val binG = FloatArray(binCount)
    val binB = FloatArray(binCount)
    val hsv = FloatArray(3)

    var fallbackR = 0f
    var fallbackG = 0f
    var fallbackB = 0f
    var fallbackCount = 0f

    for (y in startY until endY step 2) {
        for (x in startX until endX step 2) {
            val pixel = bitmap.getPixel(x, y)
            val a = (pixel ushr 24) and 0xFF
            if (a < 25) continue

            val r = ((pixel ushr 16) and 0xFF).toFloat()
            val g = ((pixel ushr 8) and 0xFF).toFloat()
            val b = (pixel and 0xFF).toFloat()

            fallbackR += r
            fallbackG += g
            fallbackB += b
            fallbackCount += 1f

            android.graphics.Color.colorToHSV(pixel, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (value < 0.08f) continue

            val satBoost = sat * sat * 6.0f + 0.08f
            val brightnessWeight = if (value in 0.16f..0.92f) 1.25f else 0.45f
            val weight = satBoost * brightnessWeight

            val bin = ((hue / 30f).toInt()).coerceIn(0, binCount - 1)
            binWeights[bin] += weight
            binR[bin] += r * weight
            binG[bin] += g * weight
            binB[bin] += b * weight
        }
    }

    var bestBin = -1
    var bestWeight = 0f
    for (i in 0 until binCount) {
        if (binWeights[i] > bestWeight) {
            bestWeight = binWeights[i]
            bestBin = i
        }
    }

    if (bestBin >= 0 && bestWeight > 0f) {
        return Color(
            red = (binR[bestBin] / bestWeight / 255f).coerceIn(0f, 1f),
            green = (binG[bestBin] / bestWeight / 255f).coerceIn(0f, 1f),
            blue = (binB[bestBin] / bestWeight / 255f).coerceIn(0f, 1f)
        )
    }

    if (fallbackCount > 0f) {
        return Color(
            red = (fallbackR / fallbackCount / 255f).coerceIn(0f, 1f),
            green = (fallbackG / fallbackCount / 255f).coerceIn(0f, 1f),
            blue = (fallbackB / fallbackCount / 255f).coerceIn(0f, 1f)
        )
    }

    return null
}

private fun extractTopRegionAmbientPalette(bitmap: Bitmap): AmbientBarPalette {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return DefaultAmbientPalette

    val sampleMaxY = (h * 0.55f).toInt().coerceIn(1, h)
    val leftEnd = (w * 0.45f).toInt().coerceIn(1, w)
    val centerStart = (w * 0.28f).toInt().coerceIn(0, w - 1)
    val centerEnd = (w * 0.72f).toInt().coerceIn(centerStart + 1, w)
    val rightStart = (w * 0.55f).toInt().coerceIn(0, w - 1)

    val rawLeft = extractVibrantColorForRegion(bitmap, 0, leftEnd, 0, sampleMaxY)
        ?: return DefaultAmbientPalette
    val rawCenter = extractVibrantColorForRegion(bitmap, centerStart, centerEnd, 0, sampleMaxY)
        ?: rawLeft
    val rawRight = extractVibrantColorForRegion(bitmap, rightStart, w, 0, sampleMaxY)
        ?: rawCenter

    val safeLeft = tuneAmbientColorForContrast(rawLeft)
    val safeCenter = tuneAmbientColorForContrast(rawCenter)
    val safeRight = tuneAmbientColorForContrast(rawRight)

    val hsvLeft = FloatArray(3)
    android.graphics.Color.colorToHSV(rawLeft.toArgb(), hsvLeft)
    val iconTint = if (hsvLeft[1] > 0.25f && hsvLeft[0] in 175f..235f) {
        Color.White
    } else {
        Color(0xFF38BDF8)
    }

    val safeBorder = lerp(Color.White, rawRight, 0.45f).copy(alpha = 0.28f)

    return AmbientBarPalette(
        leftColor = safeLeft,
        centerColor = safeCenter,
        rightColor = safeRight,
        borderColor = safeBorder,
        iconTint = iconTint
    )
}

@Composable
private fun rememberHeroAmbientPalette(imageUrl: String?): AmbientBarPalette {
    val context = LocalContext.current
    var palette by remember { mutableStateOf(DefaultAmbientPalette) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            palette = DefaultAmbientPalette
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(96, 54)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bmp = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) extractTopRegionAmbientPalette(bmp) else DefaultAmbientPalette
                } else {
                    DefaultAmbientPalette
                }
            } catch (_: Exception) {
                DefaultAmbientPalette
            }
        }
        palette = extracted
    }

    return palette
}

@Composable
fun TopGlassBar(
    selectedCategory: String,
    categories: List<String>,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {}
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topPadding = if (statusBarHeight > 0.dp) (statusBarHeight - 14.dp).coerceAtLeast(2.dp) else 4.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.65f),
                        Color.Black.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                )
            )
            .padding(start = 12.dp, end = 12.dp, top = topPadding, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SumanMovies",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                letterSpacing = 0.2.sp
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.12f)
                            )
                            .clickable { onSelectCategory(cat) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.85f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopMinimalBar(
    modifier: Modifier = Modifier,
    ambientImageUrl: String? = null,
    onSearchClick: () -> Unit = {}
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topPadding = if (statusBarHeight > 0.dp) (statusBarHeight - 6.dp).coerceAtLeast(4.dp) else 4.dp

    val amoled = com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack.current
    val ambientPalette = rememberHeroAmbientPalette(if (amoled) null else ambientImageUrl)
    val leftAmbient by animateColorAsState(
        targetValue = ambientPalette.leftColor,
        animationSpec = tween(durationMillis = 600),
        label = "ambientNavbarLeft"
    )
    val centerAmbient by animateColorAsState(
        targetValue = ambientPalette.centerColor,
        animationSpec = tween(durationMillis = 600),
        label = "ambientNavbarCenter"
    )
    val rightAmbient by animateColorAsState(
        targetValue = ambientPalette.rightColor,
        animationSpec = tween(durationMillis = 600),
        label = "ambientNavbarRight"
    )
    val borderAmbient by animateColorAsState(
        targetValue = ambientPalette.borderColor,
        animationSpec = tween(durationMillis = 600),
        label = "ambientNavbarBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = ambientPalette.iconTint,
        animationSpec = tween(durationMillis = 450),
        label = "ambientNavbarIconTint"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.48f),
                        leftAmbient.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )
            )
            .padding(start = 14.dp, end = 14.dp, top = topPadding, bottom = 10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, borderAmbient)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (amoled) listOf(Color.Black, Color.Black)
                                else listOf(leftAmbient, centerAmbient, rightAmbient)
                        )
                    )
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Theaters,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SumanMovies",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        letterSpacing = (-0.3).sp
                    )
                }

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
