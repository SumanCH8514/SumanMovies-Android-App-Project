package com.sumanonline.sumanmovies.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.sumanonline.sumanmovies.ui.theme.*

@Composable
internal fun LibraryMenu(
    onDelete: () -> Unit,
    deleteLabel: String = "Delete",
    actions: (@Composable (close: () -> Unit) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val dark = LocalThemeIsDark.current
    val outline = if (dark) Color(0xFF50515B) else BorderDark
    val surface = if (dark) amoledSurface(Color(0xFF19191E)) else CardDark
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            val highlight = if (dark) Color(0xFF26262C) else CardElevated
            Icon(Icons.Default.MoreVert, "More options",
                Modifier.size(32.dp).background(if (expanded) highlight else Color.Transparent, CircleShape)
                    .padding(5.dp), tint = TextPrimary)
        }
        if (expanded) {
            val dismiss = { expanded = false }
            val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
            val position = remember(margin) { LibraryMenuPosition(margin) }
            Popup(position, onDismissRequest = dismiss, properties = PopupProperties(focusable = true)) {
                val config = LocalConfiguration.current
                val above = position.above
                Column(
                    Modifier
                        .widthIn(min = 136.dp, max = (config.screenWidthDp - 16).coerceIn(136, 300).dp)
                        .width(IntrinsicSize.Max)
                        .heightIn(max = (config.screenHeightDp - 56).coerceAtLeast(64).dp)
                        .drawWithCache {
                            val tip = 6.dp.toPx()
                            val r = 10.dp.toPx()
                            val edge = 0.5.dp.toPx()
                            val top = if (above) edge else tip + edge
                            val bottom = size.height - if (above) tip + edge else edge
                            val right = size.width - edge
                            val x = position.pointerX.toFloat().coerceIn(r + tip, (right - r - tip).coerceAtLeast(r + tip))
                            // One continuous outline keeps the pointer flush with the rounded panel.
                            val path = Path().apply {
                                moveTo(edge + r, top)
                                if (!above) {
                                    lineTo(x - tip, top)
                                    lineTo(x, edge)
                                    lineTo(x + tip, top)
                                }
                                lineTo(right - r, top)
                                quadraticBezierTo(right, top, right, top + r)
                                lineTo(right, bottom - r)
                                quadraticBezierTo(right, bottom, right - r, bottom)
                                if (above) {
                                    lineTo(x + tip, bottom)
                                    lineTo(x, bottom + tip)
                                    lineTo(x - tip, bottom)
                                }
                                lineTo(edge + r, bottom)
                                quadraticBezierTo(edge, bottom, edge, bottom - r)
                                lineTo(edge, top + r)
                                quadraticBezierTo(edge, top, edge + r, top)
                                close()
                            }
                            val stroke = Stroke(1.dp.toPx())
                            onDrawBehind {
                                drawPath(path, surface)
                                drawPath(path, outline, style = stroke)
                            }
                        }
                        .padding(top = if (above) 2.dp else 8.dp, bottom = if (above) 8.dp else 2.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (actions != null) {
                        actions(dismiss)
                        HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = outline)
                    }
                    LibraryAction(deleteLabel, Icons.Outlined.Delete, if (dark) libraryRed else MaterialTheme.colorScheme.error) {
                        dismiss()
                        onDelete()
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryAction(label: String, icon: ImageVector, color: Color = TextPrimary, click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = click)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Text(label, color = color, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    }
}

private class LibraryMenuPosition(private val margin: Int) : PopupPositionProvider {
    var above by mutableStateOf(false)
        private set
    var pointerX by mutableIntStateOf(0)
        private set

    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(0)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(0)
        val end = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width
            else anchorBounds.left
        val left = end.coerceIn(minOf(margin, maxX), maxX)
        pointerX = anchorBounds.center.x - left
        // Anchor to the visible 32dp circle within the 48dp touch target.
        val below = anchorBounds.bottom - margin
        above = below > maxY && anchorBounds.center.y > windowSize.height / 2
        val y = if (above) anchorBounds.top + margin - popupContentSize.height else below
        return IntOffset(left, y.coerceIn(minOf(margin, maxY), maxY))
    }
}
