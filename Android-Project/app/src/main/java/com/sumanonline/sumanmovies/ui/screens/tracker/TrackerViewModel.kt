package com.sumanonline.sumanmovies.ui.screens.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.local.tracker.TrackerAiringScheduleEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEpisodeEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerPlaybackSessionEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerUnmatchedActivityEntity
import com.sumanonline.sumanmovies.data.remote.anilist.AniListAccountState
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerCategoryUiState
import com.sumanonline.sumanmovies.data.tracker.TrackerDetailsBundle
import com.sumanonline.sumanmovies.data.tracker.TrackerPreferences
import com.sumanonline.sumanmovies.data.tracker.TrackerProgressEngine
import com.sumanonline.sumanmovies.data.tracker.TrackerRepository
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import com.sumanonline.sumanmovies.data.tracker.TrackerSort
import com.sumanonline.sumanmovies.data.tracker.TrackerStatistics
import com.sumanonline.sumanmovies.data.tracker.TrackerStatsFilter
import com.sumanonline.sumanmovies.data.tracker.TrackerStatus
import com.sumanonline.sumanmovies.data.tracker.TrackerSubTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackerSyncProgress(
    val active: Boolean = false,
    val phase: String = "",
    val detail: String = "",
    val progress: Float = 0f,
    val isDone: Boolean = false,
    val isError: Boolean = false
)

