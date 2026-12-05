package com.sumanonline.sumanmovies.tv.ui.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProvideTvBringIntoViewSpec(content: @Composable () -> Unit) {
    val tvBringIntoViewSpec = remember {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                if (containerSize <= 0f || size <= 0f) return 0f
                if (size >= containerSize) {
                    return when {
                        offset <= 0f && offset + size >= containerSize -> 0f
                        offset > 0f -> offset
                        else -> (offset + size) - containerSize
                    }
                }
                val margin = (containerSize * 0.04f).coerceIn(16f, 48f)
                return when {
                    offset >= margin && offset + size <= containerSize - margin -> 0f
                    offset < margin -> offset - margin
                    else -> (offset + size) - (containerSize - margin)
                }
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides tvBringIntoViewSpec) {
        content()
    }
}

@Composable
fun Modifier.tvFocusableSurface(
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.045f,
    unfocusedBorderColor: Color = TvBorderSubtle,
    focusedBorderColor: Color = LocalTvAccent.current.color,
    unfocusedBackgroundColor: Color = TvSurfaceDark,
    focusedBackgroundColor: Color = TvSurfaceElevated,
    borderWidth: Dp = 2.5.dp,
    onFocused: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused?.invoke()
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (active) focusedScale else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "tvCardScale"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(if (active) focusedBackgroundColor else unfocusedBackgroundColor)
        .border(
            BorderStroke(
                width = if (active) borderWidth else 1.dp,
                color = if (active) focusedBorderColor else unfocusedBorderColor
            ),
            shape = shape
        )
        .hoverable(interactionSource = interactionSource)
        .focusable(interactionSource = interactionSource)
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp &&
                (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
            ) {
                onClick()
                true
            } else {
                false
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

@Composable
fun Modifier.tvScrollToTopOnFocus(
    listState: LazyListState,
    enabled: Boolean = true
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    var hasTopFocus by remember { mutableStateOf(false) }

    LaunchedEffect(hasTopFocus, enabled) {
        if (enabled && hasTopFocus) {
            yield()
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                try {
                    listState.animateScrollToItem(0)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    return this
        .onFocusChanged { hasTopFocus = it.hasFocus }
        .onPreviewKeyEvent { event ->
            if (enabled &&
                event.type == KeyEventType.KeyDown &&
                event.key == Key.DirectionUp &&
                (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
            ) {
                coroutineScope.launch {
                    try {
                        listState.animateScrollToItem(0)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
                true
            } else {
                false
            }
        }
}

@Composable
fun Modifier.tvScrollToTopOnFocus(
    gridState: LazyGridState,
    enabled: Boolean = true
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    var hasTopFocus by remember { mutableStateOf(false) }

    LaunchedEffect(hasTopFocus, enabled) {
        if (enabled && hasTopFocus) {
            yield()
            if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
                try {
                    gridState.animateScrollToItem(0)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    return this
        .onFocusChanged { hasTopFocus = it.hasFocus }
        .onPreviewKeyEvent { event ->
            if (enabled &&
                event.type == KeyEventType.KeyDown &&
                event.key == Key.DirectionUp &&
                (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0)
            ) {
                coroutineScope.launch {
                    try {
                        gridState.animateScrollToItem(0)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
                true
            } else {
                false
            }
        }
}
