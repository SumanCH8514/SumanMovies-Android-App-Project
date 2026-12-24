package com.sumanonline.sumanmovies.data.local.tracker

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracker_entries",
    indices = [
        Index(value = ["userId", "canonicalKey"], unique = true),
        Index(value = ["userId", "category", "status", "updatedAt"]),
        Index(value = ["userId", "inWatchlist"]),
        Index(value = ["tmdbId"]),
        Index(value = ["anilistId"])
    ]
)
data class TrackerEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val canonicalKey: String,
    val category: String,
    val mediaFormat: String = "",
    val tmdbId: Int? = null,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val imdbId: String? = null,
    val title: String,
    val originalTitle: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String = "",
    val genresCsv: String = "",
    val releaseYear: String = "",
    val releaseDate: String = "",
    val airingStatus: String = "",
    val runtimeMinutes: Int = 0,
    val status: String,
    val inWatchlist: Boolean = false,
    val totalSeasons: Int = 0,
    val totalEpisodes: Int = 0,
    val releasedEpisodes: Int = 0,
    val watchedEpisodes: Int = 0,
    val currentSeason: Int = 1,
    val currentEpisode: Int = 0,
    val progressPercent: Float = 0f,
    val watchedDurationMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val personalRating: Float? = null,
    val notes: String = "",
    val startDateMs: Long? = null,
    val completedDateMs: Long? = null,
    val lastWatchedAtMs: Long? = null,
    val rewatchCount: Int = 0,
    val anilistEntryId: Int? = null,
    val syncStatus: String = "LOCAL",
    val nextAiringEpisode: Int? = null,
    val nextAiringAtMs: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val metadataUpdatedAt: Long = 0L
)

@Entity(
    tableName = "tracker_episodes",
    primaryKeys = ["userId", "trackerId", "seasonNumber", "episodeNumber"],
    indices = [
        Index(value = ["userId", "trackerId"]),
        Index(value = ["userId", "watched", "watchedAtMs"])
    ]
)
data class TrackerEpisodeEntity(
    val userId: String,
    val trackerId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String = "",
    val thumbnailUrl: String? = null,
    val airDate: String = "",
    val runtimeMinutes: Int = 0,
    val watched: Boolean = false,
    val progressPercent: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchedAtMs: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracker_sessions",
    indices = [
        Index(value = ["userId", "trackerId"]),
        Index(value = ["userId", "endedAtMs"])
    ]
)
data class TrackerPlaybackSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val trackerId: String,
    val category: String,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val uniqueWatchedMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val isEstimated: Boolean = false,
    val completedEvent: Boolean = false,
    val isRewatch: Boolean = false,
    val startedAtMs: Long,
    val endedAtMs: Long
)

@Entity(
    tableName = "tracker_mappings",
    primaryKeys = ["userId", "providerName", "providerContentId"]
)
data class TrackerIdentityMappingEntity(
    val userId: String,
    val providerName: String,
    val providerContentId: String,
    val trackerId: String,
    val category: String,
    val tmdbId: Int? = null,
    val anilistId: Int? = null,
    val episodeOffset: Int = 0,
    val confidence: Float = 1f,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracker_unmatched",
    indices = [Index(value = ["userId", "dismissed"])]
)
data class TrackerUnmatchedActivityEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val providerName: String,
    val providerContentId: String,
    val title: String,
    val categoryHint: String,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val watchedMs: Long = 0L,
    val durationMs: Long = 0L,
    val dismissed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracker_sync_queue",
    indices = [Index(value = ["userId", "state", "nextRetryAtMs"])]
)
data class TrackerSyncQueueEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val target: String,
    val trackerId: String,
    val anilistId: Int? = null,
    val operation: String,
    val payloadJson: String,
    val state: String = "PENDING",
    val retryCount: Int = 0,
    val lastError: String? = null,
    val nextRetryAtMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracker_airing",
    primaryKeys = ["trackerId", "seasonNumber", "episodeNumber"]
)
data class TrackerAiringScheduleEntity(
    val trackerId: String,
    val userId: String,
    val category: String,
    val title: String,
    val posterUrl: String? = null,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String = "",
    val airingAtMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)
