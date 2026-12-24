package com.sumanonline.sumanmovies.data.tracker

import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEpisodeEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerPlaybackSessionEntity
import com.sumanonline.sumanmovies.data.models.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerProgressEngineTest {
    @Test
    fun animeProgressSeparatesPartialPlaybackFromCompletedEpisodes() {
        val available = (1..12).toList()
        val partial = TrackerEpisodeEntity(
            userId = "u1", trackerId = "t1", seasonNumber = 1, episodeNumber = 10,
            watched = false, progressPercent = 35f
        )
        fun watched(count: Int, vararg rows: TrackerEpisodeEntity) =
            TrackerProgressEngine.animeWatchedNumbers("WATCHING", count, available, rows.toList())

        assertEquals((1..9).toSet(), watched(9))
        assertEquals((1..9).toSet(), watched(9, partial))
        assertEquals(setOf(10), watched(1, partial.copy(watched = true)))
        assertEquals(setOf(1, 2, 10), watched(3, partial.copy(watched = true)))
        assertTrue(watched(0, partial.copy(watched = true)).isEmpty())
        assertEquals(available.toSet(),
            TrackerProgressEngine.animeWatchedNumbers("COMPLETED", 0, available, emptyList()))
    }

    @Test
    fun masterAndOfflineSwitchesRespectCategorySettings() {
        val prefs = TrackerPreferences(autoTrackSeries = false, autoTrackOffline = false)
        assertFalse(prefs.allows(MediaType.SERIES, false))
        assertFalse(prefs.allows(MediaType.DRAMA, false))
        assertFalse(prefs.allows(MediaType.TV_CHANNEL, false))
        assertTrue(prefs.allows(MediaType.MOVIE, false))
        assertFalse(prefs.allows(MediaType.MOVIE, true))
        assertTrue(prefs.allows(MediaType.ANIME, false))
        assertFalse(prefs.copy(autoTrackAnime = false).allows(MediaType.ANIME, false))
        assertFalse(prefs.copy(autoTrackMovies = false).allows(MediaType.MOVIE, false))
        for (type in MediaType.entries) {
            assertFalse(prefs.copy(autoTrackEnabled = false).allows(type, false))
        }
    }

    @Test
    fun releaseSwitchesAreIndependentOfAutomaticTracking() {
        val prefs = TrackerPreferences(autoTrackEnabled = false, notifyAnimeReleases = false)
        assertTrue(prefs.notifies(TrackerCategory.SERIES.key))
        assertTrue(prefs.notifies(TrackerCategory.MOVIE.key))
        assertFalse(prefs.notifies(TrackerCategory.ANIME.key))
        assertFalse(prefs.copy(notifyNewEpisodes = false).notifies(TrackerCategory.SERIES.key))
        assertFalse(prefs.copy(notifyMovieReleases = false).notifies(TrackerCategory.MOVIE.key))
        assertFalse(prefs.notifies("UNKNOWN"))
    }

    @Test
    fun contiguousEpisodeCountStopsAtGap() {
        val episodes = listOf(1, 2, 3, 7).map { num ->
            TrackerEpisodeEntity(
                userId = "u1",
                trackerId = "t1",
                seasonNumber = 1,
                episodeNumber = num,
                watched = true
            )
        }
        assertEquals(3, TrackerProgressEngine.computeContiguousWatchedCount(episodes))
    }

    @Test
    fun ongoingSeriesBecomesCaughtUpNotCompleted() {
        val status = TrackerProgressEngine.resolveSeriesStatusAfterUpdate(
            currentStatus = TrackerStatus.WATCHING.key,
            airingStatus = "RELEASING",
            watchedEpisodes = 8,
            releasedEpisodes = 8,
            totalEpisodes = 12
        )
        assertEquals(TrackerStatus.CAUGHT_UP.key, status)
    }

    @Test
    fun finishedSeriesBecomesCompletedAtTotal() {
        val status = TrackerProgressEngine.resolveSeriesStatusAfterUpdate(
            currentStatus = TrackerStatus.WATCHING.key,
            airingStatus = "FINISHED",
            watchedEpisodes = 12,
            releasedEpisodes = 12,
            totalEpisodes = 12
        )
        assertEquals(TrackerStatus.COMPLETED.key, status)
    }

    @Test
    fun seekToEndIsRejectedAsFalseCompletion() {
        val completed = TrackerProgressEngine.isMeaningfulCompletion(
            uniqueWatchedMs = 10_000L,
            totalDurationMs = 7_200_000L,
            currentPositionMs = 7_150_000L,
            thresholdPercent = 90,
            minPlaybackSeconds = 30
        )
        assertFalse(completed)
    }

    @Test
    fun meaningfulPlaybackMarksComplete() {
        val completed = TrackerProgressEngine.isMeaningfulCompletion(
            uniqueWatchedMs = 6_600_000L,
            totalDurationMs = 7_200_000L,
            currentPositionMs = 6_700_000L,
            thresholdPercent = 90,
            minPlaybackSeconds = 30
        )
        assertTrue(completed)
    }

    @Test
    fun aniListStatusMappingMatchesPolicy() {
        assertEquals("PLANNING", TrackerStatus.toAniListStatus(TrackerStatus.WATCHLIST.key))
        assertEquals("CURRENT", TrackerStatus.toAniListStatus(TrackerStatus.WATCHING.key))
        assertEquals("CURRENT", TrackerStatus.toAniListStatus(TrackerStatus.CAUGHT_UP.key))
        assertEquals("REPEATING", TrackerStatus.toAniListStatus(TrackerStatus.REWATCHING.key))
        assertEquals(TrackerStatus.PAUSED.key, TrackerStatus.fromAniListStatus("PAUSED"))
    }

    @Test
    fun statisticsComputesTotalsAndStreaks() {
        val now = 1_766_400_000_000L
        val entries = listOf(
            TrackerEntryEntity(
                id = "m1",
                userId = "u1",
                canonicalKey = "tmdb_movie:1",
                category = TrackerCategory.MOVIE.key,
                title = "Interstellar",
                status = TrackerStatus.COMPLETED.key,
                runtimeMinutes = 169,
                personalRating = 9f,
                completedDateMs = now
            ),
            TrackerEntryEntity(
                id = "a1",
                userId = "u1",
                canonicalKey = "anilist:1",
                category = TrackerCategory.ANIME.key,
                title = "Frieren",
                status = TrackerStatus.WATCHING.key,
                watchedEpisodes = 14,
                totalEpisodes = 28,
                runtimeMinutes = 24,
                personalRating = 10f
            )
        )
        val sessions = listOf(
            TrackerPlaybackSessionEntity(
                id = "s1",
                userId = "u1",
                trackerId = "m1",
                category = TrackerCategory.MOVIE.key,
                uniqueWatchedMs = 10_000_000L,
                totalDurationMs = 10_140_000L,
                startedAtMs = now - 10_000_000L,
                endedAtMs = now
            )
        )
        val stats = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = null,
            timeFilter = TrackerStatsFilter.ALL_TIME,
            nowMs = now
        )
        assertEquals(1, stats.moviesCompleted)
        assertEquals(14, stats.episodesWatched)
        assertEquals(9.5f, stats.averageRating, 0.01f)
        assertEquals(30_300_000L, stats.totalWatchTimeMs)
        assertTrue(stats.isEstimatedWatchTime)
        assertTrue(stats.currentStreakDays >= 1)
    }

    @Test
    fun allTimeCombinesSessionsWithMoviesSeriesAndAnimeWithoutDoubleCounting() {
        val now = 1_766_400_000_000L
        val entries = listOf(
            TrackerEntryEntity(
                id = "m1",
                userId = "u1",
                canonicalKey = "tmdb_movie:1",
                category = TrackerCategory.MOVIE.key,
                title = "Inception",
                status = TrackerStatus.COMPLETED.key,
                runtimeMinutes = 148,
                watchedDurationMs = 8_000_000L,
                completedDateMs = now
            ),
            TrackerEntryEntity(
                id = "s1",
                userId = "u1",
                canonicalKey = "tmdb_tv:1",
                category = TrackerCategory.SERIES.key,
                title = "Severance",
                status = TrackerStatus.WATCHING.key,
                watchedEpisodes = 5,
                totalEpisodes = 9,
                runtimeMinutes = 50,
                watchedDurationMs = 300_000L
            ),
            TrackerEntryEntity(
                id = "a1",
                userId = "u1",
                canonicalKey = "anilist:10",
                category = TrackerCategory.ANIME.key,
                mediaFormat = "MOVIE",
                title = "Your Name",
                status = TrackerStatus.COMPLETED.key,
                runtimeMinutes = 107,
                completedDateMs = now
            ),
            TrackerEntryEntity(
                id = "a2",
                userId = "u1",
                canonicalKey = "anilist:20",
                category = TrackerCategory.ANIME.key,
                title = "Attack on Titan",
                status = TrackerStatus.COMPLETED.key,
                watchedEpisodes = 25,
                totalEpisodes = 25,
                runtimeMinutes = 24,
                rewatchCount = 1
            )
        )
        val sessions = listOf(
            TrackerPlaybackSessionEntity(
                id = "sess1",
                userId = "u1",
                trackerId = "m1",
                category = TrackerCategory.MOVIE.key,
                uniqueWatchedMs = 8_000_000L,
                totalDurationMs = 8_880_000L,
                startedAtMs = now - 8_000_000L,
                endedAtMs = now
            )
        )
        val stats = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = null,
            timeFilter = TrackerStatsFilter.ALL_TIME,
            nowMs = now
        )
        val expectedMs = (148L + 250L + 107L + 1200L) * 60_000L
        assertEquals(expectedMs, stats.totalWatchTimeMs)
        assertTrue(stats.isEstimatedWatchTime)

        val movieOnly = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = TrackerCategory.MOVIE,
            timeFilter = TrackerStatsFilter.ALL_TIME,
            nowMs = now
        )
        assertEquals(148L * 60_000L, movieOnly.totalWatchTimeMs)

        val seriesOnly = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = TrackerCategory.SERIES,
            timeFilter = TrackerStatsFilter.ALL_TIME,
            nowMs = now
        )
        assertEquals(250L * 60_000L, seriesOnly.totalWatchTimeMs)

        val animeOnly = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = TrackerCategory.ANIME,
            timeFilter = TrackerStatsFilter.ALL_TIME,
            nowMs = now
        )
        assertEquals((107L + 1200L) * 60_000L, animeOnly.totalWatchTimeMs)
    }

    @Test
    fun windowedFilterCountsSessionsAndWindowCompletionsWithoutOldSeries() {
        val now = 1_766_400_000_000L
        val oldMs = now - 30L * 24 * 60 * 60 * 1000L
        val entries = listOf(
            TrackerEntryEntity(
                id = "m_today",
                userId = "u1",
                canonicalKey = "tmdb_movie:2",
                category = TrackerCategory.MOVIE.key,
                title = "Dune",
                status = TrackerStatus.COMPLETED.key,
                runtimeMinutes = 155,
                completedDateMs = now
            ),
            TrackerEntryEntity(
                id = "s_old",
                userId = "u1",
                canonicalKey = "tmdb_tv:2",
                category = TrackerCategory.SERIES.key,
                title = "Long Show",
                status = TrackerStatus.WATCHING.key,
                watchedEpisodes = 100,
                runtimeMinutes = 45,
                startDateMs = oldMs,
                lastWatchedAtMs = now
            )
        )
        val sessions = listOf(
            TrackerPlaybackSessionEntity(
                id = "sess_ep",
                userId = "u1",
                trackerId = "s_old",
                category = TrackerCategory.SERIES.key,
                uniqueWatchedMs = 2_700_000L,
                totalDurationMs = 2_700_000L,
                startedAtMs = now - 2_700_000L,
                endedAtMs = now
            )
        )
        val todayStats = TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessions,
            categoryFilter = null,
            timeFilter = TrackerStatsFilter.TODAY,
            nowMs = now
        )
        assertEquals((155L * 60_000L) + 2_700_000L, todayStats.totalWatchTimeMs)
        assertTrue(todayStats.isEstimatedWatchTime)
    }
}
