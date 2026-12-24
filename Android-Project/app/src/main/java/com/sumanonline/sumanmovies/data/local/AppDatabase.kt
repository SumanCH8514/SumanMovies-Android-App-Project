package com.sumanonline.sumanmovies.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sumanonline.sumanmovies.data.local.dao.DownloadDao
import com.sumanonline.sumanmovies.data.local.dao.FavoriteDao
import com.sumanonline.sumanmovies.data.local.dao.WatchHistoryDao
import com.sumanonline.sumanmovies.data.local.entities.DownloadEntity
import com.sumanonline.sumanmovies.data.local.entities.FavoriteEntity
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerAiringScheduleEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerDao
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEpisodeEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerIdentityMappingEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerPlaybackSessionEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerSyncQueueEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerUnmatchedActivityEntity

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE watch_history ADD COLUMN backdropUrl TEXT")
        db.execSQL("ALTER TABLE watch_history ADD COLUMN stillUrl TEXT")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE watch_history ADD COLUMN providerName TEXT")
        db.execSQL("ALTER TABLE watch_history ADD COLUMN providerDataType TEXT")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_entries (
                id TEXT NOT NULL PRIMARY KEY,
                userId TEXT NOT NULL,
                canonicalKey TEXT NOT NULL,
                category TEXT NOT NULL,
                mediaFormat TEXT NOT NULL,
                tmdbId INTEGER,
                anilistId INTEGER,
                malId INTEGER,
                imdbId TEXT,
                title TEXT NOT NULL,
                originalTitle TEXT NOT NULL,
                posterUrl TEXT,
                backdropUrl TEXT,
                overview TEXT NOT NULL,
                genresCsv TEXT NOT NULL,
                releaseYear TEXT NOT NULL,
                releaseDate TEXT NOT NULL,
                airingStatus TEXT NOT NULL,
                runtimeMinutes INTEGER NOT NULL,
                status TEXT NOT NULL,
                inWatchlist INTEGER NOT NULL,
                totalSeasons INTEGER NOT NULL,
                totalEpisodes INTEGER NOT NULL,
                releasedEpisodes INTEGER NOT NULL,
                watchedEpisodes INTEGER NOT NULL,
                currentSeason INTEGER NOT NULL,
                currentEpisode INTEGER NOT NULL,
                progressPercent REAL NOT NULL,
                watchedDurationMs INTEGER NOT NULL,
                totalDurationMs INTEGER NOT NULL,
                personalRating REAL,
                notes TEXT NOT NULL,
                startDateMs INTEGER,
                completedDateMs INTEGER,
                lastWatchedAtMs INTEGER,
                rewatchCount INTEGER NOT NULL,
                anilistEntryId INTEGER,
                syncStatus TEXT NOT NULL,
                nextAiringEpisode INTEGER,
                nextAiringAtMs INTEGER,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                metadataUpdatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tracker_entries_userId_canonicalKey ON tracker_entries (userId, canonicalKey)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_entries_userId_category_status_updatedAt ON tracker_entries (userId, category, status, updatedAt)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_entries_userId_inWatchlist ON tracker_entries (userId, inWatchlist)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_entries_tmdbId ON tracker_entries (tmdbId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_entries_anilistId ON tracker_entries (anilistId)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_episodes (
                userId TEXT NOT NULL,
                trackerId TEXT NOT NULL,
                seasonNumber INTEGER NOT NULL,
                episodeNumber INTEGER NOT NULL,
                title TEXT NOT NULL,
                thumbnailUrl TEXT,
                airDate TEXT NOT NULL,
                runtimeMinutes INTEGER NOT NULL,
                watched INTEGER NOT NULL,
                progressPercent REAL NOT NULL,
                positionMs INTEGER NOT NULL,
                durationMs INTEGER NOT NULL,
                watchedAtMs INTEGER,
                notes TEXT NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(userId, trackerId, seasonNumber, episodeNumber)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_episodes_userId_trackerId ON tracker_episodes (userId, trackerId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_episodes_userId_watched_watchedAtMs ON tracker_episodes (userId, watched, watchedAtMs)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_sessions (
                id TEXT NOT NULL PRIMARY KEY,
                userId TEXT NOT NULL,
                trackerId TEXT NOT NULL,
                category TEXT NOT NULL,
                seasonNumber INTEGER NOT NULL,
                episodeNumber INTEGER NOT NULL,
                uniqueWatchedMs INTEGER NOT NULL,
                totalDurationMs INTEGER NOT NULL,
                isEstimated INTEGER NOT NULL,
                completedEvent INTEGER NOT NULL,
                isRewatch INTEGER NOT NULL,
                startedAtMs INTEGER NOT NULL,
                endedAtMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_sessions_userId_trackerId ON tracker_sessions (userId, trackerId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_sessions_userId_endedAtMs ON tracker_sessions (userId, endedAtMs)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_mappings (
                userId TEXT NOT NULL,
                providerName TEXT NOT NULL,
                providerContentId TEXT NOT NULL,
                trackerId TEXT NOT NULL,
                category TEXT NOT NULL,
                tmdbId INTEGER,
                anilistId INTEGER,
                episodeOffset INTEGER NOT NULL,
                confidence REAL NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(userId, providerName, providerContentId)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_unmatched (
                id TEXT NOT NULL PRIMARY KEY,
                userId TEXT NOT NULL,
                providerName TEXT NOT NULL,
                providerContentId TEXT NOT NULL,
                title TEXT NOT NULL,
                categoryHint TEXT NOT NULL,
                seasonNumber INTEGER NOT NULL,
                episodeNumber INTEGER NOT NULL,
                watchedMs INTEGER NOT NULL,
                durationMs INTEGER NOT NULL,
                dismissed INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_unmatched_userId_dismissed ON tracker_unmatched (userId, dismissed)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_sync_queue (
                id TEXT NOT NULL PRIMARY KEY,
                userId TEXT NOT NULL,
                target TEXT NOT NULL,
                trackerId TEXT NOT NULL,
                anilistId INTEGER,
                operation TEXT NOT NULL,
                payloadJson TEXT NOT NULL,
                state TEXT NOT NULL,
                retryCount INTEGER NOT NULL,
                lastError TEXT,
                nextRetryAtMs INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_sync_queue_userId_state_nextRetryAtMs ON tracker_sync_queue (userId, state, nextRetryAtMs)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracker_airing (
                trackerId TEXT NOT NULL,
                userId TEXT NOT NULL,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                posterUrl TEXT,
                seasonNumber INTEGER NOT NULL,
                episodeNumber INTEGER NOT NULL,
                episodeTitle TEXT NOT NULL,
                airingAtMs INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY(trackerId, seasonNumber, episodeNumber)
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        WatchHistoryEntity::class,
        FavoriteEntity::class,
        DownloadEntity::class,
        TrackerEntryEntity::class,
        TrackerEpisodeEntity::class,
        TrackerPlaybackSessionEntity::class,
        TrackerIdentityMappingEntity::class,
        TrackerUnmatchedActivityEntity::class,
        TrackerSyncQueueEntity::class,
        TrackerAiringScheduleEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchHistoryDao(): WatchHistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun downloadDao(): DownloadDao
    abstract fun trackerDao(): TrackerDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sumanmovies.db"
                ).addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration()
                    .build().also { instance = it }
            }
        }
    }
}
