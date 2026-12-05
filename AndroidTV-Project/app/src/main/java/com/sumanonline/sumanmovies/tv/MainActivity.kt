package com.sumanonline.sumanmovies.tv

import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.sumanonline.sumanmovies.tv.ui.navigation.TvNavigation
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.SumanMoviesTvTheme
import com.sumanonline.sumanmovies.tv.ui.tv.TvVoiceSearchManager

class MainActivity : ComponentActivity() {

    private lateinit var voiceSearchManager: TvVoiceSearchManager
    private var pendingSearchRequest by mutableStateOf<Pair<Boolean, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val app = SumanMoviesTvApp.get(this)
        voiceSearchManager = TvVoiceSearchManager(this)
        handleIntent(intent)

        setContent {
            val selectedAccent by app.preferencesManager.selectedAccent.collectAsState()
            val accentId = when (selectedAccent.name) {
                "CRIMSON_RED" -> "crimson"
                "ELECTRIC_CYAN" -> "cyan"
                "EMERALD_MINT" -> "emerald"
                else -> "gold"
            }

            SumanMoviesTvTheme(accentId = accentId) {
                ProvideTvLayoutTokens {
                    TvNavigation(
                        app = app,
                        voiceSearchManager = voiceSearchManager,
                        externalSearchRequest = pendingSearchRequest,
                        onExternalSearchConsumed = { pendingSearchRequest = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_SEARCH,
                KeyEvent.KEYCODE_VOICE_ASSIST -> {
                    pendingSearchRequest = true to ""
                    return true
                }

                KeyEvent.KEYCODE_SLASH -> {
                    pendingSearchRequest = false to ""
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEARCH) {
            val query = intent.getStringExtra(SearchManager.QUERY).orEmpty().trim()
            pendingSearchRequest = false to query
            return
        }
        val data = intent.data ?: return
        if (data.scheme == "sumanmovies" && data.host == "search") {
            val query = data.getQueryParameter("q").orEmpty().trim()
            pendingSearchRequest = false to query
        }
    }
}
