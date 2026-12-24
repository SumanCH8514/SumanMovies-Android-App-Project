package com.sumanonline.sumanmovies.data.tracker

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.sumanonline.sumanmovies.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.data.local.tracker.TrackerDao
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirestoreTrackerSyncManager(
    private val trackerDao: TrackerDao,
    private val googleAuthManager: GoogleAuthManager
) {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private fun signedInUid(): String? = googleAuthManager.currentUser.value?.uid?.takeIf { it.isNotBlank() }

    private fun sanitizeDocId(raw: String): String {
        return raw.replace(Regex("""[^a-zA-Z0-9_\-:.]"""), "_").take(180).ifBlank { "entry" }
    }

    suspend fun pushEntry(entry: TrackerEntryEntity): Boolean = withContext(Dispatchers.IO) {
        val uid = signedInUid() ?: return@withContext false
        if (entry.userId != uid) return@withContext false
        runCatching {
            val payload = entryToMap(uid, entry)
            firestore.collection("users")
                .document(uid)
                .collection("tracker_entries")
                .document(sanitizeDocId(entry.canonicalKey))
                .set(payload, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteEntry(canonicalKey: String): Boolean = withContext(Dispatchers.IO) {
        val uid = signedInUid() ?: return@withContext false
        runCatching {
            firestore.collection("users")
                .document(uid)
                .collection("tracker_entries")
                .document(sanitizeDocId(canonicalKey))
                .delete()
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncAllTwoWay(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val uid = signedInUid() ?: return@withContext (0 to 0)
        val col = firestore.collection("users").document(uid).collection("tracker_entries")
        val remoteDocs = runCatching { col.get().await().documents }.getOrElse { return@withContext (0 to 0) }
        val localEntries = trackerDao.getAllEntriesList(uid)
        val localByKey = localEntries.associateBy { it.canonicalKey }
        val remoteByKey = mutableMapOf<String, TrackerEntryEntity>()
        var pulled = 0
        var pushed = 0

        for (doc in remoteDocs) {
            val remote = mapToEntry(uid, doc.data ?: continue) ?: continue
            remoteByKey[remote.canonicalKey] = remote
            val local = localByKey[remote.canonicalKey]
            if (local == null || remote.updatedAt > local.updatedAt) {
                trackerDao.upsertEntry(remote.copy(id = local?.id ?: remote.id))
                pulled++
            }
        }

        val toPush = localEntries.filter { local ->
            val remote = remoteByKey[local.canonicalKey]
            remote == null || local.updatedAt > remote.updatedAt
        }
        for (chunk in toPush.chunked(200)) {
            runCatching {
                val batch = firestore.batch()
                for (entry in chunk) {
                    val ref = col.document(sanitizeDocId(entry.canonicalKey))
                    batch.set(ref, entryToMap(uid, entry), SetOptions.merge())
                }
                batch.commit().await()
                pushed += chunk.size
            }
        }
        pushed to pulled
    }

    private fun entryToMap(uid: String, e: TrackerEntryEntity): Map<String, Any> {
        val map = HashMap<String, Any>()
        map["uid"] = uid
        map["id"] = e.id.take(200)
        map["canonicalKey"] = e.canonicalKey.take(300)
        map["category"] = e.category
        if (e.mediaFormat.isNotBlank()) map["mediaFormat"] = e.mediaFormat.take(40)
        e.tmdbId?.let { if (it >= 0) map["tmdbId"] = it }
        e.anilistId?.let { if (it >= 0) map["anilistId"] = it }
        e.malId?.let { if (it >= 0) map["malId"] = it }
        e.imdbId?.takeIf { it.isNotBlank() }?.let { map["imdbId"] = it.take(40) }
        map["title"] = e.title.ifBlank { "Untitled" }.take(300)
        if (e.originalTitle.isNotBlank()) map["originalTitle"] = e.originalTitle.take(300)
        e.posterUrl?.takeIf { it.isNotBlank() }?.let { map["posterUrl"] = it.take(1000) }
        e.backdropUrl?.takeIf { it.isNotBlank() }?.let { map["backdropUrl"] = it.take(1000) }
        if (e.overview.isNotBlank()) map["overview"] = e.overview.take(4000)
        if (e.genresCsv.isNotBlank()) map["genresCsv"] = e.genresCsv.take(400)
        if (e.releaseYear.isNotBlank()) map["releaseYear"] = e.releaseYear.take(16)
        if (e.releaseDate.isNotBlank()) map["releaseDate"] = e.releaseDate.take(40)
        if (e.airingStatus.isNotBlank()) map["airingStatus"] = e.airingStatus.take(40)
        map["runtimeMinutes"] = e.runtimeMinutes.coerceAtLeast(0)
        map["status"] = e.status
        map["inWatchlist"] = e.inWatchlist
        map["totalSeasons"] = e.totalSeasons.coerceAtLeast(0)
        map["totalEpisodes"] = e.totalEpisodes.coerceAtLeast(0)
        map["releasedEpisodes"] = e.releasedEpisodes.coerceAtLeast(0)
        map["watchedEpisodes"] = e.watchedEpisodes.coerceAtLeast(0)
        map["currentSeason"] = e.currentSeason.coerceAtLeast(0)
        map["currentEpisode"] = e.currentEpisode.coerceAtLeast(0)
        map["progressPercent"] = e.progressPercent.coerceIn(0f, 100f).toDouble()
        map["watchedDurationMs"] = e.watchedDurationMs.coerceAtLeast(0L)
        map["totalDurationMs"] = e.totalDurationMs.coerceAtLeast(0L)
        e.personalRating?.let { if (it in 0f..10f) map["personalRating"] = it.toDouble() }
        if (e.notes.isNotBlank()) map["notes"] = e.notes.take(4000)
        e.startDateMs?.let { if (it >= 0L) map["startDateMs"] = it }
        e.completedDateMs?.let { if (it >= 0L) map["completedDateMs"] = it }
        e.lastWatchedAtMs?.let { if (it >= 0L) map["lastWatchedAtMs"] = it }
        map["rewatchCount"] = e.rewatchCount.coerceAtLeast(0)
        e.anilistEntryId?.let { if (it >= 0) map["anilistEntryId"] = it }
        if (e.syncStatus.isNotBlank()) map["syncStatus"] = e.syncStatus.take(24)
        e.nextAiringEpisode?.let { if (it >= 0) map["nextAiringEpisode"] = it }
        e.nextAiringAtMs?.let { if (it >= 0L) map["nextAiringAtMs"] = it }
        map["createdAt"] = e.createdAt.coerceAtLeast(0L)
        map["updatedAt"] = e.updatedAt.coerceAtLeast(0L)
        return map
    }

    private fun mapToEntry(uid: String, data: Map<String, Any>): TrackerEntryEntity? {
        val canonicalKey = (data["canonicalKey"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: canonicalKey
        val category = (data["category"] as? String)?.takeIf { it in setOf("MOVIE", "SERIES", "ANIME") } ?: "MOVIE"
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val status = (data["status"] as? String)?.takeIf { it.isNotBlank() } ?: "PLANNING"
        return TrackerEntryEntity(
            id = id,
            userId = uid,
            canonicalKey = canonicalKey,
            category = category,
            mediaFormat = (data["mediaFormat"] as? String).orEmpty(),
            tmdbId = (data["tmdbId"] as? Number)?.toInt(),
            anilistId = (data["anilistId"] as? Number)?.toInt(),
            malId = (data["malId"] as? Number)?.toInt(),
            imdbId = data["imdbId"] as? String,
            title = title,
            originalTitle = (data["originalTitle"] as? String).orEmpty(),
            posterUrl = data["posterUrl"] as? String,
            backdropUrl = data["backdropUrl"] as? String,
            overview = (data["overview"] as? String).orEmpty(),
            genresCsv = (data["genresCsv"] as? String).orEmpty(),
            releaseYear = (data["releaseYear"] as? String).orEmpty(),
            releaseDate = (data["releaseDate"] as? String).orEmpty(),
            airingStatus = (data["airingStatus"] as? String).orEmpty(),
            runtimeMinutes = (data["runtimeMinutes"] as? Number)?.toInt() ?: 0,
            status = status,
            inWatchlist = (data["inWatchlist"] as? Boolean) ?: false,
            totalSeasons = (data["totalSeasons"] as? Number)?.toInt() ?: 0,
            totalEpisodes = (data["totalEpisodes"] as? Number)?.toInt() ?: 0,
            releasedEpisodes = (data["releasedEpisodes"] as? Number)?.toInt() ?: 0,
            watchedEpisodes = (data["watchedEpisodes"] as? Number)?.toInt() ?: 0,
            currentSeason = (data["currentSeason"] as? Number)?.toInt() ?: 1,
            currentEpisode = (data["currentEpisode"] as? Number)?.toInt() ?: 0,
            progressPercent = ((data["progressPercent"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 100f),
            watchedDurationMs = (data["watchedDurationMs"] as? Number)?.toLong() ?: 0L,
            totalDurationMs = (data["totalDurationMs"] as? Number)?.toLong() ?: 0L,
            personalRating = (data["personalRating"] as? Number)?.toFloat(),
            notes = (data["notes"] as? String).orEmpty(),
            startDateMs = (data["startDateMs"] as? Number)?.toLong(),
            completedDateMs = (data["completedDateMs"] as? Number)?.toLong(),
            lastWatchedAtMs = (data["lastWatchedAtMs"] as? Number)?.toLong(),
            rewatchCount = (data["rewatchCount"] as? Number)?.toInt() ?: 0,
            anilistEntryId = (data["anilistEntryId"] as? Number)?.toInt(),
            syncStatus = (data["syncStatus"] as? String) ?: "LOCAL",
            nextAiringEpisode = (data["nextAiringEpisode"] as? Number)?.toInt(),
            nextAiringAtMs = (data["nextAiringAtMs"] as? Number)?.toLong(),
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }
}
