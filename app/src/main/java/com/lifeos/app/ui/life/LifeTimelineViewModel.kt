package com.lifeos.app.ui.life

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.model.TimelineItem
import com.lifeos.app.domain.model.TimelineItemType
import com.lifeos.app.domain.usecase.BuildHabitTrend30DaysUseCase
import com.lifeos.app.domain.usecase.BuildLifeTimelineUseCase
import com.lifeos.app.domain.usecase.HabitTrendSummary
import com.lifeos.app.domain.usecase.TimelineDayGrouping
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class TimelineFilter(val label: String) {
    ALL("All"),
    DIARY("Diary"),
    TASKS("Tasks"),
    HABITS("Habits"),
    EXPENSES("Expenses"),
    MEDIA("Media");

    fun matches(type: TimelineItemType): Boolean = when (this) {
        ALL -> true
        DIARY -> type == TimelineItemType.DIARY
        TASKS -> type == TimelineItemType.TASK_COMPLETED
        HABITS -> type == TimelineItemType.HABIT_COMPLETED
        EXPENSES -> type == TimelineItemType.EXPENSE
        MEDIA -> type in setOf(
            TimelineItemType.PHOTO,
            TimelineItemType.VIDEO,
            TimelineItemType.AUDIO,
            TimelineItemType.SNAP
        )
    }
}

/**
 * State of the Life timeline for one frame.
 */
data class LifeTimelineUiState(
    val loading: Boolean = true,
    val loadingOlder: Boolean = false,
    val sections: List<TimelineDaySection> = emptyList(),
    val query: String = "",
    val selectedFilter: TimelineFilter = TimelineFilter.ALL,
    val hasMoreHistory: Boolean = true,
    val windowDays: Long = BuildLifeTimelineUseCase.DEFAULT_WINDOW_DAYS,
    val todayEpochDay: Long = 0L,
    val habitTrend: HabitTrendSummary? = null
) {
    /** Total rows currently visible after filters. */
    val totalEntries: Int get() = sections.sumOf { it.items.size }

    /** True when the window holds nothing at all — a brand-new LifeOS. */
    val isEmpty: Boolean get() = !loading && sections.isEmpty()

    /** True when a search or module filter is filtering everything out. */
    val isFilteredEmpty: Boolean
        get() = !loading && sections.isEmpty() && (query.isNotBlank() || selectedFilter != TimelineFilter.ALL)
}

/** One dated section of the timeline, labelled for display. */
data class TimelineDaySection(
    val epochDay: Long,
    val label: String,
    val items: List<TimelineItem>
)

/**
 * Owns the Life tab's memory timeline.
 */
class LifeTimelineViewModel(
    private val buildTimeline: BuildLifeTimelineUseCase,
    private val buildHabitTrend: BuildHabitTrend30DaysUseCase,
    private val today: LocalDate = DateTimeUtils.today()
) : ViewModel() {

    private val _state = MutableStateFlow(
        LifeTimelineUiState(todayEpochDay = today.toEpochDay())
    )
    val state: StateFlow<LifeTimelineUiState> = _state.asStateFlow()

    private var loaded: List<TimelineItem> = emptyList()
    private var loadJob: Job? = null

    init {
        load()
    }

    /** Re-reads the whole loaded window. Called on first show and on resume. */
    fun refresh() = load()

    /** Widens the window by another page of history. */
    fun loadOlder() {
        val current = _state.value
        if (current.loadingOlder || current.loading || !current.hasMoreHistory) return
        val nextWindow = current.windowDays + BuildLifeTimelineUseCase.DEFAULT_WINDOW_DAYS
        load(windowDays = nextWindow, older = true)
    }

    /** Guarantees [epochDay] is inside the loaded window. */
    fun ensureDayLoaded(epochDay: Long) {
        val current = _state.value
        val oldestLoaded = current.todayEpochDay - current.windowDays
        if (epochDay < oldestLoaded) {
            val needed = (current.todayEpochDay - epochDay) + BuildLifeTimelineUseCase.DEFAULT_WINDOW_DAYS
            load(windowDays = needed, older = true)
        }
    }

    fun onQueryChange(query: String) {
        _state.update {
            it.copy(
                query = query,
                sections = sectionsFor(loaded, query, it.selectedFilter, it.todayEpochDay)
            )
        }
    }

    fun onFilterChange(filter: TimelineFilter) {
        _state.update {
            it.copy(
                selectedFilter = filter,
                sections = sectionsFor(loaded, it.query, filter, it.todayEpochDay)
            )
        }
    }

    fun clearQuery() {
        _state.update {
            it.copy(
                query = "",
                selectedFilter = TimelineFilter.ALL,
                sections = sectionsFor(loaded, "", TimelineFilter.ALL, it.todayEpochDay)
            )
        }
    }

    private fun load(
        windowDays: Long = _state.value.windowDays,
        older: Boolean = false
    ) {
        loadJob?.cancel()
        val from = today.toEpochDay() - windowDays
        _state.update {
            it.copy(
                loading = !older && it.sections.isEmpty(),
                loadingOlder = older,
                windowDays = windowDays
            )
        }
        loadJob = viewModelScope.launch {
            val todayDay = today.toEpochDay()
            val itemsDeferred = async { buildTimeline(fromEpochDay = from, toEpochDay = todayDay) }
            val trendDeferred = if (!older || _state.value.habitTrend == null) {
                async { buildHabitTrend(todayEpochDay = todayDay) }
            } else {
                null
            }
            val items = itemsDeferred.await()
            val trend = trendDeferred?.await()
            loaded = items
            _state.update { state ->
                state.copy(
                    loading = false,
                    loadingOlder = false,
                    sections = sectionsFor(items, state.query, state.selectedFilter, state.todayEpochDay),
                    habitTrend = trend ?: state.habitTrend,
                    hasMoreHistory = state.windowDays < MAX_WINDOW_DAYS && items.isNotEmpty()
                )
            }
        }
    }

    private fun sectionsFor(
        items: List<TimelineItem>,
        query: String,
        filter: TimelineFilter,
        todayEpochDay: Long
    ): List<TimelineDaySection> {
        val needle = query.trim()
        val filtered = items.filter { item ->
            filter.matches(item.type) && (needle.isEmpty() || item.matches(needle))
        }
        return TimelineDayGrouping.group(filtered).map { section ->
            TimelineDaySection(
                epochDay = section.epochDay,
                label = TimelineDayGrouping.labelFor(section.epochDay, todayEpochDay),
                items = section.items
            )
        }
    }

    private companion object {
        const val MAX_WINDOW_DAYS = 365L * 5
    }
}

private fun TimelineItem.matches(query: String): Boolean {
    val haystack = listOfNotNull(title, subtitle, moodOrCategory, statusLabel)
        .joinToString(" ")
    return haystack.contains(query, ignoreCase = true)
}
