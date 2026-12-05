package com.sumanonline.sumanmovies.tv.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY lastWatchedTimestamp DESC")
    fun getAllHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history ORDER BY lastWatchedTimestamp DESC")
    suspend fun getAllHistoryList(): List<WatchHistoryEntity>

    @Query("SELECT * FROM watch_history WHERE isCompleted = 0 ORDER BY lastWatchedTimestamp DESC")
    fun getContinueWatching(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE isCompleted = 1 ORDER BY lastWatchedTimestamp DESC")
    fun getCompleted(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE id = :id LIMIT 1")
    suspend fun getProgress(id: String): WatchHistoryEntity?

    @Query("SELECT * FROM watch_history WHERE mediaId = :mediaId ORDER BY lastWatchedTimestamp DESC LIMIT 1")
    suspend fun getLatestProgressForMedia(mediaId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entity: WatchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<WatchHistoryEntity>)

    @Query("UPDATE watch_history SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun setCompleted(id: String, isCompleted: Boolean)

    @Query("UPDATE watch_history SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun markCompleted(id: String, isCompleted: Boolean)

    @Query("DELETE FROM watch_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM watch_history WHERE isCompleted = 0")
    suspend fun clearContinueWatching()

    @Query("DELETE FROM watch_history WHERE (mediaId = :mediaId OR id = :id OR mediaId = :id) AND isCompleted = 0")
    suspend fun deleteContinueWatchingByMedia(id: String, mediaId: String)

    @Query("UPDATE watch_history SET isCompleted = 1 WHERE (id = :id OR mediaId = :mediaId OR mediaId = :id) AND isCompleted = 0")
    suspend fun markMediaCompleted(id: String, mediaId: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}
