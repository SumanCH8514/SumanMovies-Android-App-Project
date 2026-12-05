package com.sumanonline.sumanmovies.tv.ui.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class TvScreenTier {
    COMPACT_720P,
    STANDARD_1080P,
    ULTRA_4K
}

@Immutable
data class TvLayoutTokens(
    val tier: TvScreenTier,
    val overscanHorizontal: Dp,
    val overscanVertical: Dp,
    val railCollapsedWidth: Dp,
    val railExpandedWidth: Dp,
    val heroHeight: Dp,
    val heroHeightFraction: Float,
    val posterCardWidth: Dp,
    val posterCardHeight: Dp,
    val landscapeCardWidth: Dp,
    val landscapeCardHeight: Dp,
    val gridColumnsPortrait: Int,
    val gridColumnsLandscape: Int,
    val rowSpacing: Dp,
    val itemSpacing: Dp,
    val heroTitleSize: TextUnit,
    val sectionTitleSize: TextUnit,
    val bodyTextSize: TextUnit,
    val captionTextSize: TextUnit
)

val LocalTvLayoutTokens = staticCompositionLocalOf {
    buildTvLayoutTokens(widthDp = 960, heightDp = 540)
}

fun buildTvLayoutTokens(widthDp: Int, heightDp: Int): TvLayoutTokens {
    val tier = when {
        widthDp < 900 -> TvScreenTier.COMPACT_720P
        widthDp > 1400 -> TvScreenTier.ULTRA_4K
        else -> TvScreenTier.STANDARD_1080P
    }
    return when (tier) {
        TvScreenTier.COMPACT_720P -> TvLayoutTokens(
            tier = tier,
            overscanHorizontal = 32.dp,
            overscanVertical = 20.dp,
            railCollapsedWidth = 68.dp,
            railExpandedWidth = 212.dp,
            heroHeight = 350.dp,
            heroHeightFraction = 0.58f,
            posterCardWidth = 124.dp,
            posterCardHeight = 186.dp,
            landscapeCardWidth = 216.dp,
            landscapeCardHeight = 122.dp,
            gridColumnsPortrait = 4,
            gridColumnsLandscape = 3,
            rowSpacing = 22.dp,
            itemSpacing = 14.dp,
            heroTitleSize = 28.sp,
            sectionTitleSize = 18.sp,
            bodyTextSize = 13.sp,
            captionTextSize = 11.sp
        )

        TvScreenTier.STANDARD_1080P -> TvLayoutTokens(
            tier = tier,
            overscanHorizontal = 48.dp,
            overscanVertical = 27.dp,
            railCollapsedWidth = 76.dp,
            railExpandedWidth = 236.dp,
            heroHeight = 425.dp,
            heroHeightFraction = 0.62f,
            posterCardWidth = 144.dp,
            posterCardHeight = 216.dp,
            landscapeCardWidth = 256.dp,
            landscapeCardHeight = 144.dp,
            gridColumnsPortrait = 5,
            gridColumnsLandscape = 3,
            rowSpacing = 28.dp,
            itemSpacing = 18.dp,
            heroTitleSize = 36.sp,
            sectionTitleSize = 20.sp,
            bodyTextSize = 14.sp,
            captionTextSize = 12.sp
        )

        TvScreenTier.ULTRA_4K -> TvLayoutTokens(
            tier = tier,
            overscanHorizontal = 64.dp,
            overscanVertical = 36.dp,
            railCollapsedWidth = 88.dp,
            railExpandedWidth = 268.dp,
            heroHeight = 500.dp,
            heroHeightFraction = 0.62f,
            posterCardWidth = 172.dp,
            posterCardHeight = 258.dp,
            landscapeCardWidth = 304.dp,
            landscapeCardHeight = 171.dp,
            gridColumnsPortrait = 6,
            gridColumnsLandscape = 4,
            rowSpacing = 32.dp,
            itemSpacing = 22.dp,
            heroTitleSize = 42.sp,
            sectionTitleSize = 22.sp,
            bodyTextSize = 16.sp,
            captionTextSize = 13.sp
        )
    }
}

@Composable
fun ProvideTvLayoutTokens(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val tokens = remember(config.screenWidthDp, config.screenHeightDp) {
        buildTvLayoutTokens(config.screenWidthDp, config.screenHeightDp)
    }
    CompositionLocalProvider(LocalTvLayoutTokens provides tokens) {
        content()
    }
}
