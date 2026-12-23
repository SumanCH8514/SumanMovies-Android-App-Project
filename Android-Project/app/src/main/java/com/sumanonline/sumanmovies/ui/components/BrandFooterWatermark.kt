package com.sumanonline.sumanmovies.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark

@Composable
fun BrandFooterWatermark(
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeIsDark.current
    val accent = LocalAppAccent.current
    val headlineColor = if (isDark) Color(0xFF4B5160) else Color(0xFF94A3B8)
    val sublineColor = if (isDark) Color(0xFF404654) else Color(0xFF94A3B8)
    val heartColor = when {
        accent == AppAccent.MONO && isDark -> Color(0xFFEC4899)
        accent == AppAccent.MONO -> Color(0xFFDB2777)
        else -> accent.color
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "ALWAYS",
            color = headlineColor,
            fontSize = 36.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 36.sp,
            letterSpacing = (-0.8).sp,
            maxLines = 1
        )
        Text(
            text = "WORTH WATCHING",
            color = headlineColor,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 36.sp,
            letterSpacing = (-0.8).sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "CRAFTED WITH",
                color = sublineColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = heartColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "SUMANONLINE",
                color = sublineColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                maxLines = 1
            )
        }
    }
}
