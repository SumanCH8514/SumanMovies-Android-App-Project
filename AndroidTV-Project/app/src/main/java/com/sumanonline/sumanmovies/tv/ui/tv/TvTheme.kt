package com.sumanonline.sumanmovies.tv.ui.tv

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val TvBgDark = Color(0xFF0A0B0F)
val TvSurfaceDark = Color(0xFF13161E)
val TvSurfaceElevated = Color(0xFF1C202B)
val TvBorderSubtle = Color(0xFF282D3B)
val TvTextPrimary = Color(0xFFF5F7FA)
val TvTextSecondary = Color(0xFFB5BCCB)
val TvTextMuted = Color(0xFF7D8597)
val TvAccentGold = Color(0xFFF5A623)
val TvAccentCrimson = Color(0xFFE50914)
val TvAccentCyan = Color(0xFF22D3EE)
val TvAccentEmerald = Color(0xFF10B981)
val TvSuccess = Color(0xFF22C55E)
val TvWarning = Color(0xFFF59E0B)
val TvError = Color(0xFFEF4444)

data class TvAppAccent(
    val id: String,
    val label: String,
    val color: Color
)

val TvAvailableAccents = listOf(
    TvAppAccent("gold", "Amber Gold", TvAccentGold),
    TvAppAccent("crimson", "Cinema Red", TvAccentCrimson),
    TvAppAccent("cyan", "Electric Cyan", TvAccentCyan),
    TvAppAccent("emerald", "Emerald", TvAccentEmerald)
)

fun resolveTvAccent(id: String?): TvAppAccent {
    return TvAvailableAccents.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TvAvailableAccents.first()
}

val LocalTvAccent = staticCompositionLocalOf { TvAvailableAccents.first() }

@Composable
fun SumanMoviesTvTheme(
    accentId: String = "gold",
    content: @Composable () -> Unit
) {
    val accent = resolveTvAccent(accentId)
    val colorScheme = darkColorScheme(
        primary = accent.color,
        onPrimary = Color.Black,
        secondary = TvSurfaceElevated,
        onSecondary = TvTextPrimary,
        background = TvBgDark,
        onBackground = TvTextPrimary,
        surface = TvSurfaceDark,
        onSurface = TvTextPrimary,
        surfaceVariant = TvSurfaceElevated,
        onSurfaceVariant = TvTextSecondary,
        error = TvError,
        onError = Color.White
    )

    CompositionLocalProvider(LocalTvAccent provides accent) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
