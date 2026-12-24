package com.sumanonline.sumanmovies.data.tracker

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TrackerPreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("sumanmovies_tracker_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<TrackerPreferences> = _state.asStateFlow()

    private fun load(): TrackerPreferences = TrackerPreferences(
        autoTrackEnabled = prefs.getBoolean("auto_track", true),
        autoTrackMovies = prefs.getBoolean("auto_movies", true),
        autoTrackSeries = prefs.getBoolean("auto_series", true),
        autoTrackAnime = prefs.getBoolean("auto_anime", true),
        autoTrackOffline = prefs.getBoolean("auto_offline", true),
        autoCreateEntries = prefs.getBoolean("auto_create", true),
        completionThresholdPercent = prefs.getInt("completion_pct", 90).coerceIn(70, 99),
        minPlaybackSeconds = prefs.getInt("min_play_sec", 30).coerceIn(10, 180),
        confirmPreviousEpisodes = prefs.getBoolean("confirm_prev_ep", true),
        showProgressBars = prefs.getBoolean("show_progress_bars", true),
        showRatings = prefs.getBoolean("show_ratings", true),
        showEpisodeCounts = prefs.getBoolean("show_ep_counts", true),
        aniListAutoSync = prefs.getBoolean("anilist_auto_sync", true),
        aniListSyncRatings = prefs.getBoolean("anilist_sync_ratings", true),
        aniListSyncStatus = prefs.getBoolean("anilist_sync_status", true),
        aniListSyncDates = prefs.getBoolean("anilist_sync_dates", true),
        aniListWifiOnly = prefs.getBoolean("anilist_wifi_only", false),
        notifyNewEpisodes = prefs.getBoolean("notify_new_ep", true),
        notifyAnimeReleases = prefs.getBoolean("notify_anime", true),
        notifyMovieReleases = prefs.getBoolean("notify_movies", true)
    )

    fun update(transform: (TrackerPreferences) -> TrackerPreferences) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putBoolean("auto_track", next.autoTrackEnabled)
            .putBoolean("auto_movies", next.autoTrackMovies)
            .putBoolean("auto_series", next.autoTrackSeries)
            .putBoolean("auto_anime", next.autoTrackAnime)
            .putBoolean("auto_offline", next.autoTrackOffline)
            .putBoolean("auto_create", next.autoCreateEntries)
            .putInt("completion_pct", next.completionThresholdPercent)
            .putInt("min_play_sec", next.minPlaybackSeconds)
            .putBoolean("confirm_prev_ep", next.confirmPreviousEpisodes)
            .putBoolean("show_progress_bars", next.showProgressBars)
            .putBoolean("show_ratings", next.showRatings)
            .putBoolean("show_ep_counts", next.showEpisodeCounts)
            .putBoolean("anilist_auto_sync", next.aniListAutoSync)
            .putBoolean("anilist_sync_ratings", next.aniListSyncRatings)
            .putBoolean("anilist_sync_status", next.aniListSyncStatus)
            .putBoolean("anilist_sync_dates", next.aniListSyncDates)
            .putBoolean("anilist_wifi_only", next.aniListWifiOnly)
            .putBoolean("notify_new_ep", next.notifyNewEpisodes)
            .putBoolean("notify_anime", next.notifyAnimeReleases)
            .putBoolean("notify_movies", next.notifyMovieReleases)
            .apply()
    }
}
