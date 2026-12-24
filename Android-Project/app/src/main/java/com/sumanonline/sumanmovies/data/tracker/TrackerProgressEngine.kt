package com.sumanonline.sumanmovies.data.tracker

import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEpisodeEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerPlaybackSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import kotlin.math.abs

object TrackerProgressEngine {
    // AniList supplies a count. Explicit local completions can include out-of-order episodes.
    fun animeWatchedNumbers(
        status: String, count: Int, available: List<Int>, episodes: List<TrackerEpisodeEntity>
    ): Set<Int> {
        if (status == TrackerStatus.COMPLETED.key) return available.filter { it > 0 }.toSet()
        if (count <= 0) return emptySet()
        val explicit = episodes.asSequence().filter { it.watched && it.episodeNumber > 0 }
            .map { it.episodeNumber }.toSet()
        // Match the playback counter's treatment of out-of-order completions.
        // A smaller manual count supersedes stale local completion flags.
        if (explicit.size > count) return available.filter { it in 1..count }.toSet()
        var prefix = count
        for (number in explicit.sortedDescending()) {
            if (number <= prefix) break
            prefix--
        }
        return available.filter { it in 1..prefix || it in explicit }.toSet()
    }

    fun computeContiguousWatchedCount(episodes: List<TrackerEpisodeEntity>, seasonNumber: Int? = null): Int {
        val scoped = if (seasonNumber != null) {
            episodes.filter { it.seasonNumber == seasonNumber }
        } else {
            episodes
        }
        val watchedNumbers = scoped.filter { it.watched }.map { it.episodeNumber }.toSet()
        var contiguous = 0
        while (watchedNumbers.contains(contiguous + 1)) {
            contiguous++
        }
        return contiguous
    }

