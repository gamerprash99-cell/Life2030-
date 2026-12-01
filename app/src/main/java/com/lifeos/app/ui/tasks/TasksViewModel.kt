package com.lifeos.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class TaskTab(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    ALL("All")
}

data class TasksUiState(
    val selectedTab: TaskTab = TaskTab.TODAY,
    val selectedCategory: String? = null,
    val highPriorityOnly: Boolean = false,
    val todayEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    val overdueTasks: List<TaskEntity> = emptyList(),
    val pendingTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val availableCategories: List<String> = emptyList(),
    val todayTotalCount: Int = 0,
    val todayDoneCount: Int = 0,
    val upcomingCount: Int = 0,
    val overdueCount: Int = 0
) {
    val todayCompletionFraction: Float
        get() = if (todayTotalCount == 0) 0f else (todayDoneCount.toFloat() / todayTotalCount.toFloat()).coerceIn(0f, 1f)
}

/**
 * Brand-new state holder for the rebuilt Tasks experience.
 * Combines Room streams for today, overdue, and upcoming tasks reactively.
 */
class TasksViewModel(
    private val taskRepository: TaskRepository,
    today: LocalDate = DateTimeUtils.today()
) : ViewModel() {

    private val todayEpochDay: Long = today.toEpochDay()
    private val selectedTab = MutableStateFlow(TaskTab.TODAY)
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val highPriorityOnly = MutableStateFlow(false)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeForDay(todayEpochDay),
        taskRepository.observeOverdue(todayEpochDay),
        taskRepository.observeUpcoming(todayEpochDay),
        selectedTab,
        combine(selectedCategory, highPriorityOnly) { cat, high -> cat to high }
    ) { todayList, overdueList, upcomingList, tab, (categoryFilter, highOnly) ->
        val scopeList = when (tab) {
            TaskTab.TODAY -> todayList
            TaskTab.UPCOMING -> upcomingList
            TaskTab.ALL -> (todayList + upcomingList).distinctBy { it.id }
        }

        val categories = (scopeList + if (tab != TaskTab.UPCOMING) overdueList else emptyList())
            .mapNotNull { it.category?.trim()?.takeIf { c -> c.isNotEmpty() } }
            .distinct()
            .sorted()

        val activeCategory = categoryFilter?.takeIf { it in categories }

        fun List<TaskEntity>.applyFilters(): List<TaskEntity> = filter { task ->
            val matchesCategory = activeCategory == null || task.category.equals(activeCategory, ignoreCase = true)
            val matchesPriority = !highOnly || task.priority == TaskPriority.HIGH
            matchesCategory && matchesPriority
        }

        val visibleOverdue = if (tab != TaskTab.UPCOMING) {
            overdueList.applyFilters()
                .sortedWith(compareByDescending<TaskEntity> { it.priority.sortRank() }.thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE })
        } else {
            emptyList()
        }

        val filteredScope = scopeList.applyFilters()
        val pending = filteredScope
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<TaskEntity> { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.sortRank() }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
            )
        val completed = if (tab == TaskTab.UPCOMING) {
            emptyList()
        } else {
            filteredScope
                .filter { it.isCompleted }
                .sortedByDescending { it.updatedAt }
        }

        TasksUiState(
            selectedTab = tab,
            selectedCategory = activeCategory,
            highPriorityOnly = highOnly,
            todayEpochDay = todayEpochDay,
            overdueTasks = visibleOverdue,
            pendingTasks = pending,
            completedTasks = completed,
            availableCategories = categories,
            todayTotalCount = todayList.size,
            todayDoneCount = todayList.count { it.isCompleted },
            upcomingCount = upcomingList.size,
            overdueCount = overdueList.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(todayEpochDay = todayEpochDay)
    )

    fun selectTab(tab: TaskTab) {
        selectedTab.value = tab
    }

    fun selectCategory(category: String?) {
        selectedCategory.value = category
    }

    fun toggleHighPriorityFilter() {
        highPriorityOnly.value = !highPriorityOnly.value
    }

    fun toggleCompleted(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            taskRepository.setCompleted(taskId, completed)
        }
    }

    fun createTask(
        title: String,
        notes: String?,
        dueDateEpochDay: Long,
        priority: TaskPriority,
        category: String?,
        repeatRule: RepeatRule,
        reminderTime: LocalTime?,
        reminderRepeatType: ReminderRepeatType
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val dueDate = LocalDate.ofEpochDay(dueDateEpochDay)
            val reminderMillis = reminderTime?.let {
                dueDate.atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            taskRepository.createTask(
                title = cleanTitle,
                description = notes?.trim()?.takeIf { it.isNotEmpty() },
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = reminderTime?.let { it.hour * 60 + it.minute },
                priority = priority,
                category = category?.trim()?.takeIf { it.isNotEmpty() },
                reminderEpochMillis = reminderMillis,
                reminderRepeatType = reminderRepeatType,
                repeatRule = repeatRule
            )
        }
    }

    fun moveToTomorrow(taskId: String) {
        viewModelScope.launch {
            taskRepository.keepForTomorrow(taskId, todayEpochDay)
        }
    }

    fun moveToToday(taskId: String) {
        viewModelScope.launch {
            taskRepository.reschedule(taskId, todayEpochDay)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.delete(taskId)
        }
    }

    fun updateReminder(taskId: String, reminderEpochMillis: Long?, repeatType: ReminderRepeatType) {
        viewModelScope.launch {
            taskRepository.setReminder(taskId, reminderEpochMillis, repeatType)
        }
    }

    fun reminderRepeatFor(taskId: String, onResult: (ReminderRepeatType) -> Unit) {
        viewModelScope.launch {
            onResult(taskRepository.getReminderFor(taskId)?.repeatType ?: ReminderRepeatType.ONCE)
        }
    }
}

private fun TaskPriority.sortRank(): Int = when (this) {
    TaskPriority.HIGH -> 3
    TaskPriority.MEDIUM -> 2
    TaskPriority.LOW -> 1
}
