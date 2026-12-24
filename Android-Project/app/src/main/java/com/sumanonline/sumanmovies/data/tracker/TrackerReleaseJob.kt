package com.sumanonline.sumanmovies.data.tracker

import android.Manifest
import android.app.*
import android.app.job.*
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.sumanonline.sumanmovies.MainActivity
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val DAY = 86_400_000L

internal fun TrackerPreferences.notifies(category: String) = when (category) {
    "MOVIE" -> notifyMovieReleases
    "SERIES" -> notifyNewEpisodes
    "ANIME" -> notifyAnimeReleases
    else -> false
}

class TrackerReleaseJob : JobService() {
    companion object {
        const val OPEN = "com.sumanonline.sumanmovies.TRACKER_RELEASE"
        private const val JOB = 72631
        private val channels = mapOf("MOVIE" to "Upcoming movies", "SERIES" to "New series episodes",
            "ANIME" to "New anime releases")

        fun schedule(app: SumanMoviesApp) {
            val manager = app.getSystemService(NotificationManager::class.java) ?: return
            val scheduler = app.getSystemService(JobScheduler::class.java) ?: return
            val prefs = app.trackerPreferencesManager.state.value
            channels.forEach { (category, name) ->
                manager.createNotificationChannel(NotificationChannel("tracker_$category", name,
                    NotificationManager.IMPORTANCE_DEFAULT))
            }
            if (channels.keys.none { prefs.notifies(it) }) {
                scheduler.cancel(JOB)
            } else if (scheduler.getPendingJob(JOB) == null) {
                scheduler.schedule(JobInfo.Builder(JOB, ComponentName(app, TrackerReleaseJob::class.java))
                    .setPeriodic(3 * 60 * 60 * 1000L)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true).build())
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        running = scope.launch {
            try {
                withContext(Dispatchers.IO) { checkReleases(application as SumanMoviesApp) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Tracker", "Release check failed: ${e.javaClass.simpleName}")
            } finally {
                if (isActive) jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun checkReleases(app: SumanMoviesApp) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (!manager.areNotificationsEnabled()) return
        val dao = app.database.trackerDao()
        val user = app.trackerRepository.currentUserId()
        val prefs = app.trackerPreferencesManager.state
        val store = getSharedPreferences("tracker_release_checks", MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val entries = dao.getAllEntriesList(user).filter {
            prefs.value.notifies(it.category) && it.status != TrackerStatus.DROPPED.key &&
                (it.status != TrackerStatus.COMPLETED.key || it.category == "SERIES") &&
                manager.getNotificationChannel("tracker_${it.category}")?.importance != NotificationManager.IMPORTANCE_NONE
        }

        suspend fun post(entry: TrackerEntryEntity, event: String, message: String) {
            currentCoroutineContext().ensureActive()
            val key = "$user:${entry.canonicalKey}"
            if (store.getString(key, null) == event || dao.getEntryById(user, entry.id) == null ||
                app.trackerRepository.currentUserId() != user || !prefs.value.notifies(entry.category)) return
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val intent = Intent(this, MainActivity::class.java).setAction(OPEN)
                .putExtra("trackerId", entry.id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val tap = PendingIntent.getActivity(this, entry.id.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = Notification.Builder(this, "tracker_${entry.category}")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(entry.title).setContentText(message)
                .setContentIntent(tap).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build()
            manager.notify(entry.id, JOB, notification)
            store.edit().putString(key, event).apply()
        }

        // Bound requests per run and rotate through larger libraries.
        suspend fun <T> scan(items: List<T>, key: String, limit: Int, action: suspend (T) -> Unit) {
            if (items.isEmpty()) return
            val cursor = "$user:cursor:$key"
            val start = store.getInt(cursor, 0) % items.size
            repeat(minOf(items.size, limit)) { offset ->
                val index = (start + offset) % items.size
                delay(350)
                if (app.trackerRepository.currentUserId() != user) return
                try {
                    action(items[index])
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("Tracker", "Skipped release check: ${e.javaClass.simpleName}")
                }
                store.edit().putInt(cursor, index + 1).apply()
            }
        }

        suspend fun movie(entry: TrackerEntryEntity, date: LocalDate) {
            when (ChronoUnit.DAYS.between(today, date)) {
                1L -> post(entry, date.toString(), "Releases tomorrow")
                0L -> post(entry, date.toString(), "Releases today")
            }
        }
        val missing = mutableListOf<TrackerEntryEntity>()
        for (entry in entries.filter { it.category == "MOVIE" }) {
            val date = runCatching { LocalDate.parse(entry.releaseDate) }.getOrNull()
            if (date != null) movie(entry, date)
            else if (entry.tmdbId != null && entry.releaseYear.toIntOrNull()?.let { it < today.year } != true) missing.add(entry)
        }
        scan(missing, "movies", 12) { entry ->
            val key = "movieDate:${entry.tmdbId}"
            val raw = store.getString(key, null) ?: app.tmdbRepository.movieRelease(requireNotNull(entry.tmdbId))
            if (!raw.isNullOrBlank()) {
                val date = LocalDate.parse(raw)
                if (date.isBefore(today)) store.edit().putString(key, raw).apply()
                movie(entry, date)
            }
        }
        val anime = entries.filter { it.category == "ANIME" && !it.airingStatus.equals("FINISHED", true) }
        scan(anime.chunked(25), "anime", 8) { batch ->
            val releases = app.aniListTrackerApi.recentEpisodes(batch.mapNotNull { it.anilistId },
                (now - DAY * 2) / 1000, now / 1000)
            for (entry in batch) {
                val scheduled = entry.nextAiringEpisode?.takeIf { (entry.nextAiringAtMs ?: 0L) in (now - DAY * 2)..now }
                val ep = entry.anilistId?.let { releases[it] } ?: scheduled ?: continue
                if (ep > entry.watchedEpisodes && dao.getEpisode(user, entry.id, 1, ep)?.watched != true) {
                    post(entry, "anime:$ep", "Episode $ep has aired")
                }
            }
        }
        scan(entries.filter { it.category == "SERIES" && it.tmdbId != null &&
            !(it.airingStatus.equals("Ended", true) && it.status == TrackerStatus.COMPLETED.key) }, "series", 40) { entry ->
            val ep = app.tmdbRepository.latestEpisode(requireNotNull(entry.tmdbId)) ?: return@scan
            val date = ep.airDate?.let { LocalDate.parse(it) } ?: return@scan
            if (ChronoUnit.DAYS.between(date, today) !in 0L..2L || ep.seasonNumber < 1 || ep.episodeNumber < 1) return@scan
            if (dao.getEpisode(user, entry.id, ep.seasonNumber, ep.episodeNumber)?.watched == true) return@scan
            val code = "S${ep.seasonNumber} E${ep.episodeNumber}"
            post(entry, code, "New episode · $code")
        }
    }
}
