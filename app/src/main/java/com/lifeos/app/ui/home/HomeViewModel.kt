package com.lifeos.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.core.util.CurrencyFormatter
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.repository.ExpenseRepository
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.domain.usecase.GetHomeSummaryUseCase
import com.lifeos.app.domain.usecase.GetOnThisDayMemoryUseCase
import com.lifeos.app.domain.usecase.HomeSummary
import com.lifeos.app.domain.usecase.OnThisDayMemory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

class HomeViewModel(
    getHomeSummary: GetHomeSummaryUseCase,
    getOnThisDayMemory: GetOnThisDayMemoryUseCase,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    val summary: StateFlow<HomeSummary?> = getHomeSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val onThisDayMemory: StateFlow<OnThisDayMemory?> = getOnThisDayMemory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _quickStatus = MutableStateFlow<String?>(null)
    val quickStatus: StateFlow<String?> = _quickStatus.asStateFlow()

    fun dismissQuickStatus() {
        _quickStatus.value = null
    }

    fun toggleTask(id: String, completed: Boolean) {
        viewModelScope.launch { taskRepository.setCompleted(id, completed) }
    }

    fun toggleHabit(habitId: String, isDone: Boolean, goalCount: Int) {
        viewModelScope.launch {
            val today = DateTimeUtils.today().toEpochDay()
            habitRepository.setTick(habitId, today, !isDone)
        }
    }

    /**
     * Executes a parsed SmartCommand from Home's natural-language bar.
     * Returns true if handled locally (task/reminder/expense), or false if it
     * should route to the Hybrid AI Companion screen.
     */
    fun executeSmartCommand(rawInput: String): SmartCommand {
        val parsed = OfflineSmartCommandParser.parse(rawInput)
        when (parsed) {
            is SmartCommand.CreateTask -> {
                viewModelScope.launch {
                    taskRepository.createTask(
                        title = parsed.title,
                        description = null,
                        dueDateEpochDay = parsed.dueDateEpochDay,
                        dueTimeMinutes = parsed.dueTimeMinutes,
                        priority = parsed.priority,
                        category = parsed.category,
                        reminderEpochMillis = parsed.reminderEpochMillis,
                        reminderRepeatType = parsed.reminderRepeatType,
                        repeatRule = parsed.repeatRule
                    )
                    val timeNote = parsed.dueTimeMinutes?.let { " · Alarm ${DateTimeUtils.formatMinutes(it)}" }.orEmpty()
                    _quickStatus.value = "Added \"${parsed.title}\"$timeNote"
                }
            }
            is SmartCommand.LogExpense -> {
                viewModelScope.launch {
                    val today = DateTimeUtils.today().toEpochDay()
                    val mins = LocalTime.now().let { it.hour * 60 + it.minute }
                    expenseRepository.addExpense(
                        amount = parsed.amount,
                        category = parsed.category,
                        dateEpochDay = today,
                        timeMinutes = mins,
                        merchant = parsed.merchant
                    )
                    _quickStatus.value = "Logged ${CurrencyFormatter.format(parsed.amount)} under ${parsed.category}"
                }
            }
            is SmartCommand.AskCompanion -> Unit
        }
        return parsed
    }
}
