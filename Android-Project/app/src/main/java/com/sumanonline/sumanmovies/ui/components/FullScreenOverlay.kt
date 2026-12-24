package com.sumanonline.sumanmovies.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun FullScreenOverlay(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val parentComposition = rememberCompositionContext()
    val currentContent = rememberUpdatedState(content)
    val dark = LocalThemeIsDark.current

    BackHandler(enabled = true, onBack = onDismiss)

    DisposableEffect(context, dark) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = !dark
        controller?.isAppearanceLightNavigationBars = !dark
        onDispose {
            if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
            if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    DisposableEffect(currentView, parentComposition) {
        val decorView = context.findActivity()?.window?.decorView as? ViewGroup
            ?: (currentView.rootView as? ViewGroup)
            ?: return@DisposableEffect onDispose {}

        val composeView = ComposeView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            setParentCompositionContext(parentComposition)
            setContent {
                currentContent.value()
            }
        }

        decorView.addView(composeView)
        composeView.requestFocus()

        onDispose {
            composeView.disposeComposition()
            decorView.removeView(composeView)
        }
    }
}