class TrackerViewModel(
    val repository: TrackerRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(TrackerCategory.MOVIE)
    val selectedCategory: StateFlow<TrackerCategory> = _selectedCategory.asStateFlow()

    private val _categoryStates = MutableStateFlow(
        mapOf(
            TrackerCategory.MOVIE to TrackerCategoryUiState(),
            TrackerCategory.SERIES to TrackerCategoryUiState(),
            TrackerCategory.ANIME to TrackerCategoryUiState()
        )
    )
    val categoryStates: StateFlow<Map<TrackerCategory, TrackerCategoryUiState>> = _categoryStates.asStateFlow()

    val allEntries: StateFlow<List<TrackerEntryEntity>> = repository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sessions: StateFlow<List<TrackerPlaybackSessionEntity>> = repository.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unmatchedActivity: StateFlow<List<TrackerUnmatchedActivityEntity>> = repository.observeUnmatched()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unmatchedCount: StateFlow<Int> = repository.observeUnmatchedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val airingSchedule: StateFlow<List<TrackerAiringScheduleEntity>> = repository.observeAiringSchedule()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aniListAccount: StateFlow<AniListAccountState> = repository.aniListAuthManager.accountState
    val preferences: StateFlow<TrackerPreferences> = repository.preferencesManager.state

    private val _discoverFeeds = MutableStateFlow<Map<TrackerCategory, Map<String, List<TrackerSearchItem>>>>(emptyMap())
    val discoverFeeds: StateFlow<Map<TrackerCategory, Map<String, List<TrackerSearchItem>>>> = _discoverFeeds.asStateFlow()

    private val _discoverLoading = MutableStateFlow<Set<TrackerCategory>>(emptySet())
    val discoverLoading: StateFlow<Set<TrackerCategory>> = _discoverLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchLocalOnly = MutableStateFlow(false)
    val searchLocalOnly: StateFlow<Boolean> = _searchLocalOnly.asStateFlow()

    private val _searchResults = MutableStateFlow<List<TrackerSearchItem>>(emptyList())
    val searchResults: StateFlow<List<TrackerSearchItem>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _statsCategory = MutableStateFlow<TrackerCategory?>(null)
    val statsCategory: StateFlow<TrackerCategory?> = _statsCategory.asStateFlow()

    private val _statsTimeFilter = MutableStateFlow(TrackerStatsFilter.ALL_TIME)
    val statsTimeFilter: StateFlow<TrackerStatsFilter> = _statsTimeFilter.asStateFlow()

    val statistics: StateFlow<TrackerStatistics> = combine(
        allEntries,
        sessions,
        _statsCategory,
        _statsTimeFilter
    ) { entries, sessionList, catFilter, timeFilter ->
        TrackerProgressEngine.computeStatistics(
            entries = entries,
            sessions = sessionList,
            categoryFilter = catFilter,
            timeFilter = timeFilter
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackerStatistics())

    private val _detailsBundle = MutableStateFlow<TrackerDetailsBundle?>(null)
    val detailsBundle: StateFlow<TrackerDetailsBundle?> = _detailsBundle.asStateFlow()

    private val _detailsLoading = MutableStateFlow(false)
    val detailsLoading: StateFlow<Boolean> = _detailsLoading.asStateFlow()

    private val _detailsEpisodes = MutableStateFlow<List<TrackerEpisodeEntity>>(emptyList())
    val detailsEpisodes: StateFlow<List<TrackerEpisodeEntity>> = _detailsEpisodes.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncProgress = MutableStateFlow(TrackerSyncProgress())
    val syncProgress: StateFlow<TrackerSyncProgress> = _syncProgress.asStateFlow()

    private var syncDismissJob: Job? = null
    private var lastAutoRefreshMs: Long = 0L

    init {
        refreshOnOpen()
    }

    fun refreshOnOpen() {
        val now = System.currentTimeMillis()
        if (_isSyncing.value || now - lastAutoRefreshMs < 4_000L) return
        lastAutoRefreshMs = now
        viewModelScope.launch {
            runCatching { repository.importWatchHistory() }
            runCatching { repository.backfillMissingRuntimes() }
            runCatching { repository.syncCloudTwoWay() }
            if (aniListAccount.value.connected) {
                runCatching { repository.syncPendingQueue() }
            }
        }
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var searchJob: Job? = null
    private var detailsEpisodeJob: Job? = null

    fun selectCategory(category: TrackerCategory) {
        _selectedCategory.value = category
        val sub = _categoryStates.value[category]?.selectedSubTab ?: TrackerSubTab.MY_LIST
        if (sub == TrackerSubTab.DISCOVER && _discoverFeeds.value[category].isNullOrEmpty()) {
            loadDiscover(category)
        }
    }

    fun selectSubTab(category: TrackerCategory, subTab: TrackerSubTab) {
        updateCategoryState(category) { it.copy(selectedSubTab = subTab) }
        if (subTab == TrackerSubTab.DISCOVER && _discoverFeeds.value[category].isNullOrEmpty()) {
            loadDiscover(category)
        }
    }

    fun selectStatusFilter(category: TrackerCategory, filterKey: String) {
        updateCategoryState(category) { it.copy(selectedStatusFilter = filterKey) }
    }

    fun selectSort(category: TrackerCategory, sort: TrackerSort) {
        updateCategoryState(category) { it.copy(selectedSort = sort) }
    }

    fun toggleGridView(category: TrackerCategory) {
        updateCategoryState(category) { it.copy(isGridView = !it.isGridView) }
    }

    fun setStatsCategory(category: TrackerCategory?) {
        _statsCategory.value = category
    }

    fun setStatsTimeFilter(filter: TrackerStatsFilter) {
        _statsTimeFilter.value = filter
    }

    fun setSearchLocalOnly(localOnly: Boolean) {
        _searchLocalOnly.value = localOnly
        triggerSearch(_searchQuery.value, _selectedCategory.value)
    }

    fun onSearchQueryChanged(query: String, category: TrackerCategory = _selectedCategory.value) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _searchError.value = null
            _searchLoading.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            triggerSearch(query, category)
        }
    }

    fun triggerSearch(query: String, category: TrackerCategory = _selectedCategory.value) {
        val clean = query.trim()
        if (clean.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _searchLoading.value = true
            _searchError.value = null
            try {
                if (_searchLocalOnly.value) {
                    val lower = clean.lowercase()
                    _searchResults.value = allEntries.value
                        .filter { it.category == category.key && (it.title.lowercase().contains(lower) || it.originalTitle.lowercase().contains(lower)) }
                        .map { e ->
                            TrackerSearchItem(
                                canonicalKey = e.canonicalKey,
                                category = TrackerCategory.fromKey(e.category),
                                tmdbId = e.tmdbId,
                                anilistId = e.anilistId,
                                title = e.title,
                                originalTitle = e.originalTitle,
                                posterUrl = e.posterUrl,
                                backdropUrl = e.backdropUrl,
                                releaseYear = e.releaseYear,
                                runtimeMinutes = e.runtimeMinutes,
                                totalSeasons = e.totalSeasons,
                                totalEpisodes = e.totalEpisodes,
                                releasedEpisodes = e.releasedEpisodes,
                                communityRating = e.personalRating ?: 0f,
                                existingEntry = e
                            )
                        }
                } else {
                    _searchResults.value = repository.searchExternalCatalog(category, clean)
                }
            } catch (e: Exception) {
                _searchError.value = e.message ?: "Search failed"
            } finally {
                _searchLoading.value = false
            }
        }
    }

    fun loadDiscover(category: TrackerCategory, force: Boolean = false) {
        if (!force && !_discoverFeeds.value[category].isNullOrEmpty()) return
        if (_discoverLoading.value.contains(category)) return
        viewModelScope.launch {
            _discoverLoading.value = _discoverLoading.value + category
            try {
                val feed = repository.loadDiscoverFeed(category)
                _discoverFeeds.value = _discoverFeeds.value + (category to feed)
            } catch (e: Exception) {
                _messages.tryEmit("Failed to load ${category.label.lowercase()} discovery")
            } finally {
                _discoverLoading.value = _discoverLoading.value - category
            }
        }
    }

    fun loadDetails(trackerId: String) {
        viewModelScope.launch {
            _detailsLoading.value = true
            try {
                _detailsBundle.value = repository.loadDetailsBundle(trackerId)
            } catch (_: Exception) {
            } finally {
                _detailsLoading.value = false
            }
        }
        detailsEpisodeJob?.cancel()
        detailsEpisodeJob = viewModelScope.launch {
            repository.observeEpisodes(trackerId).collect { list ->
                _detailsEpisodes.value = list
            }
        }
    }

    fun addOrUpdateFromSearch(
        item: TrackerSearchItem,
        status: String,
        inWatchlist: Boolean = false,
        watchedEpisodes: Int = 0,
        rating: Float? = null,
        notes: String = "",
        completedDateMs: Long? = null
    ) {
        viewModelScope.launch {
            try {
                val saved = repository.addOrUpdateFromSearch(
                    item = item,
                    status = status,
                    inWatchlist = inWatchlist,
                    watchedEpisodes = watchedEpisodes,
                    rating = rating,
                    notes = notes,
                    completedDateMs = completedDateMs
                )
                _searchResults.value = _searchResults.value.map {
                    if (it.canonicalKey == item.canonicalKey) it.copy(existingEntry = saved) else it
                }
                _discoverFeeds.value = _discoverFeeds.value.mapValues { (_, sections) ->
                    sections.mapValues { (_, items) ->
                        items.map { if (it.canonicalKey == item.canonicalKey) it.copy(existingEntry = saved) else it }
                    }
                }
                _messages.tryEmit("Saved ${item.title} to Tracker")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Could not save title")
            }
        }
    }

    fun updateStatus(trackerId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateStatus(trackerId, newStatus)
            refreshOpenDetailsEntry(trackerId)
        }
    }

    fun toggleWatchlist(trackerId: String) {
        viewModelScope.launch {
            repository.toggleWatchlist(trackerId)
            refreshOpenDetailsEntry(trackerId)
        }
    }

    fun updateRating(trackerId: String, rating: Float?) {
        viewModelScope.launch {
            repository.updateRating(trackerId, rating)
            refreshOpenDetailsEntry(trackerId)
            _messages.tryEmit(if (rating != null) "Rated ${formatScore(rating)}/10" else "Rating cleared")
        }
    }

    fun updateNotes(trackerId: String, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(trackerId, notes)
            refreshOpenDetailsEntry(trackerId)
            _messages.tryEmit("Notes saved")
        }
    }

    fun incrementEpisode(trackerId: String, delta: Int) {
        viewModelScope.launch {
            repository.incrementEpisode(trackerId, delta)
            refreshOpenDetailsEntry(trackerId)
        }
    }

    fun toggleEpisodeWatched(trackerId: String, seasonNumber: Int, episodeNumber: Int) {
        viewModelScope.launch {
            repository.toggleEpisodeWatched(trackerId, seasonNumber, episodeNumber)
            refreshOpenDetailsEntry(trackerId)
        }
    }

    fun markSeasonWatched(trackerId: String, seasonNumber: Int, watched: Boolean) {
        viewModelScope.launch {
            repository.markSeasonWatched(trackerId, seasonNumber, watched)
            refreshOpenDetailsEntry(trackerId)
        }
    }

    fun startRewatch(trackerId: String) {
        viewModelScope.launch {
            repository.startRewatch(trackerId)
            refreshOpenDetailsEntry(trackerId)
            _messages.tryEmit("Rewatch started")
        }
    }

    fun removeEntry(trackerId: String) {
        viewModelScope.launch {
            repository.removeEntry(trackerId)
            _messages.tryEmit("Removed from Tracker")
        }
    }

    private val _autoMatchingUnmatched = MutableStateFlow(false)
    val autoMatchingUnmatched: StateFlow<Boolean> = _autoMatchingUnmatched.asStateFlow()

    fun dismissUnmatched(id: String) {
        viewModelScope.launch {
            repository.dismissUnmatched(id)
        }
    }

    fun autoMatchUnmatched(onDone: (Int, Int) -> Unit) {
        if (_autoMatchingUnmatched.value) return
        _autoMatchingUnmatched.value = true
        viewModelScope.launch {
            val (matched, total) = runCatching {
                repository.reconcileUnmatchedActivity()
            }.getOrDefault(0 to 0)
            _autoMatchingUnmatched.value = false
            onDone(matched, total)
        }
    }

    fun importWatchHistory() {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val count = repository.importWatchHistory()
                _messages.tryEmit(if (count > 0) "Imported $count titles from Watch History" else "No new titles to import")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Import failed")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun importAniListLibrary() {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.importAniListLibrary()
            _isSyncing.value = false
            res.onSuccess { count ->
                _messages.tryEmit("Imported $count anime from AniList")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "AniList import failed")
            }
        }
    }

    fun dismissSyncProgress() {
        syncDismissJob?.cancel()
        _syncProgress.value = TrackerSyncProgress()
    }

    fun syncNow() {
        if (_isSyncing.value) return
        syncDismissJob?.cancel()
        viewModelScope.launch {
            if (!aniListAccount.value.connected) {
                _isSyncing.value = true
                _syncProgress.value = TrackerSyncProgress(
                    active = true,
                    phase = "Syncing Tracker",
                    detail = "Updating Watch History & Firebase cloud...",
                    progress = 0.45f
                )
                try {
                    val historySynced = runCatching { repository.importWatchHistory() }.getOrDefault(0)
                    val (cloudPushed, cloudPulled) = runCatching { repository.syncCloudTwoWay() }.getOrDefault(0 to 0)
                    val summary = buildList {
                        if (historySynced > 0) add("$historySynced watch history")
                        if (cloudPushed > 0) add("$cloudPushed saved to cloud")
                        if (cloudPulled > 0) add("$cloudPulled from cloud")
                    }.joinToString(" · ").ifBlank { "Already up to date" }
                    _syncProgress.value = TrackerSyncProgress(
                        active = true,
                        phase = "Sync complete",
                        detail = summary,
                        progress = 1f,
                        isDone = true
                    )
                    syncDismissJob = viewModelScope.launch {
                        delay(2600L)
                        _syncProgress.value = TrackerSyncProgress()
                    }
                } catch (e: Exception) {
                    _syncProgress.value = TrackerSyncProgress(
                        active = true,
                        phase = "Sync failed",
                        detail = e.message ?: "Unable to sync",
                        progress = 1f,
                        isDone = true,
                        isError = true
                    )
                    syncDismissJob = viewModelScope.launch {
                        delay(3400L)
                        _syncProgress.value = TrackerSyncProgress()
                    }
                } finally {
                    _isSyncing.value = false
                }
                return@launch
            }
            _isSyncing.value = true
            _syncProgress.value = TrackerSyncProgress(
                active = true,
                phase = "Checking local changes",
                detail = "Syncing Watch History & preparing AniList updates...",
                progress = 0.18f
            )
            try {
                val historySynced = runCatching { repository.importWatchHistory() }.getOrDefault(0)
                delay(180L)
                val pushedInitial = repository.syncPendingQueue()
                _syncProgress.value = TrackerSyncProgress(
                    active = true,
                    phase = "Fetching AniList library",
                    detail = if (pushedInitial > 0) "Sent $pushedInitial local updates · Downloading lists..." else "Downloading Watching, Planning & Completed...",
                    progress = 0.56f
                )
                val pulledResult = repository.importAniListLibrary()
                val pulled = pulledResult.getOrElse { throw it }
                _syncProgress.value = TrackerSyncProgress(
                    active = true,
                    phase = "Finalizing sync",
                    detail = "Updating progress & airing calendar...",
                    progress = 0.86f
                )
                val pushedAhead = repository.syncPendingQueue()
                val (cloudPushed, cloudPulled) = runCatching { repository.syncCloudTwoWay() }.getOrDefault(0 to 0)
                val totalPushed = pushedInitial + pushedAhead
                val summary = buildList {
                    if (historySynced > 0) add("$historySynced watch history")
                    if (totalPushed > 0) add("$totalPushed sent to AniList")
                    if (pulled > 0) add("$pulled from AniList")
                    if (cloudPushed > 0 || cloudPulled > 0) add("cloud synced")
                }.joinToString(" · ").ifBlank { "Already up to date" }
                _syncProgress.value = TrackerSyncProgress(
                    active = true,
                    phase = "Sync complete",
                    detail = summary,
                    progress = 1f,
                    isDone = true
                )
                syncDismissJob = viewModelScope.launch {
                    delay(2600L)
                    _syncProgress.value = TrackerSyncProgress()
                }
            } catch (e: Exception) {
                _syncProgress.value = TrackerSyncProgress(
                    active = true,
                    phase = "Sync failed",
                    detail = e.message ?: "Unable to sync with AniList",
                    progress = 1f,
                    isDone = true,
                    isError = true
                )
                syncDismissJob = viewModelScope.launch {
                    delay(3400L)
                    _syncProgress.value = TrackerSyncProgress()
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun updatePreferences(transform: (TrackerPreferences) -> TrackerPreferences) {
        repository.preferencesManager.update(transform)
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllTrackerData()
            _messages.tryEmit("Tracker library cleared")
        }
    }

    fun disconnectAniList() {
        repository.aniListAuthManager.disconnect()
        _messages.tryEmit("AniList disconnected")
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun filteredEntriesFor(
        category: TrackerCategory,
        entries: List<TrackerEntryEntity>,
        state: TrackerCategoryUiState
    ): List<TrackerEntryEntity> {
        val inCat = entries.filter { it.category == category.key }
        val byStatus = when (state.selectedStatusFilter) {
            "ALL" -> inCat
            TrackerStatus.WATCHLIST.key -> inCat.filter { it.inWatchlist }
            else -> inCat.filter { it.status == state.selectedStatusFilter }
        }
        return when (state.selectedSort) {
            TrackerSort.RECENTLY_UPDATED -> byStatus.sortedByDescending { it.updatedAt }
            TrackerSort.TITLE_ASC -> byStatus.sortedBy { it.title.lowercase() }
            TrackerSort.RATING_DESC -> byStatus.sortedByDescending { it.personalRating ?: 0f }
            TrackerSort.PROGRESS_DESC -> byStatus.sortedByDescending { it.progressPercent }
            TrackerSort.YEAR_DESC -> byStatus.sortedByDescending { it.releaseYear.toIntOrNull() ?: 0 }
        }
    }

    private fun refreshOpenDetailsEntry(trackerId: String) {
        val bundle = _detailsBundle.value ?: return
        if (bundle.entry.id != trackerId) return
        val latest = allEntries.value.firstOrNull { it.id == trackerId } ?: return
        _detailsBundle.value = bundle.copy(entry = latest)
    }

    private fun updateCategoryState(
        category: TrackerCategory,
        transform: (TrackerCategoryUiState) -> TrackerCategoryUiState
    ) {
        val current = _categoryStates.value[category] ?: TrackerCategoryUiState()
        _categoryStates.value = _categoryStates.value + (category to transform(current))
    }

    private fun formatScore(score: Float): String {
        return if (score % 1f == 0f) score.toInt().toString() else String.format("%.1f", score)
    }
}
