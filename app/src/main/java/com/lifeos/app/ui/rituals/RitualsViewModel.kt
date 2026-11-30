package com.lifeos.app.ui.rituals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.HabitStatsCalculator
import com.lifeos.app.core.util.completionTarget
import com.lifeos.app.core.util.isCompletionDone
import com.lifeos.app.core.util.toSchedule
import com.lifeos.app.data.db.entities.HabitChecklistCheckEntity
import com.lifeos.app.data.db.entities.HabitChecklistItemEntity
import com.lifeos.app.data.db.entities.HabitCompletionEntity
import com.lifeos.app.data.db.entities.HabitEntity
import com.lifeos.app.data.db.entities.HabitOutcome
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.repository.HabitChecklistDraft
import com.lifeos.app.data.repository.HabitDraft
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.domain.model.HabitAnalytics
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class RitualFilter(val label: String) {
    ALL("All"),
    PENDING("To do"),
    COMPLETED("Done")
}

data class RitualChecklistStepState(
    val id: String,
    val label: String,
    val checked: Boolean
)

data class RitualCardItem(
    val habit: HabitEntity,
    val analytics: HabitAnalytics,
    val progressCount: Int,
    val targetCount: Int,
    val isDone: Boolean,
    val isSlipped: Boolean,
    val isDueOnSelectedDay: Boolean,
    val last7DaysDone: List<Boolean>,
    val checklistSteps: List<RitualChecklistStepState> = emptyList()
)

data class RitualDayDot(
    val epochDay: Long,
    val completedCount: Int,
    val dueCount: Int
)

data class RitualCelebrationEvent(
    val id: Long,
    val title: String,
    val subtitle: String
)

