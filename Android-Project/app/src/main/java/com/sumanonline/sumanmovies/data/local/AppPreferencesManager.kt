package com.sumanonline.sumanmovies.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Environment
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.ui.screens.customization.AnimationSpeed
import com.sumanonline.sumanmovies.ui.screens.customization.AppearanceMode
import com.sumanonline.sumanmovies.ui.screens.customization.BottomBarStyle
import com.sumanonline.sumanmovies.ui.screens.customization.HomeTabsStyle
import com.sumanonline.sumanmovies.ui.screens.customization.PlayerUiStyle
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

class AppPreferencesManager(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sumanmovies_app_prefs", Context.MODE_PRIVATE)

    private val _userName = MutableStateFlow(
        sanitizeStoredUserName(prefs.getString(KEY_USER_NAME, "") ?: "")
    )
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _appearanceMode = MutableStateFlow(
        try {
            AppearanceMode.valueOf(
                prefs.getString(KEY_APPEARANCE_MODE, AppearanceMode.DARK.name) ?: AppearanceMode.DARK.name
            )
        } catch (_: Exception) {
            AppearanceMode.DARK
        }
    )
    val appearanceMode: StateFlow<AppearanceMode> = _appearanceMode.asStateFlow()

    private val _selectedAccent = MutableStateFlow(
        try {
            AppAccent.valueOf(
                prefs.getString(KEY_SELECTED_ACCENT, AppAccent.SUNSET_GOLD.name) ?: AppAccent.SUNSET_GOLD.name
            )
        } catch (_: Exception) {
            AppAccent.SUNSET_GOLD
        }
    )
    val selectedAccent: StateFlow<AppAccent> = _selectedAccent.asStateFlow()

    private val _homeTabsStyle = MutableStateFlow(
        try {
            HomeTabsStyle.valueOf(
                prefs.getString(KEY_HOME_TABS_STYLE, HomeTabsStyle.SEGMENTED.name) ?: HomeTabsStyle.SEGMENTED.name
            )
        } catch (_: Exception) {
            HomeTabsStyle.SEGMENTED
        }
    )
    val homeTabsStyle: StateFlow<HomeTabsStyle> = _homeTabsStyle.asStateFlow()

    private val _playerUiStyle = MutableStateFlow(
        try {
            PlayerUiStyle.valueOf(
                prefs.getString(KEY_PLAYER_UI_STYLE, PlayerUiStyle.MODERN.name) ?: PlayerUiStyle.MODERN.name
            )
        } catch (_: Exception) {
            PlayerUiStyle.MODERN
        }
    )
    val playerUiStyle: StateFlow<PlayerUiStyle> = _playerUiStyle.asStateFlow()

    private val _applyPaletteToPlayer = MutableStateFlow(
        prefs.getBoolean(KEY_APPLY_PALETTE_TO_PLAYER, true)
    )
    val applyPaletteToPlayer: StateFlow<Boolean> = _applyPaletteToPlayer.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(
        prefs.getString(KEY_SELECTED_LANGUAGE, "en-US")?.takeIf { it in appLanguages } ?: "en-US"
    )
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _autoPlayNextEpisode = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true)
    )
    val autoPlayNextEpisode: StateFlow<Boolean> = _autoPlayNextEpisode.asStateFlow()

    private val _autoSkipIntro = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_SKIP_INTRO, false)
    )
    val autoSkipIntro: StateFlow<Boolean> = _autoSkipIntro.asStateFlow()

    private val _autoSkipCredits = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_SKIP_CREDITS, false)
    )
    val autoSkipCredits: StateFlow<Boolean> = _autoSkipCredits.asStateFlow()

    private val _showPlayerBackdrop = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_PLAYER_BACKDROP, true)
    )
    val showPlayerBackdrop: StateFlow<Boolean> = _showPlayerBackdrop.asStateFlow()

    private val _explicitContentExpiresAt = MutableStateFlow(
        prefs.getLong(KEY_EXPLICIT_CONTENT_EXPIRES_AT, 0L)
    )
    val explicitContentExpiresAt: StateFlow<Long> = _explicitContentExpiresAt.asStateFlow()

    private val _explicitContentEnabled = MutableStateFlow(
        run {
            val savedEnabled = prefs.getBoolean(KEY_EXPLICIT_CONTENT_ENABLED, false)
            val savedExpires = prefs.getLong(KEY_EXPLICIT_CONTENT_EXPIRES_AT, 0L)
            if (savedEnabled && savedExpires > System.currentTimeMillis()) {
                true
            } else {
                if (savedEnabled) {
                    prefs.edit()
                        .putBoolean(KEY_EXPLICIT_CONTENT_ENABLED, false)
                        .putLong(KEY_EXPLICIT_CONTENT_EXPIRES_AT, 0L)
                        .apply()
                    _explicitContentExpiresAt.value = 0L
                }
                false
            }
        }
    )
    val explicitContentEnabled: StateFlow<Boolean> = _explicitContentEnabled.asStateFlow()

    private val _preferredSubtitleLanguage = MutableStateFlow(
        prefs.getString(KEY_PREFERRED_SUBTITLE_LANG, "English") ?: "English"
    )
    val preferredSubtitleLanguage: StateFlow<String> = _preferredSubtitleLanguage.asStateFlow()

    private val _preferredAudioLanguage = MutableStateFlow(
        prefs.getString(KEY_PREFERRED_AUDIO_LANG, "English") ?: "English"
    )
    val preferredAudioLanguage: StateFlow<String> = _preferredAudioLanguage.asStateFlow()

    private val _subtitlesByDefault = MutableStateFlow(
        prefs.getBoolean(KEY_SUBTITLES_BY_DEFAULT, true)
    )
    val subtitlesByDefault: StateFlow<Boolean> = _subtitlesByDefault.asStateFlow()

    private val _defaultPlaybackSpeed = MutableStateFlow(
        prefs.getFloat(KEY_DEFAULT_PLAYBACK_SPEED, 1.0f)
    )
    val defaultPlaybackSpeed: StateFlow<Float> = _defaultPlaybackSpeed.asStateFlow()

    private val _doubleTapSeekDuration = MutableStateFlow(
        prefs.getInt(KEY_DOUBLE_TAP_SEEK_DURATION, 10)
    )
    val doubleTapSeekDuration: StateFlow<Int> = _doubleTapSeekDuration.asStateFlow()

    private val _backgroundPlayback = MutableStateFlow(
        prefs.getBoolean(KEY_BACKGROUND_PLAYBACK, false)
    )
    val backgroundPlayback: StateFlow<Boolean> = _backgroundPlayback.asStateFlow()

    private val _hardwareAcceleration = MutableStateFlow(
        prefs.getBoolean(KEY_HARDWARE_ACCELERATION, true)
    )
    val hardwareAcceleration: StateFlow<Boolean> = _hardwareAcceleration.asStateFlow()

    private val _downloadQuality = MutableStateFlow(
        prefs.getString(KEY_DOWNLOAD_QUALITY, "Auto") ?: "Auto"
    )
    val downloadQuality: StateFlow<String> = _downloadQuality.asStateFlow()

    private val _autoDeleteWatchedDownloads = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_DELETE_WATCHED, false)
    )
    val autoDeleteWatchedDownloads: StateFlow<Boolean> = _autoDeleteWatchedDownloads.asStateFlow()

    private val _wifiOnly = MutableStateFlow(
        prefs.getBoolean(KEY_WIFI_ONLY, false)
    )
    val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    private val _subtitleFontSizeSp = MutableStateFlow(
        prefs.getFloat(KEY_SUBTITLE_FONT_SIZE_SP, 18f)
    )
    val subtitleFontSizeSp: StateFlow<Float> = _subtitleFontSizeSp.asStateFlow()

    private val _subtitleTextColor = MutableStateFlow(
        prefs.getString(KEY_SUBTITLE_TEXT_COLOR, "WHITE") ?: "WHITE"
    )
    val subtitleTextColor: StateFlow<String> = _subtitleTextColor.asStateFlow()

    private val _subtitleEdgeType = MutableStateFlow(
        prefs.getString(KEY_SUBTITLE_EDGE_TYPE, "OUTLINE") ?: "OUTLINE"
    )
    val subtitleEdgeType: StateFlow<String> = _subtitleEdgeType.asStateFlow()

    private val _subtitleEdgeColor = MutableStateFlow(
        prefs.getString(KEY_SUBTITLE_EDGE_COLOR, "BLACK") ?: "BLACK"
    )
    val subtitleEdgeColor: StateFlow<String> = _subtitleEdgeColor.asStateFlow()

    private val _subtitleBackgroundOpacity = MutableStateFlow(
        prefs.getInt(KEY_SUBTITLE_BG_OPACITY, 0)
    )
    val subtitleBackgroundOpacity: StateFlow<Int> = _subtitleBackgroundOpacity.asStateFlow()

    private val _subtitleBoldText = MutableStateFlow(
        prefs.getBoolean(KEY_SUBTITLE_BOLD_TEXT, false)
    )
    val subtitleBoldText: StateFlow<Boolean> = _subtitleBoldText.asStateFlow()

    private val _lastCloudSyncAt = MutableStateFlow(
        prefs.getLong(KEY_LAST_CLOUD_SYNC_AT, 0L)
    )
    val lastCloudSyncAt: StateFlow<Long> = _lastCloudSyncAt.asStateFlow()

    private val _amoledBlack = MutableStateFlow(
        prefs.getBoolean(KEY_AMOLED_BLACK, false)
    )
    val amoledBlack: StateFlow<Boolean> = _amoledBlack.asStateFlow()

    private val _bottomBarStyle = MutableStateFlow(
        try {
            BottomBarStyle.valueOf(
                prefs.getString(KEY_BOTTOM_BAR_STYLE, BottomBarStyle.CLASSIC_GLOW_OFF.name)
                    ?: BottomBarStyle.CLASSIC_GLOW_OFF.name
            )
        } catch (_: Exception) {
            BottomBarStyle.CLASSIC_GLOW_OFF
        }
    )
    val bottomBarStyle: StateFlow<BottomBarStyle> = _bottomBarStyle.asStateFlow()

    private val _blurAndGlassEffect = MutableStateFlow(
        prefs.getBoolean(KEY_BLUR_GLASS_EFFECT, false)
    )
    val blurAndGlassEffect: StateFlow<Boolean> = _blurAndGlassEffect.asStateFlow()

    private val _card3DDepth = MutableStateFlow(
        prefs.getBoolean(KEY_CARD_3D_DEPTH, false)
    )
    val card3DDepth: StateFlow<Boolean> = _card3DDepth.asStateFlow()

    private val _auroraBackground = MutableStateFlow(
        prefs.getBoolean(KEY_AURORA_BACKGROUND, false)
    )
    val auroraBackground: StateFlow<Boolean> = _auroraBackground.asStateFlow()

    private val _showLabels = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_LABELS, true)
    )
    val showLabels: StateFlow<Boolean> = _showLabels.asStateFlow()

    private val _directPlayerProvider = MutableStateFlow<StreamingServer?>(
        prefs.getString(KEY_DIRECT_PLAYER_PROVIDER, null)?.let { raw ->
            if (raw.isBlank() || raw.equals("NONE", ignoreCase = true)) null
            else runCatching { StreamingServer.valueOf(raw) }.getOrNull()
        }
    )
    val directPlayerProvider: StateFlow<StreamingServer?> = _directPlayerProvider.asStateFlow()

    private val _directDownloadProvider = MutableStateFlow<StreamingServer?>(
        prefs.getString(KEY_DIRECT_DOWNLOAD_PROVIDER, null)?.let { raw ->
            if (raw.isBlank() || raw.equals("NONE", ignoreCase = true)) null
            else runCatching { StreamingServer.valueOf(raw) }.getOrNull()
        }
    )
    val directDownloadProvider: StateFlow<StreamingServer?> = _directDownloadProvider.asStateFlow()

    private val _animationSpeed = MutableStateFlow(
        try {
            AnimationSpeed.valueOf(
                prefs.getString(KEY_ANIMATION_SPEED, AnimationSpeed.NORMAL.name)
                    ?: AnimationSpeed.NORMAL.name
            )
        } catch (_: Exception) {
            AnimationSpeed.NORMAL
        }
    )
    val animationSpeed: StateFlow<AnimationSpeed> = _animationSpeed.asStateFlow()

    var onPreferencesChanged: (() -> Unit)? = null

    private var suppressSyncCallback = false

    init {
        if (!prefs.getBoolean(KEY_DEFAULT_PREFS_INITIALIZED, false)) {
            prefs.edit()
                .putString(KEY_APPEARANCE_MODE, AppearanceMode.DARK.name)
                .putString(KEY_HOME_TABS_STYLE, HomeTabsStyle.SEGMENTED.name)
                .putString(KEY_PLAYER_UI_STYLE, PlayerUiStyle.MODERN.name)
                .putString(KEY_SELECTED_ACCENT, AppAccent.SUNSET_GOLD.name)
                .putBoolean(KEY_DEFAULT_PREFS_INITIALIZED, true)
                .apply()
            _appearanceMode.value = AppearanceMode.DARK
            _homeTabsStyle.value = HomeTabsStyle.SEGMENTED
            _playerUiStyle.value = PlayerUiStyle.MODERN
            _selectedAccent.value = AppAccent.SUNSET_GOLD
        }
    }

    fun setUserName(name: String) {
        val clean = sanitizeStoredUserName(name)
        if (clean.isBlank()) return
        prefs.edit().putString(KEY_USER_NAME, clean).apply()
        _userName.value = clean
        notifyPreferencesChanged()
    }

    fun clearUserName() {
        suppressSyncCallback = true
        try {
            prefs.edit().remove(KEY_USER_NAME).apply()
            _userName.value = ""
        } finally {
            suppressSyncCallback = false
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        prefs.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
        _appearanceMode.value = mode
        notifyPreferencesChanged()
    }

    fun setSelectedAccent(accent: AppAccent) {
        prefs.edit().putString(KEY_SELECTED_ACCENT, accent.name).apply()
        _selectedAccent.value = accent
        notifyPreferencesChanged()
    }

    fun setHomeTabsStyle(style: HomeTabsStyle) {
        prefs.edit().putString(KEY_HOME_TABS_STYLE, style.name).apply()
        _homeTabsStyle.value = style
        notifyPreferencesChanged()
    }

    fun setPlayerUiStyle(style: PlayerUiStyle) {
        prefs.edit().putString(KEY_PLAYER_UI_STYLE, style.name).apply()
        _playerUiStyle.value = style
        notifyPreferencesChanged()
    }

    fun setApplyPaletteToPlayer(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APPLY_PALETTE_TO_PLAYER, enabled).apply()
        _applyPaletteToPlayer.value = enabled
        notifyPreferencesChanged()
    }

    fun setSelectedLanguage(lang: String) {
        if (lang !in appLanguages) return
        prefs.edit().putString(KEY_SELECTED_LANGUAGE, lang).apply()
        _selectedLanguage.value = lang
        notifyPreferencesChanged()
    }

    fun setAmoledBlack(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMOLED_BLACK, enabled).apply()
        _amoledBlack.value = enabled
        notifyPreferencesChanged()
    }

    fun setBottomBarStyle(style: BottomBarStyle) {
        prefs.edit().putString(KEY_BOTTOM_BAR_STYLE, style.name).apply()
        _bottomBarStyle.value = style
        notifyPreferencesChanged()
    }

    fun setBlurAndGlassEffect(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLUR_GLASS_EFFECT, enabled).apply()
        _blurAndGlassEffect.value = enabled
        notifyPreferencesChanged()
    }

    fun setCard3DDepth(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CARD_3D_DEPTH, enabled).apply()
        _card3DDepth.value = enabled
        notifyPreferencesChanged()
    }

    fun setAuroraBackground(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AURORA_BACKGROUND, enabled).apply()
        _auroraBackground.value = enabled
        notifyPreferencesChanged()
    }

    fun setShowLabels(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LABELS, enabled).apply()
        _showLabels.value = enabled
        notifyPreferencesChanged()
    }

    fun setDirectPlayerProvider(provider: StreamingServer?) {
        prefs.edit().putString(KEY_DIRECT_PLAYER_PROVIDER, provider?.name ?: "NONE").apply()
        _directPlayerProvider.value = provider
        notifyPreferencesChanged()
    }

    fun setDirectDownloadProvider(provider: StreamingServer?) {
        prefs.edit().putString(KEY_DIRECT_DOWNLOAD_PROVIDER, provider?.name ?: "NONE").apply()
        _directDownloadProvider.value = provider
        notifyPreferencesChanged()
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        prefs.edit().putString(KEY_ANIMATION_SPEED, speed.name).apply()
        _animationSpeed.value = speed
        notifyPreferencesChanged()
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
        _autoPlayNextEpisode.value = enabled
        notifyPreferencesChanged()
    }

    fun setAutoSkipIntro(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SKIP_INTRO, enabled).apply()
        _autoSkipIntro.value = enabled
        notifyPreferencesChanged()
    }

    fun setAutoSkipCredits(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SKIP_CREDITS, enabled).apply()
        _autoSkipCredits.value = enabled
        notifyPreferencesChanged()
    }

    fun setShowPlayerBackdrop(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_PLAYER_BACKDROP, enabled).apply()
        _showPlayerBackdrop.value = enabled
        notifyPreferencesChanged()
    }

    fun setExplicitContentEnabled(enabled: Boolean) {
        val expiresAt = if (enabled) System.currentTimeMillis() + EXPLICIT_SESSION_DURATION_MS else 0L
        prefs.edit()
            .putBoolean(KEY_EXPLICIT_CONTENT_ENABLED, enabled)
            .putLong(KEY_EXPLICIT_CONTENT_EXPIRES_AT, expiresAt)
            .apply()
        _explicitContentExpiresAt.value = expiresAt
        _explicitContentEnabled.value = enabled
        notifyPreferencesChanged()
    }

    fun checkExplicitContentExpiry(): Boolean {
        val enabled = _explicitContentEnabled.value
        val expiresAt = _explicitContentExpiresAt.value
        if (enabled && (expiresAt <= 0L || System.currentTimeMillis() >= expiresAt)) {
            setExplicitContentEnabled(false)
            return true
        }
        return false
    }

    fun setPreferredSubtitleLanguage(lang: String) {
        prefs.edit().putString(KEY_PREFERRED_SUBTITLE_LANG, lang).apply()
        _preferredSubtitleLanguage.value = lang
        notifyPreferencesChanged()
    }

    fun setPreferredAudioLanguage(lang: String) {
        prefs.edit().putString(KEY_PREFERRED_AUDIO_LANG, lang).apply()
        _preferredAudioLanguage.value = lang
        notifyPreferencesChanged()
    }

    fun setSubtitlesByDefault(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUBTITLES_BY_DEFAULT, enabled).apply()
        _subtitlesByDefault.value = enabled
        notifyPreferencesChanged()
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_DEFAULT_PLAYBACK_SPEED, speed).apply()
        _defaultPlaybackSpeed.value = speed
        notifyPreferencesChanged()
    }

    fun setDoubleTapSeekDuration(duration: Int) {
        prefs.edit().putInt(KEY_DOUBLE_TAP_SEEK_DURATION, duration).apply()
        _doubleTapSeekDuration.value = duration
        notifyPreferencesChanged()
    }

    fun setBackgroundPlayback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BACKGROUND_PLAYBACK, enabled).apply()
        _backgroundPlayback.value = enabled
        notifyPreferencesChanged()
    }

    fun setHardwareAcceleration(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HARDWARE_ACCELERATION, enabled).apply()
        _hardwareAcceleration.value = enabled
        notifyPreferencesChanged()
    }

    fun setDownloadQuality(quality: String) {
        prefs.edit().putString(KEY_DOWNLOAD_QUALITY, quality).apply()
        _downloadQuality.value = quality
        notifyPreferencesChanged()
    }

    fun setAutoDeleteWatchedDownloads(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DELETE_WATCHED, enabled).apply()
        _autoDeleteWatchedDownloads.value = enabled
        notifyPreferencesChanged()
    }

    fun setWifiOnly(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
        _wifiOnly.value = enabled
        notifyPreferencesChanged()
    }

    fun setSubtitleFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(12f, 32f)
        prefs.edit().putFloat(KEY_SUBTITLE_FONT_SIZE_SP, clamped).apply()
        _subtitleFontSizeSp.value = clamped
        notifyPreferencesChanged()
    }

    fun setSubtitleTextColor(colorKey: String) {
        prefs.edit().putString(KEY_SUBTITLE_TEXT_COLOR, colorKey).apply()
        _subtitleTextColor.value = colorKey
        notifyPreferencesChanged()
    }

    fun setSubtitleEdgeType(edgeType: String) {
        prefs.edit().putString(KEY_SUBTITLE_EDGE_TYPE, edgeType).apply()
        _subtitleEdgeType.value = edgeType
        notifyPreferencesChanged()
    }

    fun setSubtitleEdgeColor(edgeColor: String) {
        prefs.edit().putString(KEY_SUBTITLE_EDGE_COLOR, edgeColor).apply()
        _subtitleEdgeColor.value = edgeColor
        notifyPreferencesChanged()
    }

    fun setSubtitleBackgroundOpacity(opacity: Int) {
        val clamped = opacity.coerceIn(0, 100)
        prefs.edit().putInt(KEY_SUBTITLE_BG_OPACITY, clamped).apply()
        _subtitleBackgroundOpacity.value = clamped
        notifyPreferencesChanged()
    }

    fun setSubtitleBoldText(bold: Boolean) {
        prefs.edit().putBoolean(KEY_SUBTITLE_BOLD_TEXT, bold).apply()
        _subtitleBoldText.value = bold
        notifyPreferencesChanged()
    }

    fun resetSubtitleStyle() {
        prefs.edit()
            .putFloat(KEY_SUBTITLE_FONT_SIZE_SP, 18f)
            .putString(KEY_SUBTITLE_TEXT_COLOR, "WHITE")
            .putString(KEY_SUBTITLE_EDGE_TYPE, "OUTLINE")
            .putString(KEY_SUBTITLE_EDGE_COLOR, "BLACK")
            .putInt(KEY_SUBTITLE_BG_OPACITY, 0)
            .putBoolean(KEY_SUBTITLE_BOLD_TEXT, false)
            .apply()
        _subtitleFontSizeSp.value = 18f
        _subtitleTextColor.value = "WHITE"
        _subtitleEdgeType.value = "OUTLINE"
        _subtitleEdgeColor.value = "BLACK"
        _subtitleBackgroundOpacity.value = 0
        _subtitleBoldText.value = false
        notifyPreferencesChanged()
    }

    fun getLastSignedInUid(): String? = prefs.getString(KEY_LAST_SIGNED_IN_UID, null)

    fun setLastSignedInUid(uid: String?) {
        if (uid == null) {
            prefs.edit().remove(KEY_LAST_SIGNED_IN_UID).apply()
        } else {
            prefs.edit().putString(KEY_LAST_SIGNED_IN_UID, uid).apply()
        }
    }

    fun getOrCreateDeviceId(prefix: String): String {
        val existing = prefs.getString("linked_device_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = "${prefix}_${java.util.UUID.randomUUID()}"
        prefs.edit().putString("linked_device_id", created).apply()
        return created
    }

    fun setLastCloudSyncAt(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_CLOUD_SYNC_AT, timestamp).apply()
        _lastCloudSyncAt.value = timestamp
    }

    fun getPreferencesUpdatedAt(): Long = prefs.getLong(KEY_PREFERENCES_UPDATED_AT, 0L)

    fun exportSyncablePreferences(): Map<String, Any> {
        val updatedAt = getPreferencesUpdatedAt().let { if (it > 0L) it else System.currentTimeMillis() }
        return mapOf(
            "appearanceMode" to _appearanceMode.value.name,
            "selectedAccent" to _selectedAccent.value.name,
            "homeTabsStyle" to _homeTabsStyle.value.name,
            "playerUiStyle" to _playerUiStyle.value.name,
            "applyPaletteToPlayer" to _applyPaletteToPlayer.value,
            "selectedLanguage" to _selectedLanguage.value,
            "autoPlayNextEpisode" to _autoPlayNextEpisode.value,
            "autoSkipIntro" to _autoSkipIntro.value,
            "autoSkipCredits" to _autoSkipCredits.value,
            "preferredSubtitleLanguage" to _preferredSubtitleLanguage.value,
            "preferredAudioLanguage" to _preferredAudioLanguage.value,
            "subtitlesByDefault" to _subtitlesByDefault.value,
            "defaultPlaybackSpeed" to _defaultPlaybackSpeed.value.toDouble(),
            "doubleTapSeekDuration" to _doubleTapSeekDuration.value,
            "backgroundPlayback" to _backgroundPlayback.value,
            "hardwareAcceleration" to _hardwareAcceleration.value,
            "downloadQuality" to _downloadQuality.value,
            "autoDeleteWatchedDownloads" to _autoDeleteWatchedDownloads.value,
            "wifiOnly" to _wifiOnly.value,
            "showPlayerBackdrop" to _showPlayerBackdrop.value,
            "explicitContentEnabled" to _explicitContentEnabled.value,
            "amoledBlack" to _amoledBlack.value,
            "bottomBarStyle" to _bottomBarStyle.value.name,
            "blurAndGlassEffect" to _blurAndGlassEffect.value,
            "card3DDepth" to _card3DDepth.value,
            "auroraBackground" to _auroraBackground.value,
            "showLabels" to _showLabels.value,
            "directPlayerProvider" to (_directPlayerProvider.value?.name ?: "NONE"),
            "directDownloadProvider" to (_directDownloadProvider.value?.name ?: "NONE"),
            "animationSpeed" to _animationSpeed.value.name,
            "updatedAt" to updatedAt
        )
    }

    fun applyRemotePreferences(data: Map<String, Any?>) {
        val remoteUpdatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L
        if (remoteUpdatedAt > 0L && remoteUpdatedAt <= getPreferencesUpdatedAt()) {
            return
        }
        suppressSyncCallback = true
        try {
            (data["appearanceMode"] as? String)?.let {
                runCatching { AppearanceMode.valueOf(it) }.getOrNull()?.let { mode ->
                    prefs.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
                    _appearanceMode.value = mode
                }
            }
            (data["amoledBlack"] as? Boolean)?.let { enabled ->
                prefs.edit().putBoolean(KEY_AMOLED_BLACK, enabled).apply()
                _amoledBlack.value = enabled
            }
            (data["bottomBarStyle"] as? String)?.let { name ->
                BottomBarStyle.entries.firstOrNull { it.name == name }?.let(::setBottomBarStyle)
            }
            (data["animationSpeed"] as? String)?.let { name ->
                AnimationSpeed.entries.firstOrNull { it.name == name }?.let(::setAnimationSpeed)
            }
            (data["blurAndGlassEffect"] as? Boolean)?.let(::setBlurAndGlassEffect)
            (data["card3DDepth"] as? Boolean)?.let(::setCard3DDepth)
            (data["auroraBackground"] as? Boolean)?.let(::setAuroraBackground)
            (data["showLabels"] as? Boolean)?.let(::setShowLabels)
            (data["selectedAccent"] as? String)?.let {
                runCatching { AppAccent.valueOf(it) }.getOrNull()?.let { accent ->
                    prefs.edit().putString(KEY_SELECTED_ACCENT, accent.name).apply()
                    _selectedAccent.value = accent
                }
            }
            (data["homeTabsStyle"] as? String)?.let {
                runCatching { HomeTabsStyle.valueOf(it) }.getOrNull()?.let { style ->
                    prefs.edit().putString(KEY_HOME_TABS_STYLE, style.name).apply()
                    _homeTabsStyle.value = style
                }
            }
            (data["playerUiStyle"] as? String)?.let {
                runCatching { PlayerUiStyle.valueOf(it) }.getOrNull()?.let { style ->
                    prefs.edit().putString(KEY_PLAYER_UI_STYLE, style.name).apply()
                    _playerUiStyle.value = style
                }
            }
            (data["applyPaletteToPlayer"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_APPLY_PALETTE_TO_PLAYER, it).apply()
                _applyPaletteToPlayer.value = it
            }
            (data["selectedLanguage"] as? String)?.let(::setSelectedLanguage)
            (data["autoPlayNextEpisode"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, it).apply()
                _autoPlayNextEpisode.value = it
            }
            (data["autoSkipIntro"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_AUTO_SKIP_INTRO, it).apply()
                _autoSkipIntro.value = it
            }
            (data["autoSkipCredits"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_AUTO_SKIP_CREDITS, it).apply()
                _autoSkipCredits.value = it
            }
            (data["showPlayerBackdrop"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_SHOW_PLAYER_BACKDROP, it).apply()
                _showPlayerBackdrop.value = it
            }
            (data["explicitContentEnabled"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_EXPLICIT_CONTENT_ENABLED, it).apply()
                _explicitContentEnabled.value = it
            }
            (data["preferredSubtitleLanguage"] as? String)?.let {
                prefs.edit().putString(KEY_PREFERRED_SUBTITLE_LANG, it).apply()
                _preferredSubtitleLanguage.value = it
            }
            (data["preferredAudioLanguage"] as? String)?.let {
                prefs.edit().putString(KEY_PREFERRED_AUDIO_LANG, it).apply()
                _preferredAudioLanguage.value = it
            }
            (data["subtitlesByDefault"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_SUBTITLES_BY_DEFAULT, it).apply()
                _subtitlesByDefault.value = it
            }
            (data["defaultPlaybackSpeed"] as? Number)?.toFloat()?.let {
                prefs.edit().putFloat(KEY_DEFAULT_PLAYBACK_SPEED, it).apply()
                _defaultPlaybackSpeed.value = it
            }
            (data["doubleTapSeekDuration"] as? Number)?.toInt()?.let {
                prefs.edit().putInt(KEY_DOUBLE_TAP_SEEK_DURATION, it).apply()
                _doubleTapSeekDuration.value = it
            }
            (data["backgroundPlayback"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_BACKGROUND_PLAYBACK, it).apply()
                _backgroundPlayback.value = it
            }
            (data["hardwareAcceleration"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_HARDWARE_ACCELERATION, it).apply()
                _hardwareAcceleration.value = it
            }
            (data["downloadQuality"] as? String)?.let {
                prefs.edit().putString(KEY_DOWNLOAD_QUALITY, it).apply()
                _downloadQuality.value = it
            }
            (data["autoDeleteWatchedDownloads"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_AUTO_DELETE_WATCHED, it).apply()
                _autoDeleteWatchedDownloads.value = it
            }
            (data["wifiOnly"] as? Boolean)?.let {
                prefs.edit().putBoolean(KEY_WIFI_ONLY, it).apply()
                _wifiOnly.value = it
            }
            if (remoteUpdatedAt > 0L) {
                prefs.edit().putLong(KEY_PREFERENCES_UPDATED_AT, remoteUpdatedAt).apply()
            }
        } finally {
            suppressSyncCallback = false
        }
    }

    fun applyRemoteUserName(name: String) {
        val clean = sanitizeStoredUserName(name)
        if (clean.isBlank()) return
        suppressSyncCallback = true
        try {
            prefs.edit().putString(KEY_USER_NAME, clean).apply()
            _userName.value = clean
        } finally {
            suppressSyncCallback = false
        }
    }

    private fun sanitizeStoredUserName(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.equals("Suman User", ignoreCase = true) ||
            trimmed.equals("SumanMovies User", ignoreCase = true)
        ) {
            ""
        } else {
            trimmed
        }
    }

    private fun notifyPreferencesChanged() {
        if (suppressSyncCallback) return
        prefs.edit().putLong(KEY_PREFERENCES_UPDATED_AT, System.currentTimeMillis()).apply()
        onPreferencesChanged?.invoke()
    }

    fun calculateCacheSizeBytes(): Long {
        var size = 0L
        try {
            size += getFolderSize(context.cacheDir)
            val extCache = context.externalCacheDir
            if (extCache != null && extCache.exists()) {
                size += getFolderSize(extCache)
            }
        } catch (_: Exception) {}
        return size
    }

    fun calculateDownloadStorageBytes(): Long {
        var size = 0L
        try {
            val pubMovies = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "SumanMovies"
            )
            if (pubMovies.exists()) {
                size += getFolderSize(pubMovies)
            }
            val appMovies = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            if (appMovies != null && appMovies.exists()) {
                size += getFolderSize(appMovies)
            }
        } catch (_: Exception) {}
        return size
    }

    fun clearCache(): Boolean {
        return try {
            val internalCleared = deleteFolderContents(context.cacheDir)
            val externalCleared = deleteFolderContents(context.externalCacheDir)
            internalCleared && externalCleared
        } catch (_: Exception) {
            false
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    private fun getFolderSize(folder: File?): Long {
        if (folder == null || !folder.exists()) return 0L
        var length = 0L
        val files = folder.listFiles() ?: return 0L
        for (file in files) {
            length += if (file.isDirectory) getFolderSize(file) else file.length()
        }
        return length
    }

    private fun deleteFolderContents(folder: File?): Boolean {
        if (folder == null || !folder.exists()) return true
        val files = folder.listFiles() ?: return false
        var success = true
        for (file in files) {
            if (file.isDirectory && !deleteFolderContents(file)) success = false
            if (!file.delete() && file.exists()) success = false
        }
        return success
    }

    companion object {
        val appLanguages = listOf("system", "en-US", "hi-IN", "bn-IN", "ta-IN", "te-IN", "es-ES", "ja-JP")

        private const val KEY_USER_NAME = "key_user_name"
        private const val KEY_APPEARANCE_MODE = "key_appearance_mode"
        private const val KEY_SELECTED_ACCENT = "key_selected_accent"
        private const val KEY_HOME_TABS_STYLE = "key_home_tabs_style"
        private const val KEY_PLAYER_UI_STYLE = "key_player_ui_style"
        private const val KEY_APPLY_PALETTE_TO_PLAYER = "key_apply_palette_to_player"
        private const val KEY_SELECTED_LANGUAGE = "key_selected_language"
        private const val KEY_AUTO_PLAY_NEXT = "key_auto_play_next"
        private const val KEY_AUTO_SKIP_INTRO = "key_auto_skip_intro"
        private const val KEY_AUTO_SKIP_CREDITS = "key_auto_skip_credits"
        private const val KEY_SHOW_PLAYER_BACKDROP = "key_show_player_backdrop"
        private const val KEY_EXPLICIT_CONTENT_ENABLED = "key_explicit_content_enabled"
        private const val KEY_EXPLICIT_CONTENT_EXPIRES_AT = "key_explicit_content_expires_at"
        const val EXPLICIT_SESSION_DURATION_MS = 30L * 60L * 1000L
        private const val KEY_PREFERRED_SUBTITLE_LANG = "key_preferred_subtitle_lang"
        private const val KEY_PREFERRED_AUDIO_LANG = "key_preferred_audio_lang"
        private const val KEY_SUBTITLES_BY_DEFAULT = "key_subtitles_by_default"
        private const val KEY_DEFAULT_PLAYBACK_SPEED = "key_default_playback_speed"
        private const val KEY_DOUBLE_TAP_SEEK_DURATION = "key_double_tap_seek_duration"
        private const val KEY_BACKGROUND_PLAYBACK = "key_background_playback"
        private const val KEY_HARDWARE_ACCELERATION = "key_hardware_acceleration"
        private const val KEY_DOWNLOAD_QUALITY = "key_download_quality"
        private const val KEY_AUTO_DELETE_WATCHED = "key_auto_delete_watched"
        private const val KEY_WIFI_ONLY = "key_wifi_only"
        private const val KEY_SUBTITLE_FONT_SIZE_SP = "key_subtitle_font_size_sp"
        private const val KEY_SUBTITLE_TEXT_COLOR = "key_subtitle_text_color"
        private const val KEY_SUBTITLE_EDGE_TYPE = "key_subtitle_edge_type"
        private const val KEY_SUBTITLE_EDGE_COLOR = "key_subtitle_edge_color"
        private const val KEY_SUBTITLE_BG_OPACITY = "key_subtitle_bg_opacity"
        private const val KEY_SUBTITLE_BOLD_TEXT = "key_subtitle_bold_text"
        private const val KEY_DEFAULT_PREFS_INITIALIZED = "key_default_prefs_initialized_v2"
        private const val KEY_LAST_SIGNED_IN_UID = "key_last_signed_in_uid"
        private const val KEY_LAST_CLOUD_SYNC_AT = "key_last_cloud_sync_at"
        private const val KEY_PREFERENCES_UPDATED_AT = "key_preferences_updated_at"
        private const val KEY_AMOLED_BLACK = "key_amoled_black"
        private const val KEY_BOTTOM_BAR_STYLE = "key_bottom_bar_style"
        private const val KEY_BLUR_GLASS_EFFECT = "key_blur_glass_effect"
        private const val KEY_CARD_3D_DEPTH = "key_card_3d_depth"
        private const val KEY_AURORA_BACKGROUND = "key_aurora_background"
        private const val KEY_SHOW_LABELS = "key_show_labels"
        private const val KEY_DIRECT_PLAYER_PROVIDER = "key_direct_player_provider_v2"
        private const val KEY_DIRECT_DOWNLOAD_PROVIDER = "key_direct_download_provider"
        private const val KEY_ANIMATION_SPEED = "key_animation_speed"
    }
}
