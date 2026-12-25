package com.sumanonline.sumanmovies.ui.screens.settings

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.theme.*
import kotlin.math.roundToInt

private val CleanupAction.title: String
    get() = when (this) {
        CleanupAction.CACHE -> "Clear image & network cache"
        CleanupAction.SEARCH -> "Clear search history"
        CleanupAction.WATCH -> "Clear watch history"
    }

private val CleanupAction.icon
    get() = when (this) {
        CleanupAction.CACHE -> Icons.Default.Storage
        CleanupAction.SEARCH -> Icons.Default.Search
        CleanupAction.WATCH -> Icons.Default.History
    }

@Composable
internal fun CacheHistorySection(state: SettingsUiState, onClear: (CleanupAction) -> Unit) {
    var pending by rememberSaveable { mutableStateOf<CleanupAction?>(null) }
    val dark = LocalThemeIsDark.current
    val danger = if (dark) Color(0xFFFF8989) else Color(0xFFB42330)
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (dark) CardElevated else MaterialTheme.colorScheme.surface)
            .border(1.dp, BorderDark, shape)
    ) {
        CleanupAction.entries.forEachIndexed { index, action ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = 64.dp), color = BorderDark)
            CleanupRow(
                action = action,
                subtitle = when (action) {
                    CleanupAction.CACHE -> "Temporary files · ${state.cacheSize}"
                    CleanupAction.SEARCH -> "Remove all saved searches"
                    CleanupAction.WATCH -> "Erase watch records and playback progress"
                },
                phase = state.cleanup?.takeIf { it.action == action }?.phase,
                enabled = state.cleanup?.phase != CleanupPhase.RUNNING && pending == null,
                danger = danger,
                onClick = {
                    if (action == CleanupAction.CACHE) onClear(action) else pending = action
                }
            )
        }
    }

    pending?.let { action ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = if (dark) CardElevated else MaterialTheme.colorScheme.surface,
            icon = { Icon(action.icon, null, tint = danger) },
            title = { Text("${action.title}?", color = TextPrimary) },
            text = {
                Text(
                    if (action == CleanupAction.SEARCH)
                        "This removes all saved searches. You can’t undo this action."
                    else "This removes your entire watch history, including saved playback progress. You can’t undo this action.",
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(appText(R.string.action_cancel), color = TextPrimary) }
            },
            confirmButton = {
                Button(
                    onClick = { pending = null; onClear(action) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = danger,
                        contentColor = if (dark) Color.Black else Color.White
                    )
                ) { Text(if (action == CleanupAction.SEARCH) "Clear searches" else "Clear history") }
            }
        )
    }
}

@Composable
private fun CleanupRow(
    action: CleanupAction,
    subtitle: String,
    phase: CleanupPhase?,
    enabled: Boolean,
    danger: Color,
    onClick: () -> Unit
) {
    val dark = LocalThemeIsDark.current
    val teal = if (dark) Color(0xFF50DFC0) else Color(0xFF006B58)
    val tint = when {
        phase == CleanupPhase.DONE -> teal
        phase == CleanupPhase.FAILED -> danger
        action == CleanupAction.CACHE -> if (dark) Color(0xFF94BFFF) else Color(0xFF2359AB)
        else -> danger
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val speed = LocalAnimationSpeedScale.current.coerceAtLeast(0f)
    val scale by animateFloatAsState(
        if (pressed && speed > 0f) 0.95f else 1f,
        tween((120 * speed).roundToInt(), easing = LinearOutSlowInEasing),
        label = "Cleanup icon press"
    )
    val message = when (phase) {
        CleanupPhase.RUNNING -> "Clearing…"
        CleanupPhase.DONE -> when (action) {
            CleanupAction.CACHE -> "Cache cleared"
            CleanupAction.SEARCH -> "Search history cleared"
            CleanupAction.WATCH -> "Watch history cleared"
        }
        CleanupPhase.FAILED -> "Couldn’t clear everything. Tap to retry."
        null -> subtitle
    }
    Row(
        Modifier.fillMaxWidth()
            .clickable(
                interactionSource = interaction, indication = LocalIndication.current,
                enabled = enabled, role = Role.Button, onClick = onClick
            )
            .animateContentSize(tween((180 * speed).roundToInt(), easing = LinearOutSlowInEasing))
            .heightIn(min = 80.dp)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                .background(tint.copy(alpha = if (dark) 0.14f else 0.09f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(action.icon, null, Modifier.size(21.dp), tint = tint)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(action.title, color = TextPrimary, fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp, lineHeight = 20.sp)
            Text(message, color = when (phase) {
                CleanupPhase.DONE, CleanupPhase.FAILED -> tint
                else -> TextSecondary
            }, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Spacer(Modifier.width(8.dp))
        Crossfade(
            targetState = phase,
            modifier = Modifier.size(22.dp),
            animationSpec = tween((180 * speed).roundToInt(), easing = LinearOutSlowInEasing),
            label = "Cleanup status"
        ) { status ->
            when (status) {
                CleanupPhase.RUNNING -> if (speed == 0f) {
                    Icon(Icons.Default.HourglassEmpty, null, tint = tint)
                } else CircularProgressIndicator(
                    modifier = Modifier.size(20.dp), color = tint, strokeWidth = 2.dp
                )
                CleanupPhase.DONE -> Icon(Icons.Default.CheckCircle, null, tint = teal)
                CleanupPhase.FAILED -> Icon(Icons.Default.Refresh, null, tint = danger)
                null -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSecondary)
            }
        }
    }
}
