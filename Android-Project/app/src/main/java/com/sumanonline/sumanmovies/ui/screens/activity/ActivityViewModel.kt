package com.sumanonline.sumanmovies.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.data.models.MediaItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ActivityFilterTab(val label: String) {
    ALL("All"), WATCHING("In progress"), COMPLETED("Completed")
}

data class ActivityUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val total: Int = 0,
    val watching: Int = 0,
    val groups: Map<LocalDate, List<WatchHistoryEntity>> = emptyMap()
)

internal data class HistoryFilters(
    val query: String = "",
    val tab: ActivityFilterTab = ActivityFilterTab.ALL,
    val newest: Boolean = true,
    val zone: ZoneId = ZoneId.systemDefault()
)

internal fun historyGroups(
    records: List<WatchHistoryEntity>, query: String, newest: Boolean, zone: ZoneId
) = (if (newest) records else records.asReversed()).asSequence()
    .filter { it.title.contains(query, ignoreCase = true) }
    .groupBy { Instant.ofEpochMilli(it.lastWatchedTimestamp).atZone(zone).toLocalDate() }

internal fun WatchHistoryEntity.timeLabel(): String {
    if (durationMs <= 0) return ""
    if (isCompleted) return " · ${(durationMs / 60000).coerceAtLeast(1)} min"
    val left = durationMs - positionMs.coerceIn(0, durationMs)
    val minutes = left / 60000 + if (left % 60000 > 0) 1 else 0
    val time = if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
    return " · $time left"
}


class ActivityViewModel(private val repository: MediaRepository) : ViewModel() {
    private val selection = MutableStateFlow(HistoryFilters())
    internal val filters = selection.asStateFlow()
    private val retry = MutableStateFlow(0)
    private val errors = MutableSharedFlow<String>(extraBufferCapacity = 1)
    internal val messages = errors.asSharedFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState = retry.flatMapLatest {
        combine(repository.getAllHistoryFlow(), filters) { all, filter ->
            val records = when (filter.tab) {
                ActivityFilterTab.ALL -> all
                ActivityFilterTab.WATCHING -> all.filterNot { it.isCompleted }
                ActivityFilterTab.COMPLETED -> all.filter { it.isCompleted }
            }
            ActivityUiState(
                loading = false,
                total = all.size,
                watching = all.count { !it.isCompleted },
                groups = historyGroups(records, filter.query.trim(), filter.newest, filter.zone)
            )
        }.onStart { emit(ActivityUiState()) }
            .catch { emit(ActivityUiState(loading = false, failed = true)) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActivityUiState())

    fun reload() = retry.update { it + 1 }
    fun setFilterQuery(query: String) = selection.update { it.copy(query = query) }
    fun setTab(tab: ActivityFilterTab) = selection.update { it.copy(tab = tab) }
    fun reverseOrder() = selection.update { it.copy(newest = !it.newest) }
    fun refreshZone() = selection.update { it.copy(zone = ZoneId.systemDefault()) }

    fun removeHistoryItem(id: String) = updateHistory { repository.removeHistory(id) }
    fun setWatched(id: String, watched: Boolean) = updateHistory { repository.markCompleted(id, watched) }
    fun isFavorite(mediaId: String) = repository.isFavoriteFlow(mediaId)
    fun toggleFavorite(item: MediaItem) = updateHistory { repository.toggleFavorite(item) }
    fun clearAllHistory() = updateHistory { repository.clearHistory() }

    private fun updateHistory(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errors.emit("Couldn’t update watch history. Please try again.")
            }
        }
    }
}
