package com.sumanonline.sumanmovies.data.tracker

import com.sumanonline.sumanmovies.data.models.MediaType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PlaybackTrackingCoordinator(private val repository: TrackerRepository) {
    // Each player owns its session. Serialize snapshots even after the player is released.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val commits = kotlinx.coroutines.channels.Channel<suspend () -> Unit>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    init {
        scope.launch {
            for (commit in commits) {
                try { commit() } catch (error: Exception) {
                    android.util.Log.w("Tracker", "Playback update failed: ${error.javaClass.simpleName}")
                }
            }
        }
    }

    data class Source(
        val provider: String, val id: String, val title: String, val type: MediaType,
        val tmdb: Int?, val anime: Int?, val season: Int, val episode: Int,
        val offline: Boolean, val poster: String?
    )

    inner class PlayerSession {
        private var source: Source? = null
        private var owner = ""
        private var sessionId = ""
        private var lastTime = 0L
        private var position = 0L
        private var duration = 0L
        private var watched = 0L
        private var committed = 0L
        private var playing = false
        private val intervals = java.util.TreeMap<Long, Long>()

        fun sample(next: Source, pos: Long, length: Long, running: Boolean) {
            val uid = repository.currentUserId()
            if (owner != uid) clear()
            if (source?.let { it.id != next.id || it.season != next.season || it.episode != next.episode ||
                    it.offline != next.offline || it.type != next.type } == true) finish()
            if (!repository.preferencesManager.state.value.allows(next.type, next.offline) ||
                next.id.isBlank() || next.provider.lowercase() in excluded ||
                next.id.substringBefore(':').lowercase() in excluded || preview.containsMatchIn(next.title)) {
                clear()
                return
            }
            if (source == null) sessionId = java.util.UUID.randomUUID().toString()
            source = next
            owner = uid
            val now = android.os.SystemClock.elapsedRealtime()
            if (length > 0) duration = length
            val elapsed = now - lastTime
            // Reject discontinuities and merge replayed ranges instead of counting seeks or stalls.
            if (playing && elapsed in 1..5000L && pos - position in 1..(elapsed * 4 + 350)) {
                var start = position
                var end = pos
                val previous = intervals.floorEntry(start)
                if (previous != null && previous.value >= start) start = previous.key
                while (true) {
                    val range = intervals.ceilingEntry(start) ?: break
                    if (range.key > end) break
                    watched -= range.value - range.key
                    end = maxOf(end, range.value)
                    intervals.remove(range.key)
                }
                intervals[start] = end
                watched += end - start
            }
            lastTime = now
            position = pos.coerceAtLeast(0)
            if (!running || watched - committed >= 30_000L) flush()
            playing = running
        }

        private fun flush() {
            val item = source ?: return
            val threshold = repository.preferencesManager.state.value.minPlaybackSeconds * 1000L
            if (watched <= committed || watched < if (duration > 0) minOf(threshold, duration / 2) else threshold) return
            val amount = watched
            val pos = position
            val length = duration
            val user = owner
            val id = sessionId
            committed = watched
            commits.trySend {
                repository.recordVerifiedPlayback(item.provider, item.id, item.title, item.type,
                    item.tmdb, item.anime, item.season, item.episode, pos, amount, length,
                    item.offline, item.poster, id, user)
            }
        }

        fun pause() {
            flush()
            playing = false
        }

        fun finish() {
            flush()
            clear()
        }

        private fun clear() {
            source = null
            intervals.clear()
            playing = false
            duration = 0
            watched = 0
            committed = 0
        }
    }

    private val excluded = setOf("japanjav", "kissjav", "xprimehub")
    private val preview = Regex("(?i)\\b(trailer|teaser)\\b")
}

internal fun TrackerPreferences.allows(type: MediaType, offline: Boolean): Boolean =
    autoTrackEnabled && (!offline || autoTrackOffline) && when (type) {
        MediaType.MOVIE -> autoTrackMovies
        MediaType.SERIES, MediaType.DRAMA -> autoTrackSeries
        MediaType.ANIME -> autoTrackAnime
        MediaType.TV_CHANNEL -> false
    }