    fun computePercent(watched: Int, total: Int): Float {
        if (total <= 0) return 0f
        return ((watched.toFloat() / total.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    fun resolveSeriesStatusAfterUpdate(
        currentStatus: String,
        airingStatus: String,
        watchedEpisodes: Int,
        releasedEpisodes: Int,
        totalEpisodes: Int
    ): String {
        val isFinished = airingStatus.equals("FINISHED", ignoreCase = true) ||
            airingStatus.equals("Ended", ignoreCase = true) ||
            airingStatus.equals("Canceled", ignoreCase = true)
        val required = if (totalEpisodes > 0) totalEpisodes else releasedEpisodes
        return when {
            watchedEpisodes <= 0 -> if (currentStatus == TrackerStatus.COMPLETED.key || currentStatus == TrackerStatus.CAUGHT_UP.key) TrackerStatus.PLANNING.key else currentStatus
            isFinished && required > 0 && watchedEpisodes >= required -> {
                if (currentStatus == TrackerStatus.REWATCHING.key) TrackerStatus.REWATCHING.key else TrackerStatus.COMPLETED.key
            }
            !isFinished && releasedEpisodes > 0 && watchedEpisodes >= releasedEpisodes -> TrackerStatus.CAUGHT_UP.key
            else -> if (currentStatus == TrackerStatus.REWATCHING.key) TrackerStatus.REWATCHING.key else TrackerStatus.WATCHING.key
        }
    }

    fun isMeaningfulCompletion(
        uniqueWatchedMs: Long,
        totalDurationMs: Long,
        currentPositionMs: Long,
        thresholdPercent: Int,
        minPlaybackSeconds: Int
    ): Boolean {
        if (totalDurationMs <= 0L) return false
        val minRequiredMs = minOf(minPlaybackSeconds * 1000L, totalDurationMs / 2L)
        if (uniqueWatchedMs < minRequiredMs) return false
        val coveragePct = (uniqueWatchedMs.toDouble() / totalDurationMs.toDouble()) * 100.0
        val posPct = (currentPositionMs.toDouble() / totalDurationMs.toDouble()) * 100.0
        return coveragePct >= thresholdPercent.toDouble() && posPct >= (thresholdPercent - 10).coerceAtLeast(50).toDouble()
    }

    fun computeStatistics(
        entries: List<TrackerEntryEntity>,
        sessions: List<TrackerPlaybackSessionEntity>,
        categoryFilter: TrackerCategory?,
        timeFilter: TrackerStatsFilter,
        nowMs: Long = System.currentTimeMillis()
    ): TrackerStatistics {
        val filteredEntries = if (categoryFilter == null) entries else entries.filter {
            it.category.equals(categoryFilter.key, ignoreCase = true)
        }
        val windowStart = windowStartMs(timeFilter, nowMs)
        val filteredSessions = sessions.filter { s ->
            (categoryFilter == null || s.category.equals(categoryFilter.key, ignoreCase = true)) &&
                s.endedAtMs >= windowStart
        }

        val sessionWatchMs = filteredSessions.sumOf { it.uniqueWatchedMs }
        val estimatedWatchMs = if (sessionWatchMs > 0L) {
            sessionWatchMs
        } else {
            filteredEntries.sumOf { e ->
                when {
                    e.watchedDurationMs > 0L -> e.watchedDurationMs
                    e.category == TrackerCategory.MOVIE.key && e.status == TrackerStatus.COMPLETED.key -> e.runtimeMinutes * 60_000L
                    e.watchedEpisodes > 0 && e.runtimeMinutes > 0 -> e.watchedEpisodes * e.runtimeMinutes * 60_000L
                    else -> 0L
                }
            }
        }
        val isEstimated = sessionWatchMs <= 0L && estimatedWatchMs > 0L

        val moviesDone = filteredEntries.count { it.category == TrackerCategory.MOVIE.key && it.status == TrackerStatus.COMPLETED.key }
        val seriesDone = filteredEntries.count { it.category == TrackerCategory.SERIES.key && it.status == TrackerStatus.COMPLETED.key }
        val animeDone = filteredEntries.count { it.category == TrackerCategory.ANIME.key && it.status == TrackerStatus.COMPLETED.key }
        val epsWatched = filteredEntries
            .filter { it.category != TrackerCategory.MOVIE.key }
            .sumOf { it.watchedEpisodes }
        val rated = filteredEntries.mapNotNull { it.personalRating?.takeIf { r -> r > 0f } }
        val avgRating = if (rated.isNotEmpty()) (rated.sum() / rated.size) else 0f

        val zone = ZoneId.systemDefault()
        val activeDays = buildSet {
            filteredSessions.forEach { add(Instant.ofEpochMilli(it.endedAtMs).atZone(zone).toLocalDate()) }
            filteredEntries.forEach { e ->
                e.lastWatchedAtMs?.let { add(Instant.ofEpochMilli(it).atZone(zone).toLocalDate()) }
                e.completedDateMs?.let { add(Instant.ofEpochMilli(it).atZone(zone).toLocalDate()) }
            }
        }.sorted()

        val (currentStreak, bestStreak) = computeStreaks(activeDays, Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate())

        val weeklyMs = LongArray(7)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val labels = (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        }
        for (s in filteredSessions) {
            val d = Instant.ofEpochMilli(s.endedAtMs).atZone(zone).toLocalDate()
            val diff = java.time.temporal.ChronoUnit.DAYS.between(d, today).toInt()
            if (diff in 0..6) {
                weeklyMs[6 - diff] += s.uniqueWatchedMs
            }
        }
        val weeklyHours = weeklyMs.map { it / 3_600_000f }

        val genreCounts = mutableMapOf<String, Int>()
        filteredEntries.forEach { e ->
            e.genresCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { g ->
                genreCounts[g] = (genreCounts[g] ?: 0) + 1
            }
        }
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }

        return TrackerStatistics(
            totalWatchTimeMs = estimatedWatchMs,
            isEstimatedWatchTime = isEstimated,
            episodesWatched = epsWatched,
            averageRating = avgRating,
            moviesCompleted = moviesDone,
            seriesCompleted = seriesDone,
            animeCompleted = animeDone,
            totalCompleted = moviesDone + seriesDone + animeDone,
            watchingCount = filteredEntries.count { it.status == TrackerStatus.WATCHING.key || it.status == TrackerStatus.CAUGHT_UP.key },
            planningCount = filteredEntries.count { it.status == TrackerStatus.PLANNING.key },
            watchlistCount = filteredEntries.count { it.inWatchlist },
            rewatchCount = filteredEntries.sumOf { it.rewatchCount },
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            weeklyHours = weeklyHours,
            weeklyLabels = labels,
            topGenres = topGenres
        )
    }

    private fun computeStreaks(sortedDays: List<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (sortedDays.isEmpty()) return 0 to 0
        var best = 1
        var run = 1
        for (i in 1 until sortedDays.size) {
            val gap = java.time.temporal.ChronoUnit.DAYS.between(sortedDays[i - 1], sortedDays[i])
            if (gap == 1L) {
                run++
                if (run > best) best = run
            } else if (gap > 1L) {
                run = 1
            }
        }
        val lastDay = sortedDays.last()
        val gapToToday = abs(java.time.temporal.ChronoUnit.DAYS.between(lastDay, today))
        var current = 0
        if (gapToToday <= 1L) {
            current = 1
            for (i in sortedDays.size - 1 downTo 1) {
                if (java.time.temporal.ChronoUnit.DAYS.between(sortedDays[i - 1], sortedDays[i]) == 1L) {
                    current++
                } else {
                    break
                }
            }
        }
        return current to best
    }

    private fun windowStartMs(filter: TrackerStatsFilter, nowMs: Long): Long {
        if (filter == TrackerStatsFilter.ALL_TIME) return 0L
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return when (filter) {
            TrackerStatsFilter.TODAY -> cal.timeInMillis
            TrackerStatsFilter.THIS_WEEK -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            TrackerStatsFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            TrackerStatsFilter.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.timeInMillis
            }
            TrackerStatsFilter.ALL_TIME -> 0L
        }
    }
}
