package com.sumanonline.sumanmovies.data.local.tracker

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM tracker_entries WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeAllEntries(userId: String): Flow<List<TrackerEntryEntity>>

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND category = :category ORDER BY updatedAt DESC")
    fun observeEntriesByCategory(userId: String, category: String): Flow<List<TrackerEntryEntity>>

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND id = :id LIMIT 1")
    fun observeEntryById(userId: String, id: String): Flow<TrackerEntryEntity?>

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND id = :id LIMIT 1")
    suspend fun getEntryById(userId: String, id: String): TrackerEntryEntity?

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND category = 'ANIME' AND canonicalKey = :canonicalKey LIMIT 1")
    fun observeAnime(userId: String, canonicalKey: String): Flow<TrackerEntryEntity?>

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND canonicalKey = :canonicalKey LIMIT 1")
    suspend fun getEntryByCanonicalKey(userId: String, canonicalKey: String): TrackerEntryEntity?

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND tmdbId = :tmdbId AND category = :category LIMIT 1")
    suspend fun getEntryByTmdb(userId: String, tmdbId: Int, category: String): TrackerEntryEntity?

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId AND anilistId = :anilistId LIMIT 1")
    suspend fun getEntryByAniList(userId: String, anilistId: Int): TrackerEntryEntity?

    @Query("SELECT * FROM tracker_entries WHERE userId = :userId")
    suspend fun getAllEntriesList(userId: String): List<TrackerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: TrackerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<TrackerEntryEntity>)

    @Query("DELETE FROM tracker_entries WHERE userId = :userId AND id = :id")
    suspend fun deleteEntryById(userId: String, id: String)

    @Query("DELETE FROM tracker_entries WHERE userId = :userId")
    suspend fun clearAllEntries(userId: String)

    @Query("SELECT * FROM tracker_episodes WHERE userId = :userId AND trackerId = :trackerId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodes(userId: String, trackerId: String): Flow<List<TrackerEpisodeEntity>>

    @Query("SELECT * FROM tracker_episodes WHERE userId = :userId AND trackerId = :trackerId ORDER BY seasonNumber ASC, episodeNumber ASC")
    suspend fun getEpisodesList(userId: String, trackerId: String): List<TrackerEpisodeEntity>

    @Query("SELECT * FROM tracker_episodes WHERE userId = :userId AND trackerId = :trackerId AND seasonNumber = :season AND episodeNumber = :episode LIMIT 1")
    suspend fun getEpisode(userId: String, trackerId: String, season: Int, episode: Int): TrackerEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisode(episode: TrackerEpisodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodes(episodes: List<TrackerEpisodeEntity>)

    @Query("DELETE FROM tracker_episodes WHERE userId = :userId AND trackerId = :trackerId")
    suspend fun deleteEpisodesForTracker(userId: String, trackerId: String)

    @Query("DELETE FROM tracker_episodes WHERE userId = :userId")
    suspend fun clearAllEpisodes(userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TrackerPlaybackSessionEntity)

    @Query("SELECT * FROM tracker_sessions WHERE userId = :userId ORDER BY endedAtMs DESC")
    fun observeSessions(userId: String): Flow<List<TrackerPlaybackSessionEntity>>

    @Query("SELECT * FROM tracker_sessions WHERE userId = :userId ORDER BY endedAtMs DESC")
    suspend fun getAllSessionsList(userId: String): List<TrackerPlaybackSessionEntity>

    @Query("DELETE FROM tracker_sessions WHERE userId = :userId")
    suspend fun clearAllSessions(userId: String)

    @Query("SELECT * FROM tracker_mappings WHERE userId = :userId AND providerName = :providerName AND providerContentId = :providerContentId LIMIT 1")
    suspend fun getMapping(userId: String, providerName: String, providerContentId: String): TrackerIdentityMappingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMapping(mapping: TrackerIdentityMappingEntity)

    @Query("SELECT * FROM tracker_unmatched WHERE userId = :userId AND dismissed = 0 ORDER BY createdAt DESC")
    fun observeUnmatched(userId: String): Flow<List<TrackerUnmatchedActivityEntity>>

    @Query("SELECT COUNT(*) FROM tracker_unmatched WHERE userId = :userId AND dismissed = 0")
    fun observeUnmatchedCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnmatched(item: TrackerUnmatchedActivityEntity)

    @Query("UPDATE tracker_unmatched SET dismissed = 1 WHERE userId = :userId AND id = :id")
    suspend fun dismissUnmatched(userId: String, id: String)

    @Query("DELETE FROM tracker_unmatched WHERE userId = :userId AND id = :id")
    suspend fun deleteUnmatched(userId: String, id: String)

    @Query("SELECT * FROM tracker_sync_queue WHERE userId = :userId AND state IN ('PENDING', 'FAILED') ORDER BY createdAt ASC")
    suspend fun getPendingSyncItems(userId: String): List<TrackerSyncQueueEntity>

    @Query("SELECT COUNT(*) FROM tracker_sync_queue WHERE userId = :userId AND state IN ('PENDING', 'FAILED')")
    fun observePendingSyncCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncItem(item: TrackerSyncQueueEntity)

    @Query("UPDATE tracker_sync_queue SET state = :state, retryCount = :retryCount, lastError = :lastError, nextRetryAtMs = :nextRetryAtMs WHERE id = :id")
    suspend fun updateSyncItemState(id: String, state: String, retryCount: Int, lastError: String?, nextRetryAtMs: Long)

    @Query("DELETE FROM tracker_sync_queue WHERE id = :id")
    suspend fun deleteSyncItem(id: String)

    @Query("SELECT * FROM tracker_airing WHERE userId = :userId ORDER BY airingAtMs ASC")
    fun observeAiringSchedule(userId: String): Flow<List<TrackerAiringScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiringItems(items: List<TrackerAiringScheduleEntity>)

    @Query("DELETE FROM tracker_airing WHERE userId = :userId AND trackerId = :trackerId")
    suspend fun deleteAiringForTracker(userId: String, trackerId: String)

    @Transaction
    suspend fun deleteTrackerCompletely(userId: String, trackerId: String) {
        deleteEntryById(userId, trackerId)
        deleteEpisodesForTracker(userId, trackerId)
        deleteAiringForTracker(userId, trackerId)
    }

    @Transaction
    suspend fun clearUserTrackerLibrary(userId: String) {
        clearAllEntries(userId)
        clearAllEpisodes(userId)
        clearAllSessions(userId)
    }
}
