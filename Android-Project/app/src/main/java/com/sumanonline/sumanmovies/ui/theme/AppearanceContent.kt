package com.sumanonline.sumanmovies.ui.theme

import android.content.res.Configuration
import android.content.res.Resources
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.sumanonline.sumanmovies.SumanMoviesApp
import java.util.Locale

internal val LocalSystemMotionEnabled = staticCompositionLocalOf { true }
private val LocalAppResources = staticCompositionLocalOf<Resources?> { null }

@Composable
internal fun appText(@androidx.annotation.StringRes id: Int): String =
    LocalAppResources.current?.getString(id) ?: androidx.compose.ui.res.stringResource(id)

@OptIn(ExperimentalComposeUiApi::class)
internal fun ComponentActivity.setAppearanceContent(content: @Composable () -> Unit) {
    val prefs = (application as SumanMoviesApp).preferencesManager
    val key = Settings.Global.ANIMATOR_DURATION_SCALE
    fun systemScale() = Settings.Global.getFloat(contentResolver, key, 1f).coerceAtLeast(0f)
    val motion = object : MotionDurationScale {
        var system by mutableFloatStateOf(systemScale())
        var user by mutableFloatStateOf(prefs.animationSpeed.value.scale)
        override val scaleFactor get() = system * user
    }
    // Supply the scale before composition so transitions and effects share one motion clock.
    val parent = window.decorView.createLifecycleAwareWindowRecomposer(motion, lifecycle)
    setContent(parent = parent) {
        DisposableEffect(Unit) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) { motion.system = systemScale() }
            }
            contentResolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
            motion.system = systemScale()
            onDispose { contentResolver.unregisterContentObserver(observer) }
        }
        val speed by prefs.animationSpeed.collectAsState()
        SideEffect { motion.user = speed.scale }
        val language by prefs.selectedLanguage.collectAsState()
        val config = LocalConfiguration.current
        val localized = remember(config, language) {
            if (language == "system") resources
            else createConfigurationContext(Configuration(config).apply {
                setLocale(Locale.forLanguageTag(language))
            }).resources
        }
        CompositionLocalProvider(
            LocalSystemMotionEnabled provides (motion.system > 0f),
            LocalAppResources provides localized,
            content = content
        )
    }
}
