package com.sumanonline.sumanmovies.data.tracker

import com.sumanonline.sumanmovies.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.data.local.dao.WatchHistoryDao
import com.sumanonline.sumanmovies.data.local.tracker.TrackerAiringScheduleEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerDao
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEpisodeEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerIdentityMappingEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerPlaybackSessionEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerSyncQueueEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerUnmatchedActivityEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.anilist.AniListAuthManager
import com.sumanonline.sumanmovies.data.remote.anilist.AniListTrackerApi
import com.sumanonline.sumanmovies.data.remote.tmdb.TmdbRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class TrackerRepository(
    private val trackerDao: TrackerDao,
    private val watchHistoryDao: WatchHistoryDao,
    private val tmdbRepository: TmdbRepository,
    val aniListApi: AniListTrackerApi,
    val aniListAuthManager: AniListAuthManager,
    private val googleAuthManager: GoogleAuthManager,
    val preferencesManager: TrackerPreferencesManager,
    private val cloudSync: FirestoreTrackerSyncManager? = null
) {
    private val runtimeBackfillAttempted = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val autoResolveMissCache = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val autoResolveCacheTtlMs = 10 * 60 * 1000L
    private val autoResolveMinScore = 0.78

    private val explicitProviderKeys = setOf(
        "xprimehub",
        "japanjav",
        "kissjav",
        "koreajav",
        "comicland",
        "xmela",
        "kantotero",
        "hentaimama",
        "mmsbunny"
    )

    private fun isExplicitContent(providerName: String?, contentId: String? = null): Boolean {
        val cleanProvider = providerName.orEmpty().trim().lowercase()
            .replace(Regex("[^a-z0-9]"), "")
        if (cleanProvider.isNotBlank() && explicitProviderKeys.any { cleanProvider == it || cleanProvider.contains(it) }) {
            return true
        }
        val cleanId = contentId.orEmpty().trim().lowercase()
        if (explicitProviderKeys.any { cleanId.startsWith("$it:") || cleanId.contains("/$it/") || cleanId.contains(".$it.") || cleanId.contains("://$it") }) {
            return true
        }
        return false
    }

    private data class ResolvedMatch(
        val category: TrackerCategory,
        val tmdbId: Int?,
        val anilistId: Int?,
        val canonicalKey: String,
        val title: String,
        val posterUrl: String?,
        val totalEpisodes: Int,
        val confidence: Float
    )

    private fun normalizeMatchTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*[-–—]\s*S\d+\s*E\d+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*S\d+\s*E\d+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\b(?:Episode|Ep\.?)\s*\d+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\bSeason\s*\d+\b.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\s*(?:Sub|Dub|Subbed|Dubbed|HD|TV|UNCENSORED|\d{4})\s*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[\s*(?:Sub|Dub|HD|FHD|1080p|720p)\s*]""", RegexOption.IGNORE_CASE), "")
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('“', '"')
            .replace('”', '"')
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun canonicalizeForScore(raw: String): String {
        return normalizeMatchTitle(raw)
            .lowercase()
            .replace("'", "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun computeTitleMatchScore(
        query: String,
        candidateTitle: String,
        originalTitle: String = ""
    ): Double {
        val q = canonicalizeForScore(query)
        if (q.isBlank()) return 0.0
        val targets = listOf(candidateTitle, originalTitle)
            .map { canonicalizeForScore(it) }
            .filter { it.isNotBlank() }
        var best = 0.0
        for (t in targets) {
            if (t == q) return 1.0
            val shorter = minOf(q.length, t.length).toDouble()
            val longer = maxOf(q.length, t.length).toDouble()
            if (longer > 0 && shorter / longer >= 0.72 && (t.contains(q) || q.contains(t))) {
                best = maxOf(best, 0.88)
            }
            val qTokens = q.split(" ").filter { it.isNotBlank() }.toSet()
            val tTokens = t.split(" ").filter { it.isNotBlank() }.toSet()
            if (qTokens.isNotEmpty() && tTokens.isNotEmpty()) {
                val intersection = qTokens.intersect(tTokens).size.toDouble()
                val union = qTokens.union(tTokens).size.toDouble()
                val jaccard = intersection / union
                best = maxOf(best, jaccard * 0.92)
            }
        }
        return best
    }

    private suspend fun autoResolveCanonicalIds(
        uid: String,
        providerName: String,
        rawTitle: String,
        category: TrackerCategory,
        ignoreMissCache: Boolean = false
    ): ResolvedMatch? {
        val cleaned = normalizeMatchTitle(rawTitle)
        if (cleaned.length < 2) return null

        val lowerProvider = providerName.lowercase()
        val preferAnime = category == TrackerCategory.ANIME ||
            lowerProvider.contains("xanime") ||
            lowerProvider.contains("animexin") ||
            lowerProvider.contains("reanime")

        val missKey = "${cleaned.lowercase()}:${if (preferAnime) "anime" else category.key}"
        if (!ignoreMissCache) {
            val missedAt = autoResolveMissCache[missKey]
            if (missedAt != null && System.currentTimeMillis() - missedAt < autoResolveCacheTtlMs) {
                return null
            }
        }

        val localEntries = trackerDao.getAllEntriesList(uid)
        var bestLocal: TrackerEntryEntity? = null
        var bestLocalScore = 0.0
        for (entry in localEntries) {
            if (entry.anilistId == null && entry.tmdbId == null) continue
            val score = computeTitleMatchScore(cleaned, entry.title)
            if (score > bestLocalScore) {
                bestLocalScore = score
                bestLocal = entry
            }
        }
        if (bestLocal != null && bestLocalScore >= 0.88) {
            val resolvedCat = TrackerCategory.values().firstOrNull { it.key == bestLocal.category } ?: category
            return ResolvedMatch(
                category = resolvedCat,
                tmdbId = bestLocal.tmdbId,
                anilistId = bestLocal.anilistId,
                canonicalKey = bestLocal.canonicalKey,
                title = bestLocal.title,
                posterUrl = bestLocal.posterUrl,
                totalEpisodes = bestLocal.totalEpisodes,
                confidence = bestLocalScore.toFloat()
            )
        }

        val searchOrder = if (preferAnime) {
            listOf(TrackerCategory.ANIME, TrackerCategory.SERIES, TrackerCategory.MOVIE)
        } else {
            listOf(category, TrackerCategory.ANIME).distinct()
        }

        for (targetCat in searchOrder) {
            val candidates = runCatching {
                when (targetCat) {
                    TrackerCategory.ANIME -> aniListApi.searchAnime(cleaned, page = 1)
                    TrackerCategory.SERIES -> tmdbRepository.search(cleaned, page = 1)
                        .filter { it.mediaType == MediaType.SERIES }
                        .map { mediaItemToSearchItem(it, TrackerCategory.SERIES) }
                    TrackerCategory.MOVIE -> tmdbRepository.search(cleaned, page = 1)
                        .filter { it.mediaType == MediaType.MOVIE }
                        .map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) }
                }
            }.getOrDefault(emptyList())

            var bestItem: TrackerSearchItem? = null
            var bestScore = 0.0
            for (cand in candidates) {
                val score = computeTitleMatchScore(cleaned, cand.title, cand.originalTitle)
                if (score > bestScore) {
                    bestScore = score
                    bestItem = cand
                }
            }
            if (bestItem != null && bestScore >= autoResolveMinScore && (bestItem.anilistId != null || bestItem.tmdbId != null)) {
                autoResolveMissCache.remove(missKey)
                val key = if (bestItem.anilistId != null) {
                    "anilist:${bestItem.anilistId}"
                } else {
                    "tmdb_${if (targetCat == TrackerCategory.MOVIE) "movie" else "tv"}:${bestItem.tmdbId}"
                }
                return ResolvedMatch(
                    category = targetCat,
                    tmdbId = bestItem.tmdbId,
                    anilistId = bestItem.anilistId,
                    canonicalKey = key,
                    title = bestItem.title,
                    posterUrl = bestItem.posterUrl,
                    totalEpisodes = bestItem.totalEpisodes,
                    confidence = bestScore.toFloat()
                )
            }
        }

        autoResolveMissCache[missKey] = System.currentTimeMillis()
        return null
    }

    suspend fun reconcileUnmatchedActivity(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val pending = trackerDao.observeUnmatched(uid).first()
        if (pending.isEmpty()) return@withContext 0 to 0

        val matchCache = mutableMapOf<String, ResolvedMatch?>()
        var matchedCount = 0

        for (item in pending) {
            if (isExplicitContent(item.providerName, item.providerContentId)) {
                trackerDao.deleteUnmatched(uid, item.id)
                continue
            }
            val cleaned = normalizeMatchTitle(item.title)
            val baseCat = TrackerCategory.values().firstOrNull { it.key == item.categoryHint }
                ?: TrackerCategory.SERIES
            val cacheKey = "${cleaned.lowercase()}:${baseCat.key}:${item.providerName.lowercase()}"
            val resolved = if (matchCache.containsKey(cacheKey)) {
                matchCache[cacheKey]
            } else {
                autoResolveCanonicalIds(
                    uid = uid,
                    providerName = item.providerName,
                    rawTitle = item.title,
                    category = baseCat,
                    ignoreMissCache = true
                ).also { matchCache[cacheKey] = it }
            }

            if (resolved == null) continue

            val now = System.currentTimeMillis()
            val existing = when {
                resolved.anilistId != null -> trackerDao.getEntryByAniList(uid, resolved.anilistId)
                resolved.tmdbId != null -> trackerDao.getEntryByTmdb(uid, resolved.tmdbId, resolved.category.key)
                else -> trackerDao.getEntryByCanonicalKey(uid, resolved.canonicalKey)
            }

            val entry = existing ?: TrackerEntryEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                canonicalKey = resolved.canonicalKey,
                category = resolved.category.key,
                tmdbId = resolved.tmdbId,
                anilistId = resolved.anilistId,
                title = resolved.title,
                posterUrl = resolved.posterUrl,
                totalEpisodes = resolved.totalEpisodes,
                status = TrackerStatus.WATCHING.key,
                totalDurationMs = item.durationMs,
                startDateMs = now,
                lastWatchedAtMs = now,
                createdAt = now,
                updatedAt = now
            )

            if (existing == null) {
                trackerDao.upsertEntry(entry)
            }

            trackerDao.upsertMapping(
                TrackerIdentityMappingEntity(
                    userId = uid,
                    providerName = item.providerName,
                    providerContentId = item.providerContentId,
                    trackerId = entry.id,
                    category = resolved.category.key,
                    tmdbId = resolved.tmdbId,
                    anilistId = resolved.anilistId,
                    confidence = resolved.confidence
                )
            )

            val season = item.seasonNumber.coerceAtLeast(1)
            val epNum = item.episodeNumber.coerceAtLeast(1)
            val nextWatched = maxOf(entry.watchedEpisodes, epNum)
            val totalEps = maxOf(entry.totalEpisodes, resolved.totalEpisodes)
            val nextStatus = if (totalEps > 0 && nextWatched >= totalEps) {
                TrackerStatus.COMPLETED.key
            } else {
                TrackerStatus.WATCHING.key
            }
            val updatedEntry = entry.copy(
                watchedEpisodes = nextWatched,
                totalEpisodes = totalEps,
                currentSeason = maxOf(entry.currentSeason, season),
                currentEpisode = if (nextWatched > entry.watchedEpisodes) epNum else maxOf(entry.currentEpisode, epNum),
                progressPercent = TrackerProgressEngine.computePercent(nextWatched, totalEps),
                status = nextStatus,
                lastWatchedAtMs = maxOf(entry.lastWatchedAtMs ?: 0L, item.createdAt),
                completedDateMs = if (nextStatus == TrackerStatus.COMPLETED.key) (entry.completedDateMs ?: now) else entry.completedDateMs,
                updatedAt = now
            )
            trackerDao.upsertEntry(updatedEntry)
            if (updatedEntry.category == TrackerCategory.ANIME.key && updatedEntry.anilistId != null) {
                queueAniListSyncIfEnabled(updatedEntry)
            }
            trackerDao.deleteUnmatched(uid, item.id)
            matchedCount++
        }

        matchedCount to pending.size
    }

    suspend fun syncCloudTwoWay(): Pair<Int, Int> {
        return cloudSync?.syncAllTwoWay() ?: (0 to 0)
    }
    fun currentUserId(): String {
        return googleAuthManager.currentUser.value?.uid?.takeIf { it.isNotBlank() } ?: "guest"
    }

    fun observeEntries(category: TrackerCategory): Flow<List<TrackerEntryEntity>> {
        return trackerDao.observeEntriesByCategory(currentUserId(), category.key)
    }

    fun observeAllEntries(): Flow<List<TrackerEntryEntity>> {
        return trackerDao.observeAllEntries(currentUserId())
    }

    fun observeEntryById(id: String): Flow<TrackerEntryEntity?> {
        return trackerDao.observeEntryById(currentUserId(), id)
    }

    fun observeAnime(owner: String, canonicalKey: String) = trackerDao.observeAnime(owner, canonicalKey)

    fun observeEpisodes(trackerId: String): Flow<List<TrackerEpisodeEntity>> {
        return trackerDao.observeEpisodes(currentUserId(), trackerId)
    }

    fun observeSessions(): Flow<List<TrackerPlaybackSessionEntity>> {
        return trackerDao.observeSessions(currentUserId())
    }

    fun observeUnmatched(): Flow<List<TrackerUnmatchedActivityEntity>> {
        return trackerDao.observeUnmatched(currentUserId()).map { list ->
            list.filterNot { isExplicitContent(it.providerName, it.providerContentId) }
        }
    }

    fun observeUnmatchedCount(): Flow<Int> {
        return observeUnmatched().map { it.size }
    }

    fun observePendingSyncCount(): Flow<Int> {
        return trackerDao.observePendingSyncCount(currentUserId())
    }

    fun observeAiringSchedule(): Flow<List<TrackerAiringScheduleEntity>> {
        return trackerDao.observeAiringSchedule(currentUserId())
    }

    suspend fun searchExternalCatalog(
        category: TrackerCategory,
        query: String,
        page: Int = 1,
        animeFormat: String? = null
    ): List<TrackerSearchItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val uid = currentUserId()
        val existing = trackerDao.getAllEntriesList(uid)
        val byKey = existing.associateBy { it.canonicalKey }

        val rawItems = when (category) {
            TrackerCategory.MOVIE -> {
                tmdbRepository.search(clean, page).filter { it.mediaType == com.sumanonline.sumanmovies.data.models.MediaType.MOVIE }.map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) }
            }
            TrackerCategory.SERIES -> {
                tmdbRepository.search(clean, page).filter { it.mediaType == com.sumanonline.sumanmovies.data.models.MediaType.SERIES }.map { mediaItemToSearchItem(it, TrackerCategory.SERIES) }
            }
            TrackerCategory.ANIME -> {
                aniListApi.searchAnime(clean, page, animeFormat)
            }
        }
        rawItems.map { item -> item.copy(existingEntry = byKey[item.canonicalKey]) }
    }

    suspend fun loadDiscoverFeed(category: TrackerCategory): Map<String, List<TrackerSearchItem>> =
        withContext(Dispatchers.IO) {
            val uid = currentUserId()
            val byKey = trackerDao.getAllEntriesList(uid).associateBy { it.canonicalKey }
            fun attach(list: List<TrackerSearchItem>): List<TrackerSearchItem> =
                list.map { it.copy(existingEntry = byKey[it.canonicalKey]) }

            when (category) {
                TrackerCategory.MOVIE -> mapOf(
                    "Trending movies" to attach(tmdbRepository.getTrendingMovies().map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) }),
                    "Popular movies" to attach(tmdbRepository.getPopularMovies().map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) }),
                    "Top rated" to attach(tmdbRepository.getTopRatedMovies().map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) }),
                    "Now playing" to attach(tmdbRepository.getNowPlayingMovies().map { mediaItemToSearchItem(it, TrackerCategory.MOVIE) })
                )
                TrackerCategory.SERIES -> mapOf(
                    "Trending series" to attach(tmdbRepository.getTrendingTv().map { mediaItemToSearchItem(it, TrackerCategory.SERIES) }),
                    "Popular series" to attach(tmdbRepository.getPopularTv().map { mediaItemToSearchItem(it, TrackerCategory.SERIES) }),
                    "Top rated" to attach(tmdbRepository.getTopRatedTv().map { mediaItemToSearchItem(it, TrackerCategory.SERIES) })
                )
                TrackerCategory.ANIME -> mapOf(
                    "Trending anime" to attach(aniListApi.discoverAnime("TRENDING_DESC")),
                    "Currently airing" to attach(aniListApi.discoverAnime("POPULARITY_DESC", status = "RELEASING")),
                    "Top rated" to attach(aniListApi.discoverAnime("SCORE_DESC")),
                    "Upcoming" to attach(aniListApi.discoverAnime("POPULARITY_DESC", status = "NOT_YET_RELEASED")),
                    "Anime movies" to attach(aniListApi.discoverAnime("POPULARITY_DESC", format = "MOVIE"))
                )
            }
        }

    suspend fun addOrUpdateFromSearch(
        item: TrackerSearchItem,
        status: String,
        inWatchlist: Boolean,
        watchedEpisodes: Int = 0,
        rating: Float? = null,
        notes: String = "",
        completedDateMs: Long? = null,
        expectedOwner: String? = null
    ): TrackerEntryEntity = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        check(expectedOwner == null || expectedOwner == uid)
        val now = System.currentTimeMillis()
        val existing = trackerDao.getEntryByCanonicalKey(uid, item.canonicalKey)
        val effectiveStatus = if (status == TrackerStatus.WATCHLIST.key) TrackerStatus.PLANNING.key else status
        val totalEps = maxOf(item.totalEpisodes, existing?.totalEpisodes ?: 0)
        val releasedEps = maxOf(item.releasedEpisodes, existing?.releasedEpisodes ?: 0)
        val preserveProgress = expectedOwner != null && existing != null &&
            watchedEpisodes == (item.existingEntry?.watchedEpisodes ?: 0) &&
            effectiveStatus != TrackerStatus.COMPLETED.key
        val clampedWatched = when {
            preserveProgress -> requireNotNull(existing).watchedEpisodes
            item.category == TrackerCategory.MOVIE -> if (effectiveStatus == TrackerStatus.COMPLETED.key) 1 else 0
            effectiveStatus == TrackerStatus.COMPLETED.key && totalEps > 0 -> totalEps
            else -> watchedEpisodes.coerceAtLeast(0).let { if (totalEps > 0) it.coerceAtMost(totalEps) else it }
        }
        val pct = when {
            item.category == TrackerCategory.MOVIE && effectiveStatus == TrackerStatus.COMPLETED.key -> 100f
            item.category != TrackerCategory.MOVIE && totalEps > 0 -> TrackerProgressEngine.computePercent(clampedWatched, totalEps)
            else -> existing?.progressPercent ?: 0f
        }
        val entry = TrackerEntryEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = uid,
            canonicalKey = item.canonicalKey,
            category = item.category.key,
            mediaFormat = item.mediaFormat.ifBlank { existing?.mediaFormat.orEmpty() },
            tmdbId = item.tmdbId ?: existing?.tmdbId,
            anilistId = item.anilistId ?: existing?.anilistId,
            malId = item.malId ?: existing?.malId,
            imdbId = item.imdbId ?: existing?.imdbId,
            title = item.title,
            originalTitle = item.originalTitle.ifBlank { existing?.originalTitle.orEmpty() },
            posterUrl = item.posterUrl ?: existing?.posterUrl,
            backdropUrl = item.backdropUrl ?: existing?.backdropUrl,
            overview = item.overview.ifBlank { existing?.overview.orEmpty() },
            genresCsv = if (item.genres.isNotEmpty()) item.genres.joinToString(", ") else existing?.genresCsv.orEmpty(),
            releaseYear = item.releaseYear.ifBlank { existing?.releaseYear.orEmpty() },
            releaseDate = item.releaseDate.ifBlank { existing?.releaseDate.orEmpty() },
            airingStatus = item.airingStatus.ifBlank { existing?.airingStatus.orEmpty() },
            runtimeMinutes = if (item.runtimeMinutes > 0) item.runtimeMinutes else existing?.runtimeMinutes ?: 0,
            status = effectiveStatus,
            inWatchlist = inWatchlist || status == TrackerStatus.WATCHLIST.key ||
                (item.existingEntry == null && existing?.inWatchlist == true),
            totalSeasons = maxOf(item.totalSeasons, existing?.totalSeasons ?: 0),
            totalEpisodes = totalEps,
            releasedEpisodes = releasedEps,
            watchedEpisodes = clampedWatched,
            currentSeason = existing?.currentSeason ?: 1,
            currentEpisode = when {
                preserveProgress -> requireNotNull(existing).currentEpisode
                item.category != TrackerCategory.MOVIE -> clampedWatched
                else -> 0
            },
            progressPercent = pct,
            watchedDurationMs = existing?.watchedDurationMs ?: 0L,
            totalDurationMs = if (item.runtimeMinutes > 0) item.runtimeMinutes * 60_000L else existing?.totalDurationMs ?: 0L,
            personalRating = if (item.existingEntry != null) rating else rating ?: existing?.personalRating,
            notes = if (item.existingEntry != null) notes else notes.ifBlank { existing?.notes.orEmpty() },
            startDateMs = existing?.startDateMs ?: if (effectiveStatus == TrackerStatus.WATCHING.key || effectiveStatus == TrackerStatus.COMPLETED.key) now else null,
            completedDateMs = if (effectiveStatus == TrackerStatus.COMPLETED.key) (completedDateMs ?: existing?.completedDateMs ?: now) else existing?.completedDateMs,
            lastWatchedAtMs = if (clampedWatched > 0 || effectiveStatus == TrackerStatus.COMPLETED.key) now else existing?.lastWatchedAtMs,
            rewatchCount = existing?.rewatchCount ?: 0,
            anilistEntryId = existing?.anilistEntryId,
            syncStatus = if (item.category == TrackerCategory.ANIME && (item.anilistId ?: existing?.anilistId) != null && aniListAuthManager.accountState.value.connected) "PENDING" else "LOCAL",
            nextAiringEpisode = item.nextAiringEpisode ?: existing?.nextAiringEpisode,
            nextAiringAtMs = item.nextAiringAtMs ?: existing?.nextAiringAtMs,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            metadataUpdatedAt = now
        )
        trackerDao.upsertEntry(entry)

        if (entry.nextAiringEpisode != null && entry.nextAiringAtMs != null) {
            trackerDao.upsertAiringItems(
                listOf(
                    TrackerAiringScheduleEntity(
                        trackerId = entry.id,
                        userId = uid,
                        category = entry.category,
                        title = entry.title,
                        posterUrl = entry.posterUrl,
                        seasonNumber = entry.currentSeason,
                        episodeNumber = entry.nextAiringEpisode,
                        airingAtMs = entry.nextAiringAtMs,
                        updatedAt = now
                    )
                )
            )
        }

        if (TrackerCategory.fromKey(entry.category) == TrackerCategory.ANIME && entry.anilistId != null) {
            queueAniListSyncIfEnabled(entry)
        }
        entry
    }

    suspend fun loadDetailsBundle(trackerId: String): TrackerDetailsBundle? = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext null
        val category = TrackerCategory.fromKey(entry.category)
        val byKey = trackerDao.getAllEntriesList(uid).associateBy { it.canonicalKey }

        when (category) {
            TrackerCategory.ANIME -> {
                val aid = entry.anilistId ?: return@withContext TrackerDetailsBundle(entry = entry)
                val remote = aniListApi.getAnimeDetails(aid) ?: return@withContext TrackerDetailsBundle(entry = entry)
                val resolvedRuntime = if (remote.item.runtimeMinutes > 0) remote.item.runtimeMinutes else entry.runtimeMinutes
                val refreshed = entry.copy(
                    overview = remote.item.overview.ifBlank { entry.overview },
                    backdropUrl = remote.item.backdropUrl ?: entry.backdropUrl,
                    posterUrl = remote.item.posterUrl ?: entry.posterUrl,
                    genresCsv = if (remote.item.genres.isNotEmpty()) remote.item.genres.joinToString(", ") else entry.genresCsv,
                    totalEpisodes = maxOf(remote.item.totalEpisodes, entry.totalEpisodes),
                    releasedEpisodes = maxOf(remote.item.releasedEpisodes, entry.releasedEpisodes),
                    runtimeMinutes = resolvedRuntime,
                    totalDurationMs = if (resolvedRuntime > 0) resolvedRuntime.toLong() * 60_000L else entry.totalDurationMs,
                    airingStatus = remote.item.airingStatus.ifBlank { entry.airingStatus },
                    nextAiringEpisode = remote.item.nextAiringEpisode ?: entry.nextAiringEpisode,
                    nextAiringAtMs = remote.item.nextAiringAtMs ?: entry.nextAiringAtMs,
                    metadataUpdatedAt = System.currentTimeMillis()
                )
                trackerDao.upsertEntry(refreshed)
                TrackerDetailsBundle(
                    entry = refreshed,
                    directorOrStudio = remote.studio,
                    relations = remote.relations,
                    recommendations = remote.recommendations.map { it.copy(existingEntry = byKey[it.canonicalKey]) }
                )
            }
            TrackerCategory.MOVIE -> {
                val tid = entry.tmdbId ?: return@withContext TrackerDetailsBundle(entry = entry)
                val d = try { tmdbRepository.getMovieDetails(tid) } catch (_: Exception) { null }
                    ?: return@withContext TrackerDetailsBundle(entry = entry)
                val resolvedRuntime = d.runtimeMinutes?.takeIf { it > 0 } ?: entry.runtimeMinutes
                val refreshed = entry.copy(
                    overview = d.overview?.takeIf { it.isNotBlank() } ?: entry.overview,
                    backdropUrl = d.backdropUrl ?: entry.backdropUrl,
                    posterUrl = d.posterUrl ?: entry.posterUrl,
                    genresCsv = if (d.genres.isNotEmpty()) d.genres.joinToString(", ") else entry.genresCsv,
                    runtimeMinutes = resolvedRuntime,
                    totalDurationMs = if (resolvedRuntime > 0) resolvedRuntime.toLong() * 60_000L else entry.totalDurationMs,
                    imdbId = d.imdbId ?: entry.imdbId,
                    metadataUpdatedAt = System.currentTimeMillis()
                )
                trackerDao.upsertEntry(refreshed)
                TrackerDetailsBundle(
                    entry = refreshed,
                    castNames = d.cast.take(10).map { it.name },
                    recommendations = d.recommendations.take(10).map {
                        mediaItemToSearchItem(it, TrackerCategory.MOVIE).copy(existingEntry = byKey["tmdb_movie:${it.tmdbId ?: it.id}"])
                    }
                )
            }
            TrackerCategory.SERIES -> {
                val tid = entry.tmdbId ?: return@withContext TrackerDetailsBundle(entry = entry)
                val d = try { tmdbRepository.getTvDetails(tid) } catch (_: Exception) { null }
                    ?: return@withContext TrackerDetailsBundle(entry = entry)
                val realSeasons = d.seasons.filter { it.seasonNumber > 0 }
                val totalEps = realSeasons.sumOf { it.episodeCount }
                val resolvedRuntime = d.runtimeMinutes?.takeIf { it > 0 } ?: entry.runtimeMinutes
                val refreshed = entry.copy(
                    overview = d.overview?.takeIf { it.isNotBlank() } ?: entry.overview,
                    backdropUrl = d.backdropUrl ?: entry.backdropUrl,
                    posterUrl = d.posterUrl ?: entry.posterUrl,
                    genresCsv = if (d.genres.isNotEmpty()) d.genres.joinToString(", ") else entry.genresCsv,
                    runtimeMinutes = resolvedRuntime,
                    totalDurationMs = if (resolvedRuntime > 0) resolvedRuntime.toLong() * 60_000L else entry.totalDurationMs,
                    totalSeasons = realSeasons.size.takeIf { it > 0 } ?: entry.totalSeasons,
                    totalEpisodes = if (totalEps > 0) totalEps else entry.totalEpisodes,
                    releasedEpisodes = if (totalEps > 0) totalEps else entry.releasedEpisodes,
                    metadataUpdatedAt = System.currentTimeMillis()
                )
                trackerDao.upsertEntry(refreshed)
                val existingEps = trackerDao.getEpisodesList(uid, trackerId)
                if (existingEps.isEmpty() && realSeasons.isNotEmpty()) {
                    val placeholders = mutableListOf<TrackerEpisodeEntity>()
                    realSeasons.forEach { s ->
                        for (epNum in 1..s.episodeCount.coerceAtLeast(1)) {
                            placeholders.add(
                                TrackerEpisodeEntity(
                                    userId = uid,
                                    trackerId = trackerId,
                                    seasonNumber = s.seasonNumber,
                                    episodeNumber = epNum,
                                    title = "Episode $epNum"
                                )
                            )
                        }
                    }
                    trackerDao.upsertEpisodes(placeholders)
                }
                TrackerDetailsBundle(
                    entry = refreshed,
                    castNames = d.cast.take(10).map { it.name },
                    directorOrStudio = d.networks.firstOrNull()?.name.orEmpty(),
                    recommendations = d.recommendations.take(10).map {
                        mediaItemToSearchItem(it, TrackerCategory.SERIES).copy(existingEntry = byKey["tmdb_tv:${it.tmdbId ?: it.id}"])
                    }
                )
            }
        }
    }

    suspend fun updateStatus(trackerId: String, newStatus: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        val now = System.currentTimeMillis()
        val isComplete = newStatus == TrackerStatus.COMPLETED.key
        val updated = entry.copy(
            status = newStatus,
            watchedEpisodes = if (isComplete && entry.totalEpisodes > 0) entry.totalEpisodes else entry.watchedEpisodes,
            progressPercent = if (isComplete) 100f else if (newStatus == TrackerStatus.PLANNING.key) 0f else entry.progressPercent,
            startDateMs = entry.startDateMs ?: if (newStatus == TrackerStatus.WATCHING.key || isComplete) now else null,
            completedDateMs = if (isComplete) (entry.completedDateMs ?: now) else entry.completedDateMs,
            lastWatchedAtMs = if (isComplete || newStatus == TrackerStatus.WATCHING.key) now else entry.lastWatchedAtMs,
            updatedAt = now,
            syncStatus = if (entry.category == TrackerCategory.ANIME.key && aniListAuthManager.accountState.value.connected) "PENDING" else entry.syncStatus
        )
        trackerDao.upsertEntry(updated)
        if (updated.category == TrackerCategory.ANIME.key && updated.anilistId != null) {
            queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun toggleWatchlist(trackerId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        trackerDao.upsertEntry(entry.copy(inWatchlist = !entry.inWatchlist, updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateRating(trackerId: String, rating: Float?) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        val updated = entry.copy(
            personalRating = rating?.coerceIn(0.5f, 10f),
            updatedAt = System.currentTimeMillis(),
            syncStatus = if (entry.category == TrackerCategory.ANIME.key && aniListAuthManager.accountState.value.connected) "PENDING" else entry.syncStatus
        )
        trackerDao.upsertEntry(updated)
        if (updated.category == TrackerCategory.ANIME.key && updated.anilistId != null) {
            queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun updateNotes(trackerId: String, notes: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        trackerDao.upsertEntry(entry.copy(notes = notes.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun incrementEpisode(trackerId: String, delta: Int) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        if (entry.category == TrackerCategory.MOVIE.key) return@withContext
        val nextWatched = (entry.watchedEpisodes + delta).coerceAtLeast(0).let {
            if (entry.totalEpisodes > 0) it.coerceAtMost(entry.totalEpisodes) else it
        }
        val pct = TrackerProgressEngine.computePercent(nextWatched, entry.totalEpisodes)
        val nextStatus = TrackerProgressEngine.resolveSeriesStatusAfterUpdate(
            currentStatus = entry.status,
            airingStatus = entry.airingStatus,
            watchedEpisodes = nextWatched,
            releasedEpisodes = entry.releasedEpisodes,
            totalEpisodes = entry.totalEpisodes
        )
        val now = System.currentTimeMillis()
        val updated = entry.copy(
            watchedEpisodes = nextWatched,
            currentEpisode = nextWatched,
            progressPercent = pct,
            status = nextStatus,
            startDateMs = entry.startDateMs ?: if (nextWatched > 0) now else null,
            completedDateMs = if (nextStatus == TrackerStatus.COMPLETED.key) (entry.completedDateMs ?: now) else entry.completedDateMs,
            lastWatchedAtMs = if (delta > 0) now else entry.lastWatchedAtMs,
            updatedAt = now,
            syncStatus = if (entry.category == TrackerCategory.ANIME.key && aniListAuthManager.accountState.value.connected) "PENDING" else entry.syncStatus
        )
        trackerDao.upsertEntry(updated)
        if (updated.category == TrackerCategory.ANIME.key && updated.anilistId != null) {
            queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun toggleEpisodeWatched(trackerId: String, seasonNumber: Int, episodeNumber: Int) =
        withContext(Dispatchers.IO) {
            val uid = currentUserId()
            val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
            val existing = trackerDao.getEpisode(uid, trackerId, seasonNumber, episodeNumber)
                ?: TrackerEpisodeEntity(
                    userId = uid,
                    trackerId = trackerId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    title = "Episode $episodeNumber"
                )
            val now = System.currentTimeMillis()
            val nextWatched = !existing.watched
            trackerDao.upsertEpisode(
                existing.copy(
                    watched = nextWatched,
                    progressPercent = if (nextWatched) 100f else 0f,
                    watchedAtMs = if (nextWatched) now else null,
                    updatedAt = now
                )
            )
            recalculateFromEpisodes(uid, entry)
        }

    suspend fun markSeasonWatched(trackerId: String, seasonNumber: Int, watched: Boolean) =
        withContext(Dispatchers.IO) {
            val uid = currentUserId()
            val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
            val now = System.currentTimeMillis()
            val list = trackerDao.getEpisodesList(uid, trackerId)
                .filter { it.seasonNumber == seasonNumber }
                .map {
                    it.copy(
                        watched = watched,
                        progressPercent = if (watched) 100f else 0f,
                        watchedAtMs = if (watched) now else null,
                        updatedAt = now
                    )
                }
            if (list.isNotEmpty()) {
                trackerDao.upsertEpisodes(list)
                recalculateFromEpisodes(uid, entry)
            }
        }

    suspend fun startRewatch(trackerId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entry = trackerDao.getEntryById(uid, trackerId) ?: return@withContext
        val now = System.currentTimeMillis()
        val updated = entry.copy(
            status = TrackerStatus.REWATCHING.key,
            rewatchCount = entry.rewatchCount + 1,
            watchedEpisodes = 0,
            currentEpisode = 0,
            progressPercent = 0f,
            startDateMs = now,
            updatedAt = now,
            syncStatus = if (entry.category == TrackerCategory.ANIME.key && aniListAuthManager.accountState.value.connected) "PENDING" else entry.syncStatus
        )
        trackerDao.upsertEntry(updated)
        if (updated.category == TrackerCategory.ANIME.key && updated.anilistId != null) {
            queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun removeEntry(trackerId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val existing = trackerDao.getEntryById(uid, trackerId)
        trackerDao.deleteTrackerCompletely(uid, trackerId)
        if (existing != null) {
            cloudSync?.deleteEntry(existing.canonicalKey)
        }
    }

    suspend fun dismissUnmatched(id: String) = withContext(Dispatchers.IO) {
        trackerDao.dismissUnmatched(currentUserId(), id)
    }

    suspend fun clearAllTrackerData() = withContext(Dispatchers.IO) {
        trackerDao.clearUserTrackerLibrary(currentUserId())
    }

    private fun cleanWatchHistoryTitle(raw: String, isSeries: Boolean): String {
        if (!isSeries) return raw.replace(Regex("""\s*\[[^]]*]"""), "").trim().ifBlank { raw }
        return raw
            .replace(Regex("""\s*\[[^]]*]"""), "")
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+\s*e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*season\s*\d+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { raw }
    }

    suspend fun importWatchHistory(): Int = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val history = watchHistoryDao.getAllHistory().first()
            .filter {
                !it.mediaType.equals("TV_CHANNEL", ignoreCase = true) &&
                    !isExplicitContent(null, it.mediaId)
            }
        if (history.isEmpty()) return@withContext 0

        data class GroupedHistory(
            val canonicalKey: String,
            val category: TrackerCategory,
            val tmdbId: Int?,
            val anilistId: Int?,
            val cleanTitle: String,
            val posterUrl: String?,
            val backdropUrl: String?,
            val maxSeason: Int,
            val maxEpisode: Int,
            val completedEpisodes: Int,
            val progressPct: Float,
            val positionMs: Long,
            val durationMs: Long,
            val isCompleted: Boolean,
            val lastWatchedMs: Long,
            val firstWatchedMs: Long
        )

        val grouped = LinkedHashMap<String, GroupedHistory>()
        for (h in history) {
            val cat = when {
                h.mediaType.equals("ANIME", ignoreCase = true) -> TrackerCategory.ANIME
                h.mediaType.equals("SERIES", ignoreCase = true) ||
                    h.mediaType.equals("TV", ignoreCase = true) ||
                    h.mediaType.equals("DRAMA", ignoreCase = true) -> TrackerCategory.SERIES
                else -> TrackerCategory.MOVIE
            }
            val isSeries = cat != TrackerCategory.MOVIE
            val cleanTitle = cleanWatchHistoryTitle(h.title, isSeries)
            val slug = cleanTitle.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifBlank { h.id }
            val numericId = h.mediaId.substringAfterLast(":").toIntOrNull()
            val key = when {
                cat == TrackerCategory.ANIME && numericId != null -> "anilist:$numericId"
                cat == TrackerCategory.MOVIE && numericId != null -> "tmdb_movie:$numericId"
                cat == TrackerCategory.SERIES && numericId != null -> "tmdb_tv:$numericId"
                cat == TrackerCategory.ANIME -> "local_anime:$slug"
                cat == TrackerCategory.SERIES -> "local_tv:$slug"
                else -> "local_movie:$slug"
            }
            val pct = if (h.durationMs > 0L) ((h.positionMs.toFloat() / h.durationMs.toFloat()) * 100f).coerceIn(0f, 100f) else 0f
            val rowDone = h.isCompleted || pct >= 90f
            val rowSeason = if (isSeries) h.seasonNumber.coerceAtLeast(1) else 0
            val rowEp = if (isSeries) h.episodeNumber.coerceAtLeast(1) else 0
            val existing = grouped[key]
            if (existing == null) {
                grouped[key] = GroupedHistory(
                    canonicalKey = key,
                    category = cat,
                    tmdbId = if (cat != TrackerCategory.ANIME) numericId else null,
                    anilistId = if (cat == TrackerCategory.ANIME) numericId else null,
                    cleanTitle = cleanTitle,
                    posterUrl = h.posterUrl ?: h.stillUrl,
                    backdropUrl = h.backdropUrl ?: h.stillUrl ?: h.posterUrl,
                    maxSeason = rowSeason,
                    maxEpisode = rowEp,
                    completedEpisodes = if (isSeries && rowDone) 1 else 0,
                    progressPct = if (rowDone) 100f else pct,
                    positionMs = h.positionMs,
                    durationMs = h.durationMs,
                    isCompleted = rowDone,
                    lastWatchedMs = h.lastWatchedTimestamp,
                    firstWatchedMs = h.lastWatchedTimestamp
                )
            } else {
                val newer = h.lastWatchedTimestamp >= existing.lastWatchedMs
                grouped[key] = existing.copy(
                    posterUrl = existing.posterUrl ?: h.posterUrl ?: h.stillUrl,
                    backdropUrl = existing.backdropUrl ?: h.backdropUrl ?: h.stillUrl ?: h.posterUrl,
                    maxSeason = maxOf(existing.maxSeason, rowSeason),
                    maxEpisode = maxOf(existing.maxEpisode, rowEp),
                    completedEpisodes = existing.completedEpisodes + if (isSeries && rowDone) 1 else 0,
                    progressPct = if (newer) (if (rowDone) 100f else pct) else maxOf(existing.progressPct, if (rowDone) 100f else pct),
                    positionMs = if (newer) h.positionMs else existing.positionMs,
                    durationMs = maxOf(existing.durationMs, h.durationMs),
                    isCompleted = existing.isCompleted || (rowDone && !isSeries) || (isSeries && rowDone && rowEp >= existing.maxEpisode),
                    lastWatchedMs = maxOf(existing.lastWatchedMs, h.lastWatchedTimestamp),
                    firstWatchedMs = minOf(existing.firstWatchedMs, h.lastWatchedTimestamp)
                )
            }
        }

        var synced = 0
        for (g in grouped.values) {
            val existing = trackerDao.getEntryByCanonicalKey(uid, g.canonicalKey)
            if (existing != null) {
                val nextWatched = maxOf(existing.watchedEpisodes, if (g.category != TrackerCategory.MOVIE) maxOf(g.completedEpisodes, g.maxEpisode) else 0)
                val nextPct = if (existing.status == TrackerStatus.COMPLETED.key || g.isCompleted) 100f else maxOf(existing.progressPercent, g.progressPct)
                val nextStatus = when {
                    existing.status == TrackerStatus.COMPLETED.key -> existing.status
                    g.isCompleted && g.category == TrackerCategory.MOVIE -> TrackerStatus.COMPLETED.key
                    g.lastWatchedMs > (existing.lastWatchedAtMs ?: 0L) -> TrackerStatus.WATCHING.key
                    else -> existing.status
                }
                val runtimeMin = if (g.durationMs > 0L) (g.durationMs / 60_000L).toInt() else 0
                val nextRuntime = if (existing.runtimeMinutes > 0) existing.runtimeMinutes else runtimeMin
                val nextTotalDurationMs = maxOf(existing.totalDurationMs, g.durationMs)
                val nextWatchedDurationMs = if (g.category == TrackerCategory.MOVIE) {
                    maxOf(existing.watchedDurationMs, g.positionMs)
                } else {
                    existing.watchedDurationMs
                }
                val changed = nextWatched != existing.watchedEpisodes ||
                    nextPct > existing.progressPercent + 0.5f ||
                    nextStatus != existing.status ||
                    nextRuntime != existing.runtimeMinutes ||
                    nextTotalDurationMs != existing.totalDurationMs ||
                    nextWatchedDurationMs != existing.watchedDurationMs ||
                    (existing.backdropUrl.isNullOrBlank() && !g.backdropUrl.isNullOrBlank())
                if (changed) {
                    trackerDao.upsertEntry(
                        existing.copy(
                            posterUrl = existing.posterUrl ?: g.posterUrl,
                            backdropUrl = existing.backdropUrl ?: g.backdropUrl,
                            runtimeMinutes = nextRuntime,
                            status = nextStatus,
                            watchedEpisodes = nextWatched,
                            currentSeason = maxOf(existing.currentSeason, g.maxSeason.coerceAtLeast(1)),
                            currentEpisode = maxOf(existing.currentEpisode, g.maxEpisode),
                            progressPercent = nextPct,
                            watchedDurationMs = nextWatchedDurationMs,
                            totalDurationMs = nextTotalDurationMs,
                            lastWatchedAtMs = maxOf(existing.lastWatchedAtMs ?: 0L, g.lastWatchedMs),
                            completedDateMs = if (nextStatus == TrackerStatus.COMPLETED.key) (existing.completedDateMs ?: g.lastWatchedMs) else existing.completedDateMs,
                            updatedAt = maxOf(existing.updatedAt, g.lastWatchedMs)
                        )
                    )
                    synced++
                }
                continue
            }
            val isMovieDone = g.category == TrackerCategory.MOVIE && g.isCompleted
            val status = when {
                isMovieDone -> TrackerStatus.COMPLETED.key
                g.category != TrackerCategory.MOVIE && g.isCompleted -> TrackerStatus.WATCHING.key
                else -> TrackerStatus.WATCHING.key
            }
            val runtimeMin = if (g.durationMs > 0L) (g.durationMs / 60_000L).toInt() else 0
            trackerDao.upsertEntry(
                TrackerEntryEntity(
                    id = UUID.randomUUID().toString(),
                    userId = uid,
                    canonicalKey = g.canonicalKey,
                    category = g.category.key,
                    tmdbId = g.tmdbId,
                    anilistId = g.anilistId,
                    title = g.cleanTitle,
                    posterUrl = g.posterUrl,
                    backdropUrl = g.backdropUrl,
                    runtimeMinutes = runtimeMin,
                    status = status,
                    watchedEpisodes = if (g.category != TrackerCategory.MOVIE) maxOf(g.completedEpisodes, g.maxEpisode) else 0,
                    currentSeason = g.maxSeason.coerceAtLeast(1),
                    currentEpisode = g.maxEpisode,
                    progressPercent = if (isMovieDone || g.isCompleted) 100f else g.progressPct,
                    watchedDurationMs = if (g.category == TrackerCategory.MOVIE) g.positionMs else 0L,
                    totalDurationMs = g.durationMs,
                    startDateMs = g.firstWatchedMs,
                    lastWatchedAtMs = g.lastWatchedMs,
                    completedDateMs = if (isMovieDone) g.lastWatchedMs else null,
                    createdAt = g.firstWatchedMs,
                    updatedAt = g.lastWatchedMs
                )
            )
            synced++
        }
        synced
    }

    suspend fun importAniListLibrary(): Result<Int> = withContext(Dispatchers.IO) {
        val state = aniListAuthManager.accountState.value
        val token = aniListAuthManager.getAccessToken()
        val aniUserId = state.userId
        if (!state.connected || token.isNullOrBlank() || aniUserId == null) {
            return@withContext Result.failure(Exception("Connect your AniList account first"))
        }
        aniListAuthManager.updateSyncStatus("Syncing")
        val remoteEntries = aniListApi.fetchUserLibrary(aniUserId, token)
        val uid = currentUserId()
        val now = System.currentTimeMillis()
        val pendingTrackerIds = trackerDao.getPendingSyncItems(uid).map { it.trackerId }.toSet()
        val airingBatch = mutableListOf<TrackerAiringScheduleEntity>()
        var imported = 0
        for (re in remoteEntries) {
            val existing = trackerDao.getEntryByCanonicalKey(uid, re.media.canonicalKey)
            if (existing != null && pendingTrackerIds.contains(existing.id)) {
                continue
            }
            val localStatus = TrackerStatus.fromAniListStatus(re.status)
            val remoteUpdatedMs = if (re.updatedAtSec > 0L) re.updatedAtSec * 1000L else now
            val localUpdatedMs = existing?.lastWatchedAtMs ?: existing?.updatedAt ?: 0L
            val localIsAhead = existing != null &&
                existing.watchedEpisodes > re.progress &&
                localUpdatedMs >= remoteUpdatedMs
            val effectiveProgress = if (localIsAhead) existing!!.watchedEpisodes else re.progress
            val effectiveStatus = if (localIsAhead) existing!!.status else localStatus
            val isCompleted = effectiveStatus == TrackerStatus.COMPLETED.key
            val resolvedRuntime = if (re.media.runtimeMinutes > 0) re.media.runtimeMinutes else (existing?.runtimeMinutes ?: 0)
            val entry = TrackerEntryEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                userId = uid,
                canonicalKey = re.media.canonicalKey,
                category = TrackerCategory.ANIME.key,
                mediaFormat = re.media.mediaFormat,
                anilistId = re.mediaId,
                malId = re.media.malId,
                title = re.media.title,
                originalTitle = re.media.originalTitle,
                posterUrl = re.media.posterUrl,
                backdropUrl = re.media.backdropUrl,
                overview = re.media.overview,
                genresCsv = re.media.genres.joinToString(", "),
                releaseYear = re.media.releaseYear,
                airingStatus = re.media.airingStatus,
                runtimeMinutes = resolvedRuntime,
                status = effectiveStatus,
                inWatchlist = existing?.inWatchlist ?: false,
                totalEpisodes = re.media.totalEpisodes,
                releasedEpisodes = re.media.releasedEpisodes,
                watchedEpisodes = effectiveProgress,
                currentEpisode = effectiveProgress,
                progressPercent = if (isCompleted) 100f else TrackerProgressEngine.computePercent(effectiveProgress, re.media.totalEpisodes),
                watchedDurationMs = existing?.watchedDurationMs ?: 0L,
                totalDurationMs = if (resolvedRuntime > 0) resolvedRuntime.toLong() * 60_000L else (existing?.totalDurationMs ?: 0L),
                personalRating = if (localIsAhead) (existing?.personalRating ?: re.score.takeIf { it > 0f }) else (if (re.score > 0f) re.score else existing?.personalRating),
                notes = re.notes.ifBlank { existing?.notes.orEmpty() },
                startDateMs = existing?.startDateMs ?: if (effectiveProgress > 0 || isCompleted) remoteUpdatedMs else null,
                completedDateMs = if (isCompleted) (existing?.completedDateMs ?: remoteUpdatedMs) else existing?.completedDateMs,
                lastWatchedAtMs = if (localIsAhead) localUpdatedMs else if (re.progress > 0 || isCompleted) maxOf(existing?.lastWatchedAtMs ?: 0L, remoteUpdatedMs) else existing?.lastWatchedAtMs,
                rewatchCount = if (localIsAhead) existing!!.rewatchCount else re.repeat,
                anilistEntryId = re.entryId,
                syncStatus = if (localIsAhead) "PENDING" else "SYNCED",
                nextAiringEpisode = re.media.nextAiringEpisode,
                nextAiringAtMs = re.media.nextAiringAtMs,
                createdAt = existing?.createdAt ?: remoteUpdatedMs,
                updatedAt = if (localIsAhead) localUpdatedMs else remoteUpdatedMs,
                metadataUpdatedAt = now
            )
            trackerDao.upsertEntry(entry)
            if (localIsAhead) {
                queueAniListSyncIfEnabled(entry)
            }
            if (entry.nextAiringEpisode != null && entry.nextAiringAtMs != null && entry.nextAiringAtMs > 0L) {
                airingBatch.add(
                    TrackerAiringScheduleEntity(
                        trackerId = entry.id,
                        userId = uid,
                        category = entry.category,
                        title = entry.title,
                        posterUrl = entry.posterUrl,
                        seasonNumber = 1,
                        episodeNumber = entry.nextAiringEpisode,
                        airingAtMs = entry.nextAiringAtMs,
                        updatedAt = now
                    )
                )
            }
            imported++
        }
        if (airingBatch.isNotEmpty()) {
            trackerDao.upsertAiringItems(airingBatch)
        }
        if (remoteEntries.isNotEmpty()) {
            val remoteKeys = remoteEntries.map { it.media.canonicalKey }.toSet()
            val remoteTitles = buildSet {
                for (re in remoteEntries) {
                    val t1 = re.media.title.lowercase().replace(Regex("""[^a-z0-9]+"""), "").trim()
                    val t2 = re.media.originalTitle.lowercase().replace(Regex("""[^a-z0-9]+"""), "").trim()
                    if (t1.isNotBlank()) add(t1)
                    if (t2.isNotBlank()) add(t2)
                }
            }
            val allLocalAnime = trackerDao.getAllEntriesList(uid)
                .filter { it.category == TrackerCategory.ANIME.key }
            for (local in allLocalAnime) {
                if (pendingTrackerIds.contains(local.id)) continue
                val isNewLocalWatching = local.anilistId != null &&
                    local.syncStatus != "SYNCED" &&
                    !remoteKeys.contains(local.canonicalKey)
                if (isNewLocalWatching) {
                    queueAniListSyncIfEnabled(local)
                    continue
                }
                val isRemovedRemote = local.anilistId != null &&
                    local.syncStatus == "SYNCED" &&
                    !remoteKeys.contains(local.canonicalKey)
                val normalizedLocalTitle = local.title.lowercase().replace(Regex("""[^a-z0-9]+"""), "").trim()
                val isDuplicateLocal = local.canonicalKey.startsWith("local_anime:") &&
                    normalizedLocalTitle.isNotBlank() &&
                    remoteTitles.contains(normalizedLocalTitle)
                if (isRemovedRemote || isDuplicateLocal) {
                    trackerDao.deleteTrackerCompletely(uid, local.id)
                }
            }
        }
        aniListAuthManager.updateSyncStatus("Synced", syncedNow = true)
        Result.success(imported)
    }

    suspend fun syncTwoWay(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val pushedInitial = syncPendingQueue()
        val pulled = importAniListLibrary().getOrDefault(0)
        val pushedAhead = syncPendingQueue()
        (pushedInitial + pushedAhead) to pulled
    }

    suspend fun syncPendingQueue(): Int = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val token = aniListAuthManager.getAccessToken() ?: return@withContext 0
        if (!aniListAuthManager.accountState.value.connected) return@withContext 0
        val pending = trackerDao.getPendingSyncItems(uid)
        if (pending.isEmpty()) {
            aniListAuthManager.updateSyncStatus("Synced", syncedNow = true)
            return@withContext 0
        }
        aniListAuthManager.updateSyncStatus("Syncing")
        var syncedCount = 0
        for (item in pending) {
            try {
                val entry = trackerDao.getEntryById(uid, item.trackerId)
                if (entry == null || entry.anilistId == null) {
                    trackerDao.deleteSyncItem(item.id)
                    continue
                }
                val episodes = trackerDao.getEpisodesList(uid, entry.id)
                val safeProgress = if (episodes.any { it.watched }) {
                    TrackerProgressEngine.computeContiguousWatchedCount(episodes)
                } else {
                    entry.watchedEpisodes
                }
                val remoteId = aniListApi.saveMediaListEntry(
                    accessToken = token,
                    mediaId = entry.anilistId,
                    status = TrackerStatus.toAniListStatus(entry.status),
                    progress = safeProgress,
                    score = if (preferencesManager.state.value.aniListSyncRatings) entry.personalRating else null,
                    repeat = entry.rewatchCount
                )
                if (remoteId != null) {
                    trackerDao.upsertEntry(entry.copy(anilistEntryId = remoteId, syncStatus = "SYNCED"))
                    trackerDao.deleteSyncItem(item.id)
                    syncedCount++
                } else {
                    trackerDao.updateSyncItemState(
                        item.id,
                        "FAILED",
                        item.retryCount + 1,
                        "AniList API error",
                        System.currentTimeMillis() + 60_000L
                    )
                }
            } catch (e: Exception) {
                trackerDao.updateSyncItemState(
                    item.id,
                    "FAILED",
                    item.retryCount + 1,
                    e.message,
                    System.currentTimeMillis() + 60_000L
                )
            }
        }
        aniListAuthManager.updateSyncStatus(if (syncedCount == pending.size) "Synced" else "Pending", syncedNow = syncedCount > 0)
        syncedCount
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val entries = trackerDao.getAllEntriesList(uid)
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject().apply {
                    put("canonicalKey", e.canonicalKey)
                    put("category", e.category)
                    put("tmdbId", e.tmdbId)
                    put("anilistId", e.anilistId)
                    put("title", e.title)
                    put("releaseYear", e.releaseYear)
                    put("status", e.status)
                    put("inWatchlist", e.inWatchlist)
                    put("watchedEpisodes", e.watchedEpisodes)
                    put("totalEpisodes", e.totalEpisodes)
                    put("personalRating", e.personalRating)
                    put("notes", e.notes)
                    put("rewatchCount", e.rewatchCount)
                    put("posterUrl", e.posterUrl)
                }
            )
        }
        root.put("entries", arr)
        root.toString(2)
    }

    private suspend fun queueAniListSyncIfEnabled(entry: TrackerEntryEntity) {
        val prefs = preferencesManager.state.value
        if (!prefs.aniListAutoSync || !aniListAuthManager.accountState.value.connected) return
        val item = TrackerSyncQueueEntity(
            id = "anilist_${entry.id}",
            userId = entry.userId,
            target = "ANILIST",
            trackerId = entry.id,
            anilistId = entry.anilistId,
            operation = "UPSERT",
            payloadJson = JSONObject().put("status", entry.status).put("progress", entry.watchedEpisodes).toString()
        )
        trackerDao.enqueueSyncItem(item)
    }

    private suspend fun recalculateFromEpisodes(uid: String, entry: TrackerEntryEntity) {
        val allEps = trackerDao.getEpisodesList(uid, entry.id)
        val watchedCount = allEps.count { it.watched }
        val total = maxOf(entry.totalEpisodes, allEps.size)
        val nextStatus = TrackerProgressEngine.resolveSeriesStatusAfterUpdate(
            currentStatus = entry.status,
            airingStatus = entry.airingStatus,
            watchedEpisodes = watchedCount,
            releasedEpisodes = entry.releasedEpisodes,
            totalEpisodes = total
        )
        val now = System.currentTimeMillis()
        val updated = entry.copy(
            watchedEpisodes = watchedCount,
            totalEpisodes = total,
            progressPercent = TrackerProgressEngine.computePercent(watchedCount, total),
            status = nextStatus,
            lastWatchedAtMs = now,
            completedDateMs = if (nextStatus == TrackerStatus.COMPLETED.key) (entry.completedDateMs ?: now) else entry.completedDateMs,
            updatedAt = now
        )
        trackerDao.upsertEntry(updated)
        if (updated.category == TrackerCategory.ANIME.key && updated.anilistId != null) {
            queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun recordVerifiedPlayback(
        providerName: String,
        providerContentId: String,
        title: String,
        mediaType: MediaType,
        tmdbId: Int?,
        anilistId: Int?,
        seasonNumber: Int,
        episodeNumber: Int,
        currentPositionMs: Long,
        uniqueWatchedMs: Long,
        totalDurationMs: Long,
        isOffline: Boolean,
        posterUrl: String? = null,
        sessionId: String = UUID.randomUUID().toString(),
        owner: String = currentUserId()
    ) = withContext(Dispatchers.IO) {
        if (isExplicitContent(providerName, providerContentId)) return@withContext
        val prefs = preferencesManager.state.value
        if (owner != currentUserId() || !prefs.allows(mediaType, isOffline)) return@withContext

        val cat = when (mediaType) {
            MediaType.ANIME -> TrackerCategory.ANIME
            MediaType.SERIES, MediaType.DRAMA -> TrackerCategory.SERIES
            else -> TrackerCategory.MOVIE
        }

        val minMs = prefs.minPlaybackSeconds * 1000L
        if (uniqueWatchedMs < minMs && (totalDurationMs <= 0 || uniqueWatchedMs < totalDurationMs / 2)) return@withContext

        var resolvedCat = cat
        var resolvedTmdbId = tmdbId
        var resolvedAnilistId = anilistId
        var resolvedTitle = title
        var resolvedPosterUrl = posterUrl
        var resolvedTotalEpisodes = 0

        val uid = owner
        val mapped = trackerDao.getMapping(uid, providerName, providerContentId)?.takeIf { it.category == cat.key }
        var existing = when {
            resolvedAnilistId != null -> trackerDao.getEntryByAniList(uid, resolvedAnilistId)
            resolvedTmdbId != null -> trackerDao.getEntryByTmdb(uid, resolvedTmdbId, resolvedCat.key)
            mapped != null -> trackerDao.getEntryById(uid, mapped.trackerId)
            resolvedCat == TrackerCategory.ANIME && providerName == "reanime" ->
                trackerDao.getEntryByCanonicalKey(uid, "local_$providerContentId")
            else -> null
        }

        val completed = TrackerProgressEngine.isMeaningfulCompletion(
            uniqueWatchedMs = uniqueWatchedMs,
            totalDurationMs = totalDurationMs,
            currentPositionMs = currentPositionMs,
            thresholdPercent = prefs.completionThresholdPercent,
            minPlaybackSeconds = prefs.minPlaybackSeconds
        )
        val now = System.currentTimeMillis()

        val entry = existing ?: run {
            if (!prefs.autoCreateEntries) return@withContext
            if (resolvedTmdbId == null && resolvedAnilistId == null) {
                val autoMatch = autoResolveCanonicalIds(
                    uid = uid,
                    providerName = providerName,
                    rawTitle = title,
                    category = resolvedCat
                )
                if (autoMatch != null) {
                    resolvedCat = autoMatch.category
                    resolvedTmdbId = autoMatch.tmdbId
                    resolvedAnilistId = autoMatch.anilistId
                    resolvedTitle = autoMatch.title
                    resolvedPosterUrl = resolvedPosterUrl ?: autoMatch.posterUrl
                    resolvedTotalEpisodes = autoMatch.totalEpisodes
                    existing = when {
                        resolvedAnilistId != null -> trackerDao.getEntryByAniList(uid, resolvedAnilistId)
                        resolvedTmdbId != null -> trackerDao.getEntryByTmdb(uid, resolvedTmdbId, resolvedCat.key)
                        else -> trackerDao.getEntryByCanonicalKey(uid, autoMatch.canonicalKey)
                    }
                    trackerDao.deleteUnmatched(uid, "${uid}_${providerName}_${providerContentId}_S${seasonNumber}E$episodeNumber")
                }
            }
            existing?.let { return@run it }
            if (resolvedTmdbId == null && resolvedAnilistId == null) {
                trackerDao.insertUnmatched(
                    TrackerUnmatchedActivityEntity(
                        id = "${uid}_${providerName}_${providerContentId}_S${seasonNumber}E$episodeNumber",
                        userId = uid,
                        providerName = providerName,
                        providerContentId = providerContentId,
                        title = title,
                        categoryHint = resolvedCat.key,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber,
                        watchedMs = uniqueWatchedMs,
                        durationMs = totalDurationMs
                    )
                )
                return@withContext
            }
            val key = if (resolvedAnilistId != null) "anilist:$resolvedAnilistId" else "tmdb_${if (resolvedCat == TrackerCategory.MOVIE) "movie" else "tv"}:$resolvedTmdbId"
            val runtimeMin = if (totalDurationMs > 0L) (totalDurationMs / 60_000L).toInt() else 0
            TrackerEntryEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                canonicalKey = key,
                category = resolvedCat.key,
                tmdbId = resolvedTmdbId,
                anilistId = resolvedAnilistId,
                title = cleanWatchHistoryTitle(resolvedTitle, resolvedCat != TrackerCategory.MOVIE),
                posterUrl = resolvedPosterUrl,
                totalEpisodes = resolvedTotalEpisodes,
                runtimeMinutes = runtimeMin,
                status = TrackerStatus.WATCHING.key,
                totalDurationMs = totalDurationMs,
                startDateMs = now,
                lastWatchedAtMs = now,
                createdAt = now,
                updatedAt = now
            )
        }

        if (existing == null || mapped == null) {
            if (existing == null) {
                trackerDao.upsertEntry(entry)
            }
            trackerDao.upsertMapping(
                TrackerIdentityMappingEntity(
                    userId = uid,
                    providerName = providerName,
                    providerContentId = providerContentId,
                    trackerId = entry.id,
                    category = entry.category,
                    tmdbId = entry.tmdbId ?: resolvedTmdbId,
                    anilistId = entry.anilistId ?: resolvedAnilistId
                )
            )
        }

        trackerDao.insertSession(
            TrackerPlaybackSessionEntity(
                id = sessionId,
                userId = uid,
                trackerId = entry.id,
                category = entry.category,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                uniqueWatchedMs = uniqueWatchedMs,
                totalDurationMs = totalDurationMs,
                completedEvent = completed,
                isRewatch = entry.status == TrackerStatus.REWATCHING.key,
                startedAtMs = (now - uniqueWatchedMs).coerceAtLeast(0L),
                endedAtMs = now
            )
        )

        val inferredRuntimeMin = if (entry.runtimeMinutes > 0) {
            entry.runtimeMinutes
        } else if (totalDurationMs > 0L) {
            (totalDurationMs / 60_000L).toInt()
        } else {
            0
        }

        if (cat == TrackerCategory.MOVIE) {
            val pct = if (totalDurationMs > 0L) ((currentPositionMs.toFloat() / totalDurationMs.toFloat()) * 100f).coerceIn(0f, 100f) else entry.progressPercent
            val done = completed || entry.status == TrackerStatus.COMPLETED.key
            val nextStatus = if (done) TrackerStatus.COMPLETED.key else TrackerStatus.WATCHING.key
            val updated = entry.copy(
                status = nextStatus,
                progressPercent = if (done) 100f else pct,
                runtimeMinutes = inferredRuntimeMin,
                watchedDurationMs = maxOf(entry.watchedDurationMs, currentPositionMs),
                totalDurationMs = if (totalDurationMs > 0L) totalDurationMs else entry.totalDurationMs,
                lastWatchedAtMs = now,
                completedDateMs = if (completed) (entry.completedDateMs ?: now) else entry.completedDateMs,
                updatedAt = now
            )
            trackerDao.upsertEntry(updated)
        } else {
            val ep = trackerDao.getEpisode(uid, entry.id, seasonNumber, episodeNumber)
                ?: TrackerEpisodeEntity(
                    userId = uid,
                    trackerId = entry.id,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    title = "Episode $episodeNumber"
                )
            val pct = if (totalDurationMs > 0L) ((currentPositionMs.toFloat() / totalDurationMs.toFloat()) * 100f).coerceIn(0f, 100f) else ep.progressPercent
            trackerDao.upsertEpisode(
                ep.copy(
                    watched = ep.watched || completed,
                    progressPercent = if (ep.watched || completed) 100f else pct,
                    positionMs = currentPositionMs,
                    durationMs = totalDurationMs,
                    watchedAtMs = if (completed) (ep.watchedAtMs ?: now) else ep.watchedAtMs,
                    updatedAt = now
                )
            )
            val newlyWatched = completed && !ep.watched
            val flags = if (newlyWatched) trackerDao.getEpisodesList(uid, entry.id).filter { it.watched } else emptyList()
            val count = if (!newlyWatched) entry.watchedEpisodes else if (cat == TrackerCategory.ANIME) {
                val previous = flags.filterNot { it.seasonNumber == seasonNumber && it.episodeNumber == episodeNumber }
                var prefix = entry.watchedEpisodes
                for (flag in previous.sortedByDescending { it.episodeNumber }) {
                    if (flag.episodeNumber <= prefix) break
                    prefix = (prefix - 1).coerceAtLeast(0)
                }
                maxOf(entry.watchedEpisodes, prefix + flags.count { it.episodeNumber > prefix })
            } else maxOf(flags.size, entry.watchedEpisodes + 1)
            val advanced = count > entry.watchedEpisodes
            val status = if (!advanced && entry.status in setOf(TrackerStatus.COMPLETED.key, TrackerStatus.CAUGHT_UP.key))
                entry.status else TrackerProgressEngine.resolveSeriesStatusAfterUpdate(
                    TrackerStatus.WATCHING.key, entry.airingStatus, count, entry.releasedEpisodes, entry.totalEpisodes)
            val statusChanged = existing == null || status != entry.status
            val updated = entry.copy(
                watchedEpisodes = count, currentSeason = seasonNumber, currentEpisode = episodeNumber,
                status = status, progressPercent = TrackerProgressEngine.computePercent(count, entry.totalEpisodes),
                runtimeMinutes = inferredRuntimeMin,
                totalDurationMs = if (totalDurationMs > 0L) totalDurationMs else entry.totalDurationMs,
                startDateMs = entry.startDateMs ?: now, lastWatchedAtMs = now, updatedAt = now,
                completedDateMs = if (status == TrackerStatus.COMPLETED.key) entry.completedDateMs ?: now else entry.completedDateMs,
                syncStatus = if (cat == TrackerCategory.ANIME && entry.anilistId != null && (advanced || statusChanged) && aniListAuthManager.accountState.value.connected) "PENDING" else entry.syncStatus
            )
            trackerDao.upsertEntry(updated)
            val safeToPush = if (advanced) flags.all { it.episodeNumber <= count } else true
            if (cat == TrackerCategory.ANIME && entry.anilistId != null && (advanced || statusChanged) &&
                safeToPush && currentUserId() == uid) queueAniListSyncIfEnabled(updated)
        }
    }

    suspend fun backfillMissingRuntimes(maxItems: Int = 25): Int = withContext(Dispatchers.IO) {
        val uid = currentUserId()
        val candidates = trackerDao.getAllEntriesList(uid)
            .filter { e ->
                val needsRuntime = e.runtimeMinutes <= 0 && e.totalDurationMs <= 0L
                val hasProgress = e.status == TrackerStatus.COMPLETED.key ||
                    e.status == TrackerStatus.REWATCHING.key ||
                    e.watchedEpisodes > 0 ||
                    e.watchedDurationMs > 0L ||
                    e.rewatchCount > 0
                needsRuntime && hasProgress && "${uid}_${e.id}" !in runtimeBackfillAttempted
            }
            .take(maxItems)
        var updatedCount = 0
        for (entry in candidates) {
            runtimeBackfillAttempted.add("${uid}_${entry.id}")
            val resolvedRuntime = when (TrackerCategory.fromKey(entry.category)) {
                TrackerCategory.MOVIE -> entry.tmdbId?.let { tid ->
                    runCatching { tmdbRepository.getMovieDetails(tid)?.runtimeMinutes }.getOrNull()
                }
                TrackerCategory.SERIES -> entry.tmdbId?.let { tid ->
                    runCatching { tmdbRepository.getTvDetails(tid)?.runtimeMinutes }.getOrNull()
                }
                TrackerCategory.ANIME -> entry.anilistId?.let { aid ->
                    runCatching { aniListApi.getAnimeDetails(aid)?.item?.runtimeMinutes }.getOrNull()
                }
            }?.takeIf { it > 0 } ?: continue
            val latest = trackerDao.getEntryById(uid, entry.id) ?: continue
            if (latest.runtimeMinutes <= 0) {
                trackerDao.upsertEntry(
                    latest.copy(
                        runtimeMinutes = resolvedRuntime,
                        totalDurationMs = if (latest.totalDurationMs > 0L) latest.totalDurationMs else resolvedRuntime.toLong() * 60_000L,
                        metadataUpdatedAt = System.currentTimeMillis()
                    )
                )
                updatedCount++
            }
        }
        updatedCount
    }

    private fun mediaItemToSearchItem(item: MediaItem, category: TrackerCategory): TrackerSearchItem {
        val id = item.tmdbId ?: item.id.substringAfterLast(":").toIntOrNull()
        val keyPrefix = if (category == TrackerCategory.MOVIE) "tmdb_movie" else "tmdb_tv"
        return TrackerSearchItem(
            canonicalKey = "$keyPrefix:${id ?: item.id}",
            category = category,
            tmdbId = id,
            title = item.title,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl ?: item.posterUrl,
            overview = item.overview.orEmpty(),
            genres = item.genres,
            releaseYear = item.year.orEmpty(),
            mediaFormat = if (category == TrackerCategory.MOVIE) "MOVIE" else "TV",
            communityRating = item.rating?.toFloat() ?: 0f
        )
    }
}
