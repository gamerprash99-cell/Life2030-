package com.lifeos.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.domain.usecase.GetHomeSummaryUseCase
import com.lifeos.app.domain.usecase.GetOnThisDayMemoryUseCase
import com.lifeos.app.domain.usecase.HomeSummary
import com.lifeos.app.domain.usecase.OnThisDayMemory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    getHomeSummary: GetHomeSummaryUseCase,
    getOnThisDayMemory: GetOnThisDayMemoryUseCase,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository
) : ViewModel() {

    val summary: StateFlow<HomeSummary?> = getHomeSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val onThisDayMemories: StateFlow<List<OnThisDayMemory>> = getOnThisDayMemory.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleTask(id: String, completed: Boolean) {
        viewModelScope.launch { taskRepository.setCompleted(id, completed) }
    }

    fun toggleHabit(habitId: String, isDone: Boolean, goalCount: Int) {
        viewModelScope.launch {
            val today = DateTimeUtils.today().toEpochDay()
            habitRepository.setTick(habitId, today, !isDone)
        }
    }
}
