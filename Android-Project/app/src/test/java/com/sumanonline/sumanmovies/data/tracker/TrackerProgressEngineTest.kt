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
        assertTrue(stats.currentStreakDays >= 1)
    }
}
