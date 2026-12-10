package com.sumanonline.sumanmovies.data.remote.firebase

import android.os.Build
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.data.auth.AuthUser
import com.sumanonline.sumanmovies.data.local.AppDatabase
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.data.local.entities.FavoriteEntity
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.repository.SearchHistoryManager
import com.sumanonline.sumanmovies.data.repository.ServerSelectionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class CloudSyncState(
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val lastError: String? = null
)

data class LinkedDevice(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String,
    val platform: String,
    val appVersion: String,
    val linkedAt: Long,
    val lastActiveAt: Long,
    val status: String = "active"
)

class FirestoreUserSyncManager(
    private val database: AppDatabase,
    private val preferencesManager: AppPreferencesManager,
    private val searchHistoryManager: SearchHistoryManager,
    private val serverSelectionManager: ServerSelectionManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val firestore: FirebaseFirestore = Firebase.firestore.apply {
        firestoreSettings = firestoreSettings {
            setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
        }
    }

    private val _syncState = MutableStateFlow(
        CloudSyncState(lastSyncedAt = preferencesManager.lastCloudSyncAt.value)
    )
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    val currentDeviceId: String = preferencesManager.getOrCreateDeviceId("mob")

    private val _linkedDevices = MutableStateFlow<List<LinkedDevice>>(emptyList())
    val linkedDevices: StateFlow<List<LinkedDevice>> = _linkedDevices.asStateFlow()

    @Volatile
    private var activeUid: String? = null

    @Volatile
    private var activeUser: AuthUser? = null

    private val listenerRegistrations = mutableListOf<ListenerRegistration>()
    private val watchProgressThrottleJobs = ConcurrentHashMap<String, Job>()
    private val lastWatchProgressWriteMs = ConcurrentHashMap<String, Long>()
    private var preferencesDebounceJob: Job? = null

    init {
        preferencesManager.onPreferencesChanged = {
            if (activeUid != null) {
                preferencesDebounceJob?.cancel()
                preferencesDebounceJob = scope.launch {
                    delay(800L)
                    pushPreferencesToCloud()
                    pushUserProfileDisplayName()
                }
            }
        }
    }

    fun onAuthStateChanged(user: AuthUser?) {
        if (user == null) {
            detachListenersOnly()
            activeUid = null
            activeUser = null
            _linkedDevices.value = emptyList()
            _syncState.value = _syncState.value.copy(isSyncing = false)
            return
        }

        val uidChanged = activeUid != user.uid
        activeUid = user.uid
        activeUser = user
        if (uidChanged) {
            scope.launch {
                performInitialSync(user)
            }
        }
    }

    suspend fun syncNow() {
        val user = activeUser ?: return
        performInitialSync(user)
    }

    suspend fun onUserSignedOut(clearLocalActivity: Boolean) {
        val uid = activeUid
        if (uid != null) {
            runCatching {
                userDoc(uid).collection(COL_LINKED_DEVICES).document(currentDeviceId).delete().await()
            }
        }
        detachListenersOnly()
        activeUid = null
        activeUser = null
        _linkedDevices.value = emptyList()
        preferencesManager.clearUserName()
        if (clearLocalActivity) {
            database.watchHistoryDao().clearAll()
            database.favoriteDao().clearAll()
            searchHistoryManager.clearSearchHistory()
            serverSelectionManager.clearAll()
            preferencesManager.setLastSignedInUid(null)
            preferencesManager.setLastCloudSyncAt(0L)
        }
        _syncState.value = CloudSyncState(
            isSyncing = false,
            lastSyncedAt = preferencesManager.lastCloudSyncAt.value,
            lastError = null
        )
    }

    fun syncWatchProgress(entity: WatchHistoryEntity, forceImmediate: Boolean = false) {
        val uid = activeUid ?: return
        val key = entity.id
        val now = System.currentTimeMillis()
        val lastWrite = lastWatchProgressWriteMs[key] ?: 0L

        if (forceImmediate || entity.isCompleted || now - lastWrite >= WATCH_PROGRESS_THROTTLE_MS) {
            watchProgressThrottleJobs.remove(key)?.cancel()
            lastWatchProgressWriteMs[key] = now
            scope.launch {
                writeWatchHistoryEntity(uid, entity)
                if (entity.isCompleted) {
                    logActivity(
                        uid = uid,
                        actionType = "WATCH_COMPLETED",
                        mediaId = entity.mediaId,
                        title = entity.title
                    )
                }
            }
        } else {
            watchProgressThrottleJobs[key]?.cancel()
            watchProgressThrottleJobs[key] = scope.launch {
                delay(WATCH_PROGRESS_THROTTLE_MS)
                lastWatchProgressWriteMs[key] = System.currentTimeMillis()
                writeWatchHistoryEntity(uid, entity)
            }
        }
    }

    fun deleteWatchHistoryEntry(id: String) {
        val uid = activeUid ?: return
        watchProgressThrottleJobs.remove(id)?.cancel()
        scope.launch {
            runCatching {
                userDoc(uid).collection(COL_WATCH_HISTORY)
                    .document(safeDocId(id))
                    .delete()
                    .await()
                updateProfileStats(uid)
            }
        }
    }

    fun removeContinueWatchingByMedia(mediaId: String) {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                val snapshot = userDoc(uid).collection(COL_WATCH_HISTORY)
                    .whereEqualTo("mediaId", mediaId)
                    .whereEqualTo("isCompleted", false)
                    .get()
                    .await()
                if (!snapshot.isEmpty) {
                    commitBatchedOperations(
                        snapshot.documents.map { doc -> { batch -> batch.delete(doc.reference) } }
                    )
                    updateProfileStats(uid)
                }
            }
        }
    }

    fun markContinueWatchingCompletedByMedia(mediaId: String) {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                val snapshot = userDoc(uid).collection(COL_WATCH_HISTORY)
                    .whereEqualTo("mediaId", mediaId)
                    .whereEqualTo("isCompleted", false)
                    .get()
                    .await()
                if (!snapshot.isEmpty) {
                    commitBatchedOperations(
                        snapshot.documents.map { doc ->
                            { batch ->
                                batch.update(
                                    doc.reference,
                                    mapOf(
                                        "isCompleted" to true,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    fun clearContinueWatching() {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                val snapshot = userDoc(uid).collection(COL_WATCH_HISTORY)
                    .whereEqualTo("isCompleted", false)
                    .get()
                    .await()
                if (!snapshot.isEmpty) {
                    commitBatchedOperations(
                        snapshot.documents.map { doc -> { batch -> batch.delete(doc.reference) } }
                    )
                    updateProfileStats(uid)
                }
            }
        }
    }

    fun clearAllWatchHistory() {
        val uid = activeUid ?: return
        watchProgressThrottleJobs.values.forEach { it.cancel() }
        watchProgressThrottleJobs.clear()
        scope.launch {
            runCatching {
                val snapshot = userDoc(uid).collection(COL_WATCH_HISTORY).get().await()
                if (!snapshot.isEmpty) {
                    commitBatchedOperations(
                        snapshot.documents.map { doc -> { batch -> batch.delete(doc.reference) } }
                    )
                    updateProfileStats(uid)
                }
            }
        }
    }

    fun syncFavoriteAdded(entity: FavoriteEntity) {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                userDoc(uid).collection(COL_WATCHLIST)
                    .document(safeDocId(entity.id))
                    .set(entity.toFirestoreMap(uid), SetOptions.merge())
                    .await()
                updateProfileStats(uid)
                logActivity(
                    uid = uid,
                    actionType = "WATCHLIST_ADD",
                    mediaId = entity.id,
                    title = entity.title
                )
            }
        }
    }

    fun syncFavoriteRemoved(mediaId: String) {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                userDoc(uid).collection(COL_WATCHLIST)
                    .document(safeDocId(mediaId))
                    .delete()
                    .await()
                updateProfileStats(uid)
                logActivity(
                    uid = uid,
                    actionType = "WATCHLIST_REMOVE",
                    mediaId = mediaId
                )
            }
        }
    }

    fun syncSearchQueryAdded(query: String) {
        val uid = activeUid ?: return
        val clean = query.trim()
        if (clean.length < 2) return
        scope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                userDoc(uid).collection(COL_SEARCH_HISTORY)
                    .document(safeDocId(clean.lowercase()))
                    .set(
                        mapOf(
                            "uid" to uid,
                            "query" to clean.take(200),
                            "searchedAt" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }
        }
    }

    fun syncSearchQueryRemoved(query: String) {
        val uid = activeUid ?: return
        val clean = query.trim()
        if (clean.isBlank()) return
        scope.launch {
            runCatching {
                userDoc(uid).collection(COL_SEARCH_HISTORY)
                    .document(safeDocId(clean.lowercase()))
                    .delete()
                    .await()
            }
        }
    }

    fun clearSearchHistory() {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                val snapshot = userDoc(uid).collection(COL_SEARCH_HISTORY).get().await()
                if (!snapshot.isEmpty) {
                    commitBatchedOperations(
                        snapshot.documents.map { doc -> { batch -> batch.delete(doc.reference) } }
                    )
                }
            }
        }
    }

    fun syncServerSelection(mediaId: String, serverId: String) {
        val uid = activeUid ?: return
        scope.launch {
            runCatching {
                userDoc(uid).collection(COL_SERVER_PREFS)
                    .document(safeDocId(mediaId))
                    .set(
                        mapOf(
                            "uid" to uid,
                            "mediaId" to mediaId.take(500),
                            "serverId" to serverId.take(64),
                            "updatedAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }
        }
    }

    fun logDownloadStarted(mediaId: String, title: String, quality: String) {
        val uid = activeUid ?: return
        scope.launch {
            updateProfileStats(uid)
            logActivity(
                uid = uid,
                actionType = "DOWNLOAD_STARTED",
                mediaId = mediaId,
                title = title,
                metadata = mapOf("quality" to quality)
            )
        }
    }

    private suspend fun performInitialSync(user: AuthUser) {
        syncMutex.withLock {
            val uid = user.uid
            _syncState.value = _syncState.value.copy(isSyncing = true, lastError = null)
            try {
                val previousUid = preferencesManager.getLastSignedInUid()
                val switchingAccount = previousUid != null && previousUid != uid
                if (switchingAccount) {
                    database.watchHistoryDao().clearAll()
                    database.favoriteDao().clearAll()
                    searchHistoryManager.clearSearchHistory()
                    serverSelectionManager.clearAll()
                }
                preferencesManager.setLastSignedInUid(uid)

                syncProfileDocument(user)
                registerCurrentDevice(uid)
                mergeWatchlist(uid)
                mergeWatchHistory(uid)
                mergeSearchHistory(uid)
                mergeServerPreferences(uid)
                mergeAppPreferences(uid)
                updateProfileStats(uid)
                logActivity(uid = uid, actionType = "SIGN_IN")

                attachRealtimeListeners(uid)

                val syncedAt = System.currentTimeMillis()
                preferencesManager.setLastCloudSyncAt(syncedAt)
                _syncState.value = CloudSyncState(
                    isSyncing = false,
                    lastSyncedAt = syncedAt,
                    lastError = null
                )
            } catch (e: Exception) {
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    lastError = e.localizedMessage ?: "Cloud sync failed."
                )
            }
        }
    }

    private suspend fun syncProfileDocument(user: AuthUser) {
        val uid = user.uid
        val docRef = userDoc(uid)
        val existing = docRef.get().await()
        val remoteName = existing.getString("displayName")
            ?.trim()
            ?.takeIf {
                it.isNotBlank() &&
                    !it.equals("Suman User", ignoreCase = true) &&
                    !it.equals("SumanMovies User", ignoreCase = true)
            }
        val localName = preferencesManager.userName.value.trim()
        val googleName = user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
        val resolvedName = when {
            remoteName != null -> {
                preferencesManager.applyRemoteUserName(remoteName)
                remoteName
            }
            localName.isNotBlank() -> localName
            googleName != null -> {
                preferencesManager.applyRemoteUserName(googleName)
                googleName
            }
            else -> "Member"
        }

        val payload = mutableMapOf<String, Any>(
            "uid" to uid,
            "email" to (user.email ?: ""),
            "displayName" to resolvedName.take(80),
            "authProvider" to "google.com",
            "lastLoginAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!user.photoUrl.isNullOrBlank()) {
            payload["photoUrl"] = user.photoUrl
        }
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(payload, SetOptions.merge()).await()
    }

    private suspend fun mergeWatchlist(uid: String) {
        val collection = userDoc(uid).collection(COL_WATCHLIST)
        val remoteDocs = collection.get().await()
        val remoteMap = remoteDocs.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: return@mapNotNull null
            val title = doc.getString("title") ?: return@mapNotNull null
            val mediaType = doc.getString("mediaType") ?: "MOVIE"
            FavoriteEntity(
                id = id,
                title = title,
                mediaType = mediaType,
                posterUrl = doc.getString("posterUrl"),
                year = doc.getString("year"),
                rating = (doc.get("rating") as? Number)?.toFloat(),
                addedTimestamp = (doc.get("addedTimestamp") as? Number)?.toLong() ?: 0L
            )
        }.associateBy { it.id }

        val localList = database.favoriteDao().getAllFavoritesList()
        val localMap = localList.associateBy { it.id }

        val toInsertLocal = mutableListOf<FavoriteEntity>()
        val toPushRemote = mutableListOf<FavoriteEntity>()

        for ((id, remoteItem) in remoteMap) {
            val localItem = localMap[id]
            if (localItem == null || remoteItem.addedTimestamp > localItem.addedTimestamp) {
                toInsertLocal.add(remoteItem)
            }
        }
        for ((id, localItem) in localMap) {
            val remoteItem = remoteMap[id]
            if (remoteItem == null || localItem.addedTimestamp > remoteItem.addedTimestamp) {
                toPushRemote.add(localItem)
            }
        }

        if (toInsertLocal.isNotEmpty()) {
            database.favoriteDao().insertAll(toInsertLocal)
        }
        if (toPushRemote.isNotEmpty()) {
            commitBatchedOperations(
                toPushRemote.map { entity ->
                    { batch ->
                        batch.set(
                            collection.document(safeDocId(entity.id)),
                            entity.toFirestoreMap(uid),
                            SetOptions.merge()
                        )
                    }
                }
            )
        }
    }

    private suspend fun mergeWatchHistory(uid: String) {
        val collection = userDoc(uid).collection(COL_WATCH_HISTORY)
        val remoteDocs = collection.get().await()
        val remoteMap = remoteDocs.documents.mapNotNull { doc ->
            doc.toWatchHistoryEntity()
        }.associateBy { it.id }

        val localList = database.watchHistoryDao().getAllHistoryList()
        val localMap = localList.associateBy { it.id }

        val toInsertLocal = mutableListOf<WatchHistoryEntity>()
        val toPushRemote = mutableListOf<WatchHistoryEntity>()

        for ((id, remoteItem) in remoteMap) {
            val localItem = localMap[id]
            if (localItem == null || remoteItem.lastWatchedTimestamp > localItem.lastWatchedTimestamp) {
                toInsertLocal.add(remoteItem)
            }
        }
        for ((id, localItem) in localMap) {
            val remoteItem = remoteMap[id]
            if (remoteItem == null || localItem.lastWatchedTimestamp > remoteItem.lastWatchedTimestamp) {
                toPushRemote.add(localItem)
            }
        }

        if (toInsertLocal.isNotEmpty()) {
            database.watchHistoryDao().insertAll(toInsertLocal)
        }
        if (toPushRemote.isNotEmpty()) {
            commitBatchedOperations(
                toPushRemote.map { entity ->
                    { batch ->
                        batch.set(
                            collection.document(safeDocId(entity.id)),
                            entity.toFirestoreMap(uid),
                            SetOptions.merge()
                        )
                    }
                }
            )
        }
    }

    private suspend fun mergeSearchHistory(uid: String) {
        val collection = userDoc(uid).collection(COL_SEARCH_HISTORY)
        val remoteDocs = collection.get().await()
        val remoteQueries = remoteDocs.documents.mapNotNull { doc ->
            val q = doc.getString("query")?.trim() ?: return@mapNotNull null
            val ts = (doc.get("searchedAt") as? Number)?.toLong() ?: 0L
            q to ts
        }

        val localQueries = searchHistoryManager.getSearchHistory()
        val merged = linkedMapOf<String, Pair<String, Long>>()

        for ((q, ts) in remoteQueries) {
            val key = q.lowercase()
            val prev = merged[key]
            if (prev == null || ts > prev.second) {
                merged[key] = q to ts
            }
        }
        val baseNow = System.currentTimeMillis()
        localQueries.forEachIndexed { idx, q ->
            val key = q.lowercase()
            if (!merged.containsKey(key)) {
                merged[key] = q to (baseNow - idx)
            }
        }

        val sortedQueries = merged.values
            .sortedByDescending { it.second }
            .map { it.first }
            .take(12)

        searchHistoryManager.replaceSearchHistory(sortedQueries)

        val remoteKeys = remoteQueries.map { it.first.lowercase() }.toSet()
        val missingRemote = localQueries.filter { it.lowercase() !in remoteKeys }
        if (missingRemote.isNotEmpty()) {
            commitBatchedOperations(
                missingRemote.mapIndexed { idx, q ->
                    { batch ->
                        batch.set(
                            collection.document(safeDocId(q.lowercase())),
                            mapOf(
                                "uid" to uid,
                                "query" to q.take(200),
                                "searchedAt" to (baseNow - idx),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            SetOptions.merge()
                        )
                    }
                }
            )
        }
    }

    private suspend fun mergeServerPreferences(uid: String) {
        val collection = userDoc(uid).collection(COL_SERVER_PREFS)
        val remoteDocs = collection.get().await()
        val remoteIds = mutableSetOf<String>()
        for (doc in remoteDocs.documents) {
            val mediaId = doc.getString("mediaId") ?: continue
            val serverId = doc.getString("serverId") ?: continue
            remoteIds.add(mediaId)
            serverSelectionManager.setSelectedServerId(mediaId, serverId)
        }

        val localSelections = serverSelectionManager.getAllSelections()
        val missingRemote = localSelections.filterKeys { it !in remoteIds }
        if (missingRemote.isNotEmpty()) {
            val now = System.currentTimeMillis()
            commitBatchedOperations(
                missingRemote.entries.map { (mediaId, serverId) ->
                    { batch ->
                        batch.set(
                            collection.document(safeDocId(mediaId)),
                            mapOf(
                                "uid" to uid,
                                "mediaId" to mediaId.take(500),
                                "serverId" to serverId.take(64),
                                "updatedAt" to now
                            ),
                            SetOptions.merge()
                        )
                    }
                }
            )
        }
    }

    private suspend fun mergeAppPreferences(uid: String) {
        val docRef = userDoc(uid).collection(COL_SETTINGS).document(DOC_PREFERENCES)
        val snapshot = docRef.get().await()
        if (snapshot.exists()) {
            val remoteData = snapshot.data ?: emptyMap()
            val remoteUpdatedAt = (remoteData["updatedAt"] as? Number)?.toLong() ?: 0L
            val localUpdatedAt = preferencesManager.getPreferencesUpdatedAt()
            if (remoteUpdatedAt >= localUpdatedAt) {
                preferencesManager.applyRemotePreferences(remoteData)
                return
            }
        }
        val payload = preferencesManager.exportSyncablePreferences().toMutableMap()
        payload["uid"] = uid
        docRef.set(payload, SetOptions.merge()).await()
    }

    private suspend fun pushPreferencesToCloud() {
        val uid = activeUid ?: return
        runCatching {
            val payload = preferencesManager.exportSyncablePreferences().toMutableMap()
            payload["uid"] = uid
            userDoc(uid).collection(COL_SETTINGS)
                .document(DOC_PREFERENCES)
                .set(payload, SetOptions.merge())
                .await()
        }
    }

    private suspend fun pushUserProfileDisplayName() {
        val uid = activeUid ?: return
        val displayName = preferencesManager.userName.value.trim()
        if (displayName.isBlank()) return
        runCatching {
            userDoc(uid).set(
                mapOf(
                    "uid" to uid,
                    "displayName" to displayName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
    }

    private fun attachRealtimeListeners(uid: String) {
        detachListenersOnly()
        val root = userDoc(uid)

        val devicesListener = root.collection(COL_LINKED_DEVICES)
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val parsed = snapshot.documents.mapNotNull { doc ->
                    val id = doc.getString("deviceId") ?: doc.id
                    val name = doc.getString("deviceName") ?: return@mapNotNull null
                    val type = doc.getString("deviceType") ?: "tv"
                    val platform = doc.getString("platform") ?: "Android"
                    val version = doc.getString("appVersion") ?: ""
                    val linkedAt = (doc.get("linkedAt") as? Number)?.toLong() ?: 0L
                    val lastActiveAt = (doc.get("lastActiveAt") as? Number)?.toLong() ?: linkedAt
                    val status = doc.getString("status") ?: "active"
                    if (status == "revoked") return@mapNotNull null
                    LinkedDevice(
                        deviceId = id,
                        deviceName = name,
                        deviceType = type,
                        platform = platform,
                        appVersion = version,
                        linkedAt = linkedAt,
                        lastActiveAt = lastActiveAt,
                        status = status
                    )
                }

                val grouped = parsed.groupBy {
                    it.deviceName.trim().lowercase() to it.deviceType.trim().lowercase()
                }
                val deduped = mutableListOf<LinkedDevice>()
                val staleIds = mutableListOf<String>()
                for ((_, group) in grouped) {
                    val winner = group.sortedWith(
                        compareByDescending<LinkedDevice> { it.deviceId == currentDeviceId }
                            .thenByDescending { !it.deviceId.startsWith("tv_") }
                            .thenByDescending { it.appVersion.isNotBlank() }
                            .thenByDescending { it.lastActiveAt }
                    ).first()
                    deduped.add(winner)
                    for (item in group) {
                        if (item.deviceId != winner.deviceId) {
                            staleIds.add(item.deviceId)
                        }
                    }
                }
                if (staleIds.isNotEmpty()) {
                    scope.launch {
                        staleIds.forEach { staleId ->
                            runCatching {
                                root.collection(COL_LINKED_DEVICES).document(staleId).delete().await()
                            }
                        }
                    }
                }

                _linkedDevices.value = deduped.sortedWith(
                    compareByDescending<LinkedDevice> { it.deviceId == currentDeviceId }
                        .thenByDescending { it.lastActiveAt }
                )
            }
        listenerRegistrations.add(devicesListener)

        val favListener = root.collection(COL_WATCHLIST)
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null || snapshot == null || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                scope.launch {
                    val items = snapshot.documents.mapNotNull { doc ->
                        val id = doc.getString("id") ?: return@mapNotNull null
                        val title = doc.getString("title") ?: return@mapNotNull null
                        FavoriteEntity(
                            id = id,
                            title = title,
                            mediaType = doc.getString("mediaType") ?: "MOVIE",
                            posterUrl = doc.getString("posterUrl"),
                            year = doc.getString("year"),
                            rating = (doc.get("rating") as? Number)?.toFloat(),
                            addedTimestamp = (doc.get("addedTimestamp") as? Number)?.toLong() ?: 0L
                        )
                    }
                    val remoteIds = items.map { it.id }.toSet()
                    val localItems = database.favoriteDao().getAllFavoritesList()
                    for (local in localItems) {
                        if (local.id !in remoteIds) {
                            database.favoriteDao().deleteById(local.id)
                        }
                    }
                    if (items.isNotEmpty()) {
                        database.favoriteDao().insertAll(items)
                    }
                }
            }
        listenerRegistrations.add(favListener)

        val historyListener = root.collection(COL_WATCH_HISTORY)
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null || snapshot == null || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                scope.launch {
                    val items = snapshot.documents.mapNotNull { it.toWatchHistoryEntity() }
                    val remoteIds = items.map { it.id }.toSet()
                    val localItems = database.watchHistoryDao().getAllHistoryList()
                    for (local in localItems) {
                        if (local.id !in remoteIds) {
                            database.watchHistoryDao().deleteById(local.id)
                        }
                    }
                    val toUpdate = items.filter { remote ->
                        val local = localItems.find { it.id == remote.id }
                        local == null || remote.lastWatchedTimestamp > local.lastWatchedTimestamp || remote.isCompleted != local.isCompleted
                    }
                    if (toUpdate.isNotEmpty()) {
                        database.watchHistoryDao().insertAll(toUpdate)
                    }
                }
            }
        listenerRegistrations.add(historyListener)

        val prefsListener = root.collection(COL_SETTINGS).document(DOC_PREFERENCES)
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists() || snapshot.metadata.hasPendingWrites()) {
                    return@addSnapshotListener
                }
                snapshot.data?.let { data ->
                    preferencesManager.applyRemotePreferences(data)
                }
            }
        listenerRegistrations.add(prefsListener)
    }

    private fun detachListenersOnly() {
        listenerRegistrations.forEach { it.remove() }
        listenerRegistrations.clear()
        watchProgressThrottleJobs.values.forEach { it.cancel() }
        watchProgressThrottleJobs.clear()
        preferencesDebounceJob?.cancel()
    }

    private suspend fun writeWatchHistoryEntity(uid: String, entity: WatchHistoryEntity) {
        runCatching {
            userDoc(uid).collection(COL_WATCH_HISTORY)
                .document(safeDocId(entity.id))
                .set(entity.toFirestoreMap(uid), SetOptions.merge())
                .await()
            updateProfileStats(uid)
        }
    }

    private suspend fun updateProfileStats(uid: String) {
        runCatching {
            val watchlistCount = database.favoriteDao().getAllFavoritesList().size
            val historyCount = database.watchHistoryDao().getAllHistoryList().size
            val downloadsCount = database.downloadDao().getAllDownloadsList().size
            userDoc(uid).set(
                mapOf(
                    "uid" to uid,
                    "stats" to mapOf(
                        "watchlistCount" to watchlistCount,
                        "historyCount" to historyCount,
                        "downloadsCount" to downloadsCount
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
    }

    private suspend fun logActivity(
        uid: String,
        actionType: String,
        mediaId: String? = null,
        title: String? = null,
        metadata: Map<String, Any>? = null
    ) {
        runCatching {
            val payload = mutableMapOf<String, Any>(
                "uid" to uid,
                "actionType" to actionType,
                "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}".take(80),
                "appVersion" to BuildConfig.VERSION_NAME,
                "timestamp" to System.currentTimeMillis()
            )
            if (!mediaId.isNullOrBlank()) payload["mediaId"] = mediaId.take(500)
            if (!title.isNullOrBlank()) payload["title"] = title.take(200)
            if (!metadata.isNullOrEmpty()) payload["metadata"] = metadata

            userDoc(uid).collection(COL_ACTIVITY_LOGS)
                .add(payload)
                .await()
        }
    }

    private suspend fun commitBatchedOperations(
        operations: List<(com.google.firebase.firestore.WriteBatch) -> Unit>
    ) {
        for (chunk in operations.chunked(MAX_BATCH_OPS)) {
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    suspend fun removeLinkedDevice(deviceId: String): Result<Unit> {
        val uid = activeUid ?: return Result.failure(IllegalStateException("Not signed in"))
        _linkedDevices.value = _linkedDevices.value.filterNot { it.deviceId == deviceId }
        return runCatching {
            userDoc(uid).collection(COL_LINKED_DEVICES).document(deviceId).delete().await()
        }
    }

    suspend fun registerApprovedTvDevice(sessionId: String?, deviceName: String) {
        val now = System.currentTimeMillis()
        val devId = if (!sessionId.isNullOrBlank()) "tv_$sessionId" else "tv_${java.util.UUID.randomUUID()}"
        val cleanName = deviceName.trim().ifBlank { "Android TV" }.take(120)
        val hasRealEntry = _linkedDevices.value.any {
            it.deviceType.equals("tv", ignoreCase = true) &&
                it.deviceName.equals(cleanName, ignoreCase = true) &&
                !it.deviceId.startsWith("tv_")
        }
        if (hasRealEntry) return
        val device = LinkedDevice(
            deviceId = devId,
            deviceName = cleanName,
            deviceType = "tv",
            platform = "Android TV",
            appVersion = "",
            linkedAt = now,
            lastActiveAt = now,
            status = "active"
        )
        _linkedDevices.value = (_linkedDevices.value.filterNot {
            it.deviceId == devId ||
                (it.deviceType.equals("tv", ignoreCase = true) && it.deviceName.equals(cleanName, ignoreCase = true))
        } + device).sortedWith(
            compareByDescending<LinkedDevice> { it.deviceId == currentDeviceId }
                .thenByDescending { it.lastActiveAt }
        )
    }

    private suspend fun registerCurrentDevice(uid: String) {
        val now = System.currentTimeMillis()
        val ref = userDoc(uid).collection(COL_LINKED_DEVICES).document(currentDeviceId)
        val existingLinkedAt = runCatching {
            (ref.get().await().get("linkedAt") as? Number)?.toLong()
        }.getOrNull() ?: now
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val rawName = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model".trim()
        }
        val deviceName = rawName.ifBlank { "Android Phone" }.take(120)
        val payload = mapOf(
            "uid" to uid,
            "deviceId" to currentDeviceId,
            "deviceName" to deviceName,
            "deviceType" to "mobile",
            "platform" to "Android",
            "appVersion" to BuildConfig.VERSION_NAME.take(40),
            "status" to "active",
            "linkedAt" to existingLinkedAt,
            "lastActiveAt" to now
        )
        ref.set(payload, SetOptions.merge()).await()
    }

    private fun userDoc(uid: String) = firestore.collection(COL_USERS).document(uid)

    private fun safeDocId(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun FavoriteEntity.toFirestoreMap(uid: String): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "uid" to uid,
            "id" to id.take(500),
            "title" to title.take(300),
            "mediaType" to mediaType.take(40),
            "addedTimestamp" to addedTimestamp,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!posterUrl.isNullOrBlank()) map["posterUrl"] = posterUrl.take(1000)
        if (!year.isNullOrBlank()) map["year"] = year.take(20)
        if (rating != null) map["rating"] = rating.toDouble()
        return map
    }

    private fun WatchHistoryEntity.toFirestoreMap(uid: String): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "uid" to uid,
            "id" to id.take(500),
            "mediaId" to mediaId.take(500),
            "title" to title.take(300),
            "mediaType" to mediaType.take(40),
            "seasonNumber" to seasonNumber,
            "episodeNumber" to episodeNumber,
            "positionMs" to positionMs,
            "durationMs" to durationMs,
            "isCompleted" to isCompleted,
            "lastWatchedTimestamp" to lastWatchedTimestamp,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!posterUrl.isNullOrBlank()) map["posterUrl"] = posterUrl.take(1000)
        if (!backdropUrl.isNullOrBlank()) map["backdropUrl"] = backdropUrl.take(1000)
        if (!stillUrl.isNullOrBlank()) map["stillUrl"] = stillUrl.take(1000)
        if (!providerName.isNullOrBlank()) map["providerName"] = providerName.take(80)
        if (!providerDataType.isNullOrBlank()) map["providerDataType"] = providerDataType.take(20)
        return map
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toWatchHistoryEntity(): WatchHistoryEntity? {
        val id = getString("id") ?: return null
        val mediaId = getString("mediaId") ?: return null
        val title = getString("title") ?: return null
        return WatchHistoryEntity(
            id = id,
            mediaId = mediaId,
            title = title,
            mediaType = getString("mediaType") ?: "MOVIE",
            posterUrl = getString("posterUrl"),
            backdropUrl = getString("backdropUrl"),
            stillUrl = getString("stillUrl"),
            seasonNumber = (get("seasonNumber") as? Number)?.toInt() ?: 1,
            episodeNumber = (get("episodeNumber") as? Number)?.toInt() ?: 1,
            positionMs = (get("positionMs") as? Number)?.toLong() ?: 0L,
            durationMs = (get("durationMs") as? Number)?.toLong() ?: 0L,
            isCompleted = getBoolean("isCompleted") ?: false,
            lastWatchedTimestamp = (get("lastWatchedTimestamp") as? Number)?.toLong() ?: 0L,
            providerName = getString("providerName"),
            providerDataType = getString("providerDataType")
        )
    }

    companion object {
        private const val COL_USERS = "users"
        private const val COL_WATCHLIST = "watchlist"
        private const val COL_WATCH_HISTORY = "watch_history"
        private const val COL_SEARCH_HISTORY = "search_history"
        private const val COL_SERVER_PREFS = "server_preferences"
        private const val COL_SETTINGS = "settings"
        private const val DOC_PREFERENCES = "preferences"
        private const val COL_ACTIVITY_LOGS = "activity_logs"
        private const val COL_LINKED_DEVICES = "linked_devices"
        private const val MAX_BATCH_OPS = 400
        private const val WATCH_PROGRESS_THROTTLE_MS = 12_000L
    }
}
