package com.sumanonline.sumanmovies.data.tracker

import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity

enum class TrackerCategory(val key: String, val label: String) {
    MOVIE("MOVIE", "Movies"),
    SERIES("SERIES", "Series"),
    ANIME("ANIME", "Anime");

    companion object {
        fun fromKey(key: String?): TrackerCategory {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MOVIE
        }
    }
}

enum class TrackerStatus(val key: String, val label: String) {
    WATCHLIST("WATCHLIST", "Watchlist"),
    PLANNING("PLANNING", "Planning"),
    WATCHING("WATCHING", "Watching"),
    CAUGHT_UP("CAUGHT_UP", "Caught up"),
    COMPLETED("COMPLETED", "Completed"),
    ON_HOLD("ON_HOLD", "On hold"),
    PAUSED("PAUSED", "Paused"),
    DROPPED("DROPPED", "Dropped"),
    REWATCHING("REWATCHING", "Rewatching");

    companion object {
        fun fromKey(key: String?): TrackerStatus {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PLANNING
        }

        fun filterOptionsFor(category: TrackerCategory): List<String> {
            return when (category) {
                TrackerCategory.MOVIE -> listOf("ALL", "WATCHLIST", "PLANNING", "WATCHING", "COMPLETED", "ON_HOLD", "DROPPED", "REWATCHING")
                TrackerCategory.SERIES -> listOf("ALL", "WATCHLIST", "PLANNING", "WATCHING", "CAUGHT_UP", "COMPLETED", "ON_HOLD", "DROPPED", "REWATCHING")
                TrackerCategory.ANIME -> listOf("ALL", "WATCHLIST", "PLANNING", "WATCHING", "CAUGHT_UP", "COMPLETED", "PAUSED", "DROPPED", "REWATCHING")
            }
        }

        fun selectableStatusesFor(category: TrackerCategory): List<TrackerStatus> {
            return when (category) {
                TrackerCategory.MOVIE -> listOf(PLANNING, WATCHING, COMPLETED, ON_HOLD, DROPPED, REWATCHING)
                TrackerCategory.SERIES -> listOf(PLANNING, WATCHING, CAUGHT_UP, COMPLETED, ON_HOLD, DROPPED, REWATCHING)
                TrackerCategory.ANIME -> listOf(PLANNING, WATCHING, CAUGHT_UP, COMPLETED, PAUSED, DROPPED, REWATCHING)
            }
        }

        fun displayLabel(key: String): String {
            return if (key == "ALL") "All" else fromKey(key).label
        }

        fun toAniListStatus(statusKey: String): String {
            return when (fromKey(statusKey)) {
                WATCHLIST, PLANNING -> "PLANNING"
                WATCHING, CAUGHT_UP -> "CURRENT"
                COMPLETED -> "COMPLETED"
                ON_HOLD, PAUSED -> "PAUSED"
                DROPPED -> "DROPPED"
                REWATCHING -> "REPEATING"
            }
        }

        fun fromAniListStatus(aniStatus: String): String {
            return when (aniStatus.uppercase()) {
                "CURRENT" -> WATCHING.key
                "PLANNING" -> PLANNING.key
                "COMPLETED" -> COMPLETED.key
                "PAUSED" -> PAUSED.key
                "DROPPED" -> DROPPED.key
                "REPEATING" -> REWATCHING.key
                else -> PLANNING.key
            }
        }
    }
}

enum class TrackerSubTab(val label: String) {
    MY_LIST("My list"),
    DISCOVER("Discover"),
    CALENDAR("Calendar")
}

enum class TrackerSort(val key: String, val label: String) {
    RECENTLY_UPDATED("UPDATED", "Recently updated"),
    TITLE_ASC("TITLE", "Title A–Z"),
    RATING_DESC("RATING", "Highest rated"),
    PROGRESS_DESC("PROGRESS", "Progress"),
    YEAR_DESC("YEAR", "Newest release")
}

enum class TrackerStatsFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    THIS_YEAR("This year"),
    ALL_TIME("All time")
}

data class TrackerSearchItem(
    val canonicalKey: String,
    val category: TrackerCategory,
    val tmdbId: Int? = null,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val imdbId: String? = null,
    val title: String,
    val originalTitle: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String = "",
    val genres: List<String> = emptyList(),
    val releaseYear: String = "",
    val releaseDate: String = "",
    val airingStatus: String = "",
    val mediaFormat: String = "",
    val runtimeMinutes: Int = 0,
    val totalSeasons: Int = 0,
    val totalEpisodes: Int = 0,
    val releasedEpisodes: Int = 0,
    val communityRating: Float = 0f,
    val nextAiringEpisode: Int? = null,
    val nextAiringAtMs: Long? = null,
    val existingEntry: TrackerEntryEntity? = null
)

data class TrackerStatistics(
    val totalWatchTimeMs: Long = 0L,
    val isEstimatedWatchTime: Boolean = false,
    val episodesWatched: Int = 0,
    val averageRating: Float = 0f,
    val moviesCompleted: Int = 0,
    val seriesCompleted: Int = 0,
    val animeCompleted: Int = 0,
    val totalCompleted: Int = 0,
    val watchingCount: Int = 0,
    val planningCount: Int = 0,
    val watchlistCount: Int = 0,
    val rewatchCount: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklyHours: List<Float> = List(7) { 0f },
    val weeklyLabels: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    val topGenres: List<Pair<String, Int>> = emptyList()
)

data class TrackerCalendarItem(
    val trackerId: String,
    val category: TrackerCategory,
    val title: String,
    val posterUrl: String? = null,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String = "",
    val airingAtMs: Long,
    val watched: Boolean = false
)

data class TrackerPreferences(
    val autoTrackEnabled: Boolean = true,
    val autoTrackMovies: Boolean = true,
    val autoTrackSeries: Boolean = true,
    val autoTrackAnime: Boolean = true,
    val autoTrackOffline: Boolean = true,
    val autoCreateEntries: Boolean = true,
    val completionThresholdPercent: Int = 90,
    val minPlaybackSeconds: Int = 30,
    val confirmPreviousEpisodes: Boolean = true,
    val showProgressBars: Boolean = true,
    val showRatings: Boolean = true,
    val showEpisodeCounts: Boolean = true,
    val aniListAutoSync: Boolean = true,
    val aniListSyncRatings: Boolean = true,
    val aniListSyncStatus: Boolean = true,
    val aniListSyncDates: Boolean = true,
    val aniListWifiOnly: Boolean = false,
    val notifyNewEpisodes: Boolean = true,
    val notifyAnimeReleases: Boolean = true,
    val notifyMovieReleases: Boolean = true
)

data class TrackerCategoryUiState(
    val selectedSubTab: TrackerSubTab = TrackerSubTab.MY_LIST,
    val selectedStatusFilter: String = "ALL",
    val selectedSort: TrackerSort = TrackerSort.RECENTLY_UPDATED,
    val isGridView: Boolean = false
)

data class TrackerRelationItem(
    val anilistId: Int? = null,
    val tmdbId: Int? = null,
    val category: TrackerCategory,
    val title: String,
    val relationType: String,
    val posterUrl: String? = null,
    val releaseYear: String = ""
)

data class TrackerDetailsBundle(
    val entry: TrackerEntryEntity,
    val castNames: List<String> = emptyList(),
    val directorOrStudio: String = "",
    val relations: List<TrackerRelationItem> = emptyList(),
    val recommendations: List<TrackerSearchItem> = emptyList()
)
