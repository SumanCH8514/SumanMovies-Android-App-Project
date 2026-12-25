package com.sumanonline.sumanmovies.ui.components

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.glassSurface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.navigation.Screen
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalBlurGlassEnabled
import com.sumanonline.sumanmovies.ui.theme.LocalBottomBarStyle
import com.sumanonline.sumanmovies.ui.theme.LocalShowLabels
import kotlin.math.roundToInt

sealed class NavTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelRes: Int
) {
    object Home : NavTab(Screen.Home.route, Icons.Filled.Home, Icons.Outlined.Home, R.string.ui_home)
    object Providers : NavTab(Screen.StreamingProviders.route, Icons.Filled.GridView, Icons.Outlined.GridView, R.string.ui_provider)
    object Activity : NavTab(Screen.Activity.route, Icons.Filled.History, Icons.Outlined.History, R.string.ui_activity)
    object Library : NavTab(Screen.Library.route, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, R.string.ui_library)
    object Profile : NavTab(Screen.Profile.route, Icons.Filled.Person, Icons.Outlined.PersonOutline, R.string.ui_profile)
}

internal val bottomTabs = listOf(
    NavTab.Home,
    NavTab.Providers,
    NavTab.Activity,
    NavTab.Library,
    NavTab.Profile
)

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    downloadsCount: Int = 0
) {
    val tabs = bottomTabs
    val accent = LocalAppAccent.current.adaptive
    val barStyle = LocalBottomBarStyle.current
    val showGlow = barStyle.hasGlow
    val showLabels = LocalShowLabels.current
    val speedScale = LocalAnimationSpeedScale.current
    val animMs = (180 * speedScale).roundToInt().coerceAtLeast(0)
    val topBorderColor = if (showGlow) accent.copy(alpha = 0.45f) else BorderDark
    val surfaceColor = MaterialTheme.colorScheme.surface

    val containerModifier = if (barStyle.isFloating) {
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(
                elevation = if (showGlow) 14.dp else 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = if (showGlow) accent else Color.Black,
                spotColor = if (showGlow) accent else Color.Black
            )
            .clip(RoundedCornerShape(28.dp))
            .glassSurface(surfaceColor)
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        if (showGlow) {
                            listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0.65f), accent.copy(alpha = 0.35f))
                        } else {
                            listOf(BorderDark, BorderDark.copy(alpha = 0.6f), BorderDark)
                        }
                    )
                ),
                RoundedCornerShape(28.dp)
            )
            .height(if (showLabels) 62.dp else 54.dp)
    } else {
        modifier
            .fillMaxWidth()
            .glassSurface(surfaceColor)
            .drawBehind {
                if (showGlow) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
                }
                drawLine(
                    color = topBorderColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = if (showGlow) 2f else 1f
                )
            }
            .navigationBarsPadding()
            .height(if (showLabels) 62.dp else 56.dp)
    }

    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }
    val indicatorIndex = animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = tween((220 * speedScale).roundToInt()),
        label = "bottomTabIndicator"
    )
    val rowWidth = remember { mutableIntStateOf(0) }
    val indicatorColor = accent.copy(alpha = if (showGlow) 0.15f else 0.10f)

    Box(modifier = containerModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .selectableGroup()
                .onSizeChanged { rowWidth.intValue = it.width },
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val label = appText(tab.labelRes)
                val isSelected = currentRoute == tab.route
                val interactionSource = remember { MutableInteractionSource() }

                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = animMs),
                    label = "navIconTint"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 1.0f,
                    animationSpec = tween(durationMillis = animMs),
                    label = "navIconScale"
                )
                val dotAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(durationMillis = animMs),
                    label = "navDotAlpha"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                onNavigate(tab.route)
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 50.dp, height = 32.dp)
                            .drawBehind {
                                if (isSelected) {
                                    // Draw relative to the icon so label and badge sizes never shift the pill.
                                    val step = rowWidth.intValue.toFloat() / tabs.size
                                    val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
                                    val x = (indicatorIndex.value - selectedIndex) * step * direction
                                    drawRoundRect(
                                        color = indicatorColor,
                                        topLeft = Offset(x, 0f),
                                        size = size,
                                        cornerRadius = CornerRadius(size.height / 2)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (tab == NavTab.Library && downloadsCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = accent,
                                        contentColor = accent.contrastInk
                                    ) {
                                        Text(
                                            text = if (downloadsCount > 99) "99+" else downloadsCount.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .scale(iconScale)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(24.dp)
                                    .scale(iconScale)
                            )
                        }
                    }
                    if (showLabels) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = iconTint,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .alpha(dotAlpha)
                                .background(accent)
                        )
                    }
                }
            }
        }
    }
}
