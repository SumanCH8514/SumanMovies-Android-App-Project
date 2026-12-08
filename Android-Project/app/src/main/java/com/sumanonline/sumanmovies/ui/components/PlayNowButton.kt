package com.sumanonline.sumanmovies.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class PlayNowStyle {
    HERO_BANNER,
    DETAILS_PRIMARY
}

@Composable
fun PlayNowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PlayNowStyle = PlayNowStyle.HERO_BANNER,
    isLoading: Boolean = false,
    loadingText: String = "Loading Stream...",
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteractive = enabled && !isLoading

    val scale by animateFloatAsState(
        targetValue = if (isPressed && isInteractive) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "play_now_scale"
    )

    val cornerRadius = if (style == PlayNowStyle.HERO_BANNER) 22.dp else 25.dp
    val shape = RoundedCornerShape(cornerRadius)
    val buttonHeight = if (style == PlayNowStyle.HERO_BANNER) 44.dp else 50.dp
    val contentPadding = if (style == PlayNowStyle.HERO_BANNER) {
        PaddingValues(horizontal = 20.dp)
    } else {
        PaddingValues(horizontal = 24.dp)
    }

    val gradientColors = if (style == PlayNowStyle.HERO_BANNER) {
        listOf(
            Color(0xFFFF2A55),
            Color(0xFFFF5E3A)
        )
    } else {
        listOf(
            Color(0xFF2563EB),
            Color(0xFF4F46E5),
            Color(0xFF6D28D9)
        )
    }

    val glowColor = if (style == PlayNowStyle.HERO_BANNER) {
        Color(0xFFFF3B47)
    } else {
        Color(0xFF4F46E5)
    }

    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.06f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.65f
            }
            .height(buttonHeight)
            .shadow(
                elevation = if (style == PlayNowStyle.HERO_BANNER) 10.dp else 12.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = glowColor.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(colors = gradientColors),
                shape = shape
            )
            .border(
                border = BorderStroke(1.dp, borderBrush),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                enabled = isInteractive,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(if (style == PlayNowStyle.HERO_BANNER) 17.dp else 20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = loadingText,
                    color = Color.White,
                    fontSize = if (style == PlayNowStyle.HERO_BANNER) 14.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(if (style == PlayNowStyle.HERO_BANNER) 19.dp else 22.dp)
                )
                Spacer(modifier = Modifier.width(if (style == PlayNowStyle.HERO_BANNER) 6.dp else 8.dp))
                Text(
                    text = "Play Now",
                    color = Color.White,
                    fontSize = if (style == PlayNowStyle.HERO_BANNER) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (style == PlayNowStyle.HERO_BANNER) 0.2.sp else 0.3.sp
                )
            }
        }
    }
}