data class RitualsUiState(
    val todayEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    val selectedDay: Long = DateTimeUtils.today().toEpochDay(),
    val filter: RitualFilter = RitualFilter.ALL,
    val allItems: List<RitualCardItem> = emptyList(),
    val visibleItems: List<RitualCardItem> = emptyList(),
    val archivedHabits: List<HabitEntity> = emptyList(),
    val weekRibbon: List<RitualDayDot> = emptyList(),
    val doneCount: Int = 0,
    val dueCount: Int = 0,
    val completionPercent: Int = 0,
    val bestActiveStreak: Int = 0,
    val celebration: RitualCelebrationEvent? = null,
    val isLoaded: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class RitualsViewModel(
    private val habitRepository: HabitRepository,
    private val todayProvider: () -> LocalDate = { DateTimeUtils.today() }
) : ViewModel() {

    private val selectedDayFlow = MutableStateFlow(todayProvider().toEpochDay())
    private val filterFlow = MutableStateFlow(RitualFilter.ALL)
    private val celebrationFlow = MutableStateFlow<RitualCelebrationEvent?>(null)

    private val checksForSelectedDayFlow: Flow<Map<String, Set<String>>> =
        combine(habitRepository.observeAll(), selectedDayFlow) { habits, day ->
            habits.filter { it.trackingMode == HabitTrackingMode.CHECKLIST }.map { it.id } to day
        }.flatMapLatest { (checklistHabitIds, day) ->
            if (checklistHabitIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                val perHabitFlows = checklistHabitIds.map { hid ->
                    habitRepository.observeChecklistChecks(hid, day)
                }
                combine(perHabitFlows) { arrays: Array<List<HabitChecklistCheckEntity>> ->
                    val result = mutableMapOf<String, Set<String>>()
                    checklistHabitIds.forEachIndexed { idx, hid ->
                        result[hid] = arrays[idx].filter { it.isChecked }.mapTo(mutableSetOf()) { it.itemId }
                    }
                    result
                }
            }
        }

    private data class CoreInputs(
        val habits: List<HabitEntity>,
        val archived: List<HabitEntity>,
        val completions: List<HabitCompletionEntity>,
        val checklistItems: List<HabitChecklistItemEntity>,
        val checksMap: Map<String, Set<String>>
    )

    private val coreInputs = combine(
        habitRepository.observeAll(),
        habitRepository.observeArchived(),
        habitRepository.observeAllCompletions(),
        habitRepository.observeAllChecklistItems(),
        checksForSelectedDayFlow
    ) { habits, archived, completions, checklistItems, checksMap ->
        CoreInputs(habits, archived, completions, checklistItems, checksMap)
    }

    val uiState: StateFlow<RitualsUiState> = combine(
        coreInputs,
        selectedDayFlow,
        filterFlow,
        celebrationFlow
    ) { inputs, selectedDay, filter, celebration ->
        val today = todayProvider()
        val todayEpoch = today.toEpochDay()
        val completionsByHabit = inputs.completions.groupBy { it.habitId }
        val checklistByHabit = inputs.checklistItems
            .groupBy { it.habitId }
            .mapValues { (_, list) -> list.sortedBy { it.position } }

        val cards = inputs.habits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id].orEmpty()
            val byDay = habitCompletions.associateBy { it.dateEpochDay }
            val selectedCompletion = byDay[selectedDay]
            val analytics = habitRepository.analyticsFor(habit, habitCompletions, today)
            val schedule = habit.toSchedule()
            val doneDays = habitCompletions.filter { habit.isCompletionDone(it) }
                .mapTo(mutableSetOf()) { it.dateEpochDay }

            val templateItems = checklistByHabit[habit.id].orEmpty()
            val checkedIds = inputs.checksMap[habit.id].orEmpty()
            val checklistSteps = if (habit.trackingMode == HabitTrackingMode.CHECKLIST) {
                templateItems.map { item ->
                    RitualChecklistStepState(
                        id = item.id,
                        label = item.label,
                        checked = item.id in checkedIds
                    )
                }
            } else emptyList()

            val target = if (habit.trackingMode == HabitTrackingMode.CHECKLIST && checklistSteps.isNotEmpty()) {
                checklistSteps.size
            } else {
                habit.completionTarget(selectedCompletion)
            }
            val progress = if (habit.trackingMode == HabitTrackingMode.CHECKLIST && checklistSteps.isNotEmpty()) {
                checklistSteps.count { it.checked }
            } else {
                selectedCompletion?.progressCount ?: 0
            }
            val isSlipped = selectedCompletion?.outcome == HabitOutcome.SLIPPED
            val isDone = selectedCompletion != null && habit.isCompletionDone(selectedCompletion)
            val isDue = HabitStatsCalculator.isDue(schedule, selectedDay, doneDays) || isDone

            val last7 = (0..6).map { offset ->
                val day = todayEpoch - (6 - offset)
                day in doneDays
            }

            RitualCardItem(
                habit = habit,
                analytics = analytics,
                progressCount = progress,
                targetCount = target.coerceAtLeast(1),
                isDone = isDone,
                isSlipped = isSlipped,
                isDueOnSelectedDay = isDue,
                last7DaysDone = last7,
                checklistSteps = checklistSteps
            )
        }

        val dueCards = cards.filter { it.isDueOnSelectedDay }
        val doneCount = dueCards.count { it.isDone }
        val dueCount = dueCards.size
        val percent = if (dueCount == 0) 0 else ((doneCount * 100f) / dueCount).toInt().coerceIn(0, 100)
        val bestStreak = cards.maxOfOrNull { it.analytics.currentStreak } ?: 0

        val weekRibbon = (6 downTo 0).map { daysAgo ->
            val day = todayEpoch - daysAgo
            var dDue = 0
            var dDone = 0
            inputs.habits.forEach { habit ->
                val habitCompletions = completionsByHabit[habit.id].orEmpty()
                val doneDays = habitCompletions.filter { habit.isCompletionDone(it) }
                    .mapTo(mutableSetOf()) { it.dateEpochDay }
                val scheduled = HabitStatsCalculator.isScheduled(habit.toSchedule(), day)
                if (scheduled || day in doneDays) {
                    dDue += 1
                    if (day in doneDays) dDone += 1
                }
            }
            RitualDayDot(epochDay = day, completedCount = dDone, dueCount = dDue)
        }

        val visible = when (filter) {
            RitualFilter.ALL -> cards
            RitualFilter.PENDING -> cards.filter { !it.isDone }
            RitualFilter.COMPLETED -> cards.filter { it.isDone }
        }

        RitualsUiState(
            todayEpochDay = todayEpoch,
            selectedDay = selectedDay,
            filter = filter,
            allItems = cards,
            visibleItems = visible,
            archivedHabits = inputs.archived,
            weekRibbon = weekRibbon,
            doneCount = doneCount,
            dueCount = dueCount,
            completionPercent = percent,
            bestActiveStreak = bestStreak,
            celebration = celebration,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RitualsUiState(
            todayEpochDay = todayProvider().toEpochDay(),
            selectedDay = todayProvider().toEpochDay()
        )
    )

    fun selectDay(epochDay: Long) {
        val today = todayProvider().toEpochDay()
        selectedDayFlow.value = epochDay.coerceAtMost(today)
    }

    fun jumpToToday() {
        selectedDayFlow.value = todayProvider().toEpochDay()
    }

    fun selectFilter(filter: RitualFilter) {
        filterFlow.value = filter
    }

    fun toggleTick(item: RitualCardItem) {
        val day = selectedDayFlow.value
        val nextDone = !item.isDone
        viewModelScope.launch {
            habitRepository.setTick(item.habit.id, day, nextDone)
            if (nextDone) maybeCelebrate(item)
        }
    }

    fun markSlipped(habitId: String) {
        val day = selectedDayFlow.value
        viewModelScope.launch {
            habitRepository.setSlipped(habitId, day)
        }
    }

    fun incrementCount(item: RitualCardItem) {
        val day = selectedDayFlow.value
        val next = (item.progressCount + 1).coerceAtMost(999)
        val crossedGoal = !item.isDone && next >= item.targetCount
        viewModelScope.launch {
            habitRepository.setCount(item.habit.id, day, next)
            if (crossedGoal) maybeCelebrate(item)
        }
    }

    fun decrementCount(item: RitualCardItem) {
        val day = selectedDayFlow.value
        val next = (item.progressCount - 1).coerceAtLeast(0)
        viewModelScope.launch {
            habitRepository.setCount(item.habit.id, day, next)
        }
    }

    fun toggleChecklistStep(item: RitualCardItem, step: RitualChecklistStepState) {
        val day = selectedDayFlow.value
        val nextChecked = !step.checked
        val remaining = item.checklistSteps.count { !it.checked }
        val willCompleteAll = nextChecked && remaining == 1
        viewModelScope.launch {
            habitRepository.setChecklistItemChecked(item.habit.id, day, step.id, nextChecked)
            if (willCompleteAll) maybeCelebrate(item)
        }
    }

    fun quickCreateTemplate(template: RitualTemplate) {
        val todayEpoch = todayProvider().toEpochDay()
        viewModelScope.launch {
            habitRepository.createHabit(
                HabitDraft(
                    name = template.name,
                    description = template.description,
                    icon = template.icon,
                    colorArgb = template.colorArgb,
                    trackingMode = template.trackingMode,
                    scheduleType = template.scheduleType,
                    goalCount = template.goalCount,
                    startDateEpochDay = todayEpoch,
                    checklistItems = template.checklistSteps.mapIndexed { idx, label ->
                        HabitChecklistDraft(label = label, position = idx)
                    }
                )
            )
        }
    }

    fun archiveHabit(habitId: String) {
        viewModelScope.launch { habitRepository.archive(habitId) }
    }

    fun unarchiveHabit(habitId: String) {
        viewModelScope.launch { habitRepository.unarchive(habitId) }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch { habitRepository.delete(habitId) }
    }

    fun dismissCelebration() {
        celebrationFlow.value = null
    }

    private fun maybeCelebrate(completedItem: RitualCardItem) {
        val snapshot = uiState.value
        val nextStreak = completedItem.analytics.currentStreak + 1
        val isAllDoneNow = snapshot.dueCount > 0 && (snapshot.doneCount + 1) >= snapshot.dueCount

        when {
            isAllDoneNow -> {
                celebrationFlow.value = RitualCelebrationEvent(
                    id = System.currentTimeMillis(),
                    title = "All habits complete!",
                    subtitle = "100% done for the day. Calm consistency wins."
                )
            }
            nextStreak in MILESTONE_STREAKS -> {
                celebrationFlow.value = RitualCelebrationEvent(
                    id = System.currentTimeMillis(),
                    title = "$nextStreak-${completedItem.analytics.streakUnit} streak!",
                    subtitle = "${completedItem.habit.icon} ${completedItem.habit.name} keeps compounding."
                )
            }
        }
    }

    companion object {
        private val MILESTONE_STREAKS = setOf(3, 7, 14, 21, 30, 50, 100)
    }
}
