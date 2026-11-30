package com.lifeos.app.ui.rituals

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.HabitStatsCalculator
import com.lifeos.app.data.db.entities.HabitScheduleType
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.HabitType
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.repository.HabitChecklistDraft
import com.lifeos.app.data.repository.HabitDraft
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class RitualEditorState(
    val habitId: String? = null,
    val name: String = "",
    val description: String = "",
    val icon: String = "🌿",
    val colorArgb: Long = RITUAL_COLOR_SWATCHES.first().second,
    val habitType: HabitType = HabitType.BUILD,
    val trackingMode: HabitTrackingMode = HabitTrackingMode.TICK,
    val goalCount: Int = 3,
    val checklistSteps: List<HabitChecklistDraft> = listOf(HabitChecklistDraft(label = "")),
    val scheduleType: HabitScheduleType = HabitScheduleType.EVERY_DAY,
    val selectedWeekdays: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    ),
    val timesPerWeek: Int = 4,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 30,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
) {
    val canSave: Boolean
        get() = name.trim().isNotEmpty() && !isSaving &&
            (trackingMode != HabitTrackingMode.CHECKLIST || checklistSteps.any { it.label.trim().isNotEmpty() }) &&
            (scheduleType != HabitScheduleType.WEEKDAYS || selectedWeekdays.isNotEmpty())
}

class RitualEditorViewModel(
    private val habitRepository: HabitRepository,
    private val existingHabitId: String?
) : ViewModel() {

    private val _state = MutableStateFlow(RitualEditorState(habitId = existingHabitId))
    val state: StateFlow<RitualEditorState> = _state.asStateFlow()

    init {
        if (existingHabitId != null) {
            viewModelScope.launch {
                val habit = habitRepository.getById(existingHabitId) ?: return@launch
                val items = habitRepository.getChecklistItems(existingHabitId)
                val reminderMinutes = habit.reminderEpochMillis?.let { DateTimeUtils.minutesOfDay(it) }
                val weekdays = HabitStatsCalculator.parseCustomDays(
                    habit.daysOfWeekCsv?.takeIf { it.isNotBlank() } ?: habit.customDaysCsv
                ).ifEmpty {
                    setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                }
                _state.update {
                    it.copy(
                        name = habit.name,
                        description = habit.description.orEmpty(),
                        icon = habit.icon,
                        colorArgb = if (habit.colorArgb != 0L) habit.colorArgb else RITUAL_COLOR_SWATCHES.first().second,
                        habitType = habit.habitType,
                        trackingMode = habit.trackingMode,
                        goalCount = habit.goalCount.coerceAtLeast(1),
                        checklistSteps = items.map { item ->
                            HabitChecklistDraft(id = item.id, label = item.label, position = item.position)
                        }.ifEmpty { listOf(HabitChecklistDraft(label = "")) },
                        scheduleType = when (habit.scheduleType) {
                            HabitScheduleType.WEEKDAYS -> HabitScheduleType.WEEKDAYS
                            HabitScheduleType.TIMES_PER_WEEK -> HabitScheduleType.TIMES_PER_WEEK
                            else -> HabitScheduleType.EVERY_DAY
                        },
                        selectedWeekdays = weekdays,
                        timesPerWeek = (habit.timesPerPeriod ?: 4).coerceIn(1, 6),
                        reminderEnabled = reminderMinutes != null,
                        reminderHour = (reminderMinutes ?: 510) / 60,
                        reminderMinute = (reminderMinutes ?: 510) % 60
                    )
                }
            }
        }
    }

    fun applyTemplate(template: RitualTemplate) {
        _state.update {
            it.copy(
                name = template.name,
                description = template.description,
                icon = template.icon,
                colorArgb = template.colorArgb,
                habitType = HabitType.BUILD,
                trackingMode = template.trackingMode,
                goalCount = template.goalCount.coerceAtLeast(1),
                scheduleType = template.scheduleType,
                checklistSteps = template.checklistSteps.mapIndexed { idx, s ->
                    HabitChecklistDraft(label = s, position = idx)
                }.ifEmpty { listOf(HabitChecklistDraft(label = "")) },
                error = null
            )
        }
    }

    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(60), error = null) }
    fun onDescriptionChange(value: String) = _state.update { it.copy(description = value.take(140)) }
    fun onIconSelect(emoji: String) = _state.update { it.copy(icon = emoji) }
    fun onColorSelect(argb: Long) = _state.update { it.copy(colorArgb = argb) }
    fun onHabitTypeSelect(type: HabitType) = _state.update {
        it.copy(
            habitType = type,
            trackingMode = if (type == HabitType.QUIT) HabitTrackingMode.TICK else it.trackingMode
        )
    }
    fun onTrackingModeSelect(mode: HabitTrackingMode) = _state.update { it.copy(trackingMode = mode, error = null) }
    fun onGoalCountChange(delta: Int) = _state.update { it.copy(goalCount = (it.goalCount + delta).coerceIn(2, 99)) }
    fun onScheduleTypeSelect(type: HabitScheduleType) = _state.update { it.copy(scheduleType = type) }

    fun toggleWeekday(day: DayOfWeek) = _state.update { current ->
        val next = if (day in current.selectedWeekdays) {
            current.selectedWeekdays - day
        } else {
            current.selectedWeekdays + day
        }
        current.copy(selectedWeekdays = next)
    }

    fun onTimesPerWeekChange(delta: Int) = _state.update { it.copy(timesPerWeek = (it.timesPerWeek + delta).coerceIn(1, 6)) }

    fun addChecklistStep() = _state.update { current ->
        if (current.checklistSteps.size >= 10) current
        else current.copy(checklistSteps = current.checklistSteps + HabitChecklistDraft(label = "", position = current.checklistSteps.size))
    }

    fun updateChecklistStep(index: Int, text: String) = _state.update { current ->
        val updated = current.checklistSteps.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(label = text.take(80))
        }
        current.copy(checklistSteps = updated, error = null)
    }

    fun removeChecklistStep(index: Int) = _state.update { current ->
        if (current.checklistSteps.size <= 1) return@update current
        val updated = current.checklistSteps.filterIndexed { i, _ -> i != index }
        current.copy(checklistSteps = updated)
    }

    fun onReminderToggle(enabled: Boolean) = _state.update { it.copy(reminderEnabled = enabled) }
    fun onReminderTimeChange(hour: Int, minute: Int) = _state.update {
        it.copy(reminderHour = hour.coerceIn(0, 23), reminderMinute = minute.coerceIn(0, 59))
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) {
            _state.update { it.copy(error = "Give your habit a name to continue.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            runCatching {
                val reminderMillis = if (s.reminderEnabled) {
                    val zone = DateTimeUtils.zoneId()
                    var trigger = ZonedDateTime.of(
                        LocalDate.now(zone),
                        LocalTime.of(s.reminderHour, s.reminderMinute),
                        zone
                    )
                    if (trigger.toInstant().toEpochMilli() <= System.currentTimeMillis()) {
                        trigger = trigger.plusDays(1)
                    }
                    trigger.toInstant().toEpochMilli()
                } else null

                val weekdaysCsv = if (s.scheduleType == HabitScheduleType.WEEKDAYS) {
                    s.selectedWeekdays.sortedBy { it.value }.joinToString(",") { it.value.toString() }
                } else null

                val cleanChecklist = if (s.trackingMode == HabitTrackingMode.CHECKLIST) {
                    s.checklistSteps
                        .map { it.copy(label = it.label.trim()) }
                        .filter { it.label.isNotEmpty() }
                        .mapIndexed { idx, item -> item.copy(position = idx) }
                } else emptyList()

                val draft = HabitDraft(
                    name = s.name.trim(),
                    description = s.description.trim().takeIf { it.isNotEmpty() },
                    icon = s.icon,
                    colorArgb = s.colorArgb,
                    habitType = s.habitType,
                    trackingMode = s.trackingMode,
                    scheduleType = s.scheduleType,
                    daysOfWeekCsv = weekdaysCsv,
                    timesPerPeriod = if (s.scheduleType == HabitScheduleType.TIMES_PER_WEEK) s.timesPerWeek else null,
                    goalCount = if (s.trackingMode == HabitTrackingMode.COUNT) s.goalCount else 1,
                    reminderEpochMillis = reminderMillis,
                    reminderRepeatType = ReminderRepeatType.DAILY,
                    checklistItems = cleanChecklist
                )

                if (s.habitId == null) {
                    habitRepository.createHabit(draft)
                } else {
                    habitRepository.updateHabit(s.habitId, draft)
                }
            }.onSuccess {
                _state.update { it.copy(isSaving = false, isSaved = true) }
            }.onFailure { err ->
                _state.update { it.copy(isSaving = false, error = err.message ?: "Could not save habit.") }
            }
        }
    }
}

/**
 * Brand-new Habit Creator / Editor screen built from zero with one-tap starters,
 * editorial color swatches, flexible schedule & checklist builder, and exact reminder time.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RitualEditorScreen(
    habitId: String? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: RitualEditorViewModel = viewModel(
        key = "ritual_editor_${habitId ?: "new"}",
        factory = LambdaViewModelFactory {
            RitualEditorViewModel(locator.habitRepository, habitId)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showTimePicker by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    val accent = Color(state.colorArgb)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ritual_editor_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ritual_editor_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (habitId == null) "New habit" else "Edit habit",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = viewModel::save,
                    enabled = state.canSave,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("ritual_editor_save")
                ) {
                    Text(if (state.isSaving) "Saving…" else "Save")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // One-tap starter templates when creating a new habit
                if (habitId == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "QUICK TEMPLATES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LifeOSMonoFamily,
                                letterSpacing = 1.4.sp
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RITUAL_STARTER_TEMPLATES.forEach { template ->
                                Surface(
                                    onClick = { viewModel.applyTemplate(template) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(template.icon)
                                        Text(template.name, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Name & Cue
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text("Habit name") },
                    placeholder = { Text("e.g., Read 20 minutes") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ritual_name_input")
                )

                OutlinedTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = { Text("Why this matters (optional)") },
                    placeholder = { Text("A short cue or personal intention") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Emoji picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorLabel("ICON")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RITUAL_EMOJI_CHOICES.forEach { emoji ->
                            val selected = state.icon == emoji
                            Surface(
                                onClick = { viewModel.onIconSelect(emoji) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }

                // Ink Color swatches
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorLabel("INK ACCENT")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RITUAL_COLOR_SWATCHES.forEach { (_, argb) ->
                            val swatchColor = Color(argb)
                            val selected = state.colorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { viewModel.onColorSelect(argb) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Goal Type: Build vs Quit
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorLabel("HABIT DIRECTION")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(HabitType.BUILD to "Build", HabitType.QUIT to "Quit").forEach { (type, label) ->
                            EditorChip(
                                label = label,
                                selected = state.habitType == type,
                                accent = accent,
                                onClick = { viewModel.onHabitTypeSelect(type) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Tracking Mode (for Build habits)
                AnimatedVisibility(visible = state.habitType == HabitType.BUILD) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorLabel("TRACKING STYLE")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                HabitTrackingMode.TICK to "Yes / No",
                                HabitTrackingMode.COUNT to "Daily Count",
                                HabitTrackingMode.CHECKLIST to "Checklist"
                            ).forEach { (mode, label) ->
                                EditorChip(
                                    label = label,
                                    selected = state.trackingMode == mode,
                                    accent = accent,
                                    onClick = { viewModel.onTrackingModeSelect(mode) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (state.trackingMode == HabitTrackingMode.COUNT) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Daily target", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        IconButton(onClick = { viewModel.onGoalCountChange(-1) }) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease target")
                                        }
                                        Text(
                                            text = "${state.goalCount}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = LifeOSMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        IconButton(onClick = { viewModel.onGoalCountChange(1) }) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase target")
                                        }
                                    }
                                }
                            }
                        }

                        if (state.trackingMode == HabitTrackingMode.CHECKLIST) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.checklistSteps.forEachIndexed { index, step ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = step.label,
                                            onValueChange = { viewModel.updateChecklistStep(index, it) },
                                            placeholder = { Text("Step ${index + 1}") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (state.checklistSteps.size > 1) {
                                            IconButton(onClick = { viewModel.removeChecklistStep(index) }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove step")
                                            }
                                        }
                                    }
                                }
                                TextButton(onClick = viewModel::addChecklistStep) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add step")
                                }
                            }
                        }
                    }
                }

                // Schedule
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorLabel("SCHEDULE")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            HabitScheduleType.EVERY_DAY to "Every day",
                            HabitScheduleType.WEEKDAYS to "Specific days",
                            HabitScheduleType.TIMES_PER_WEEK to "Weekly goal"
                        ).forEach { (type, label) ->
                            EditorChip(
                                label = label,
                                selected = state.scheduleType == type,
                                accent = accent,
                                onClick = { viewModel.onScheduleTypeSelect(type) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (state.scheduleType == HabitScheduleType.WEEKDAYS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = day in state.selectedWeekdays
                                Surface(
                                    onClick = { viewModel.toggleWeekday(day) },
                                    shape = CircleShape,
                                    color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = day.name.take(1),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.scheduleType == HabitScheduleType.TIMES_PER_WEEK) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Days per week", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IconButton(onClick = { viewModel.onTimesPerWeekChange(-1) }) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Fewer days")
                                    }
                                    Text(
                                        text = "${state.timesPerWeek}x",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = LifeOSMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    IconButton(onClick = { viewModel.onTimesPerWeekChange(1) }) {
                                        Icon(Icons.Filled.Add, contentDescription = "More days")
                                    }
                                }
                            }
                        }
                    }
                }

                // Daily exact reminder toggle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = accent)
                            Column(Modifier.weight(1f)) {
                                Text("Daily reminder", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (state.reminderEnabled) {
                                        "Scheduled for ${DateTimeUtils.formatMinutes(state.reminderHour * 60 + state.reminderMinute)}"
                                    } else {
                                        "Optional gentle nudge"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.reminderEnabled,
                                onCheckedChange = viewModel::onReminderToggle
                            )
                        }
                        AnimatedVisibility(visible = state.reminderEnabled) {
                            TextButton(onClick = { showTimePicker = true }) {
                                Text("Change reminder time")
                            }
                        }
                    }
                }

                state.error?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = state.reminderHour,
            initialMinute = state.reminderMinute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onReminderTimeChange(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditorLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = LifeOSMonoFamily,
            letterSpacing = 1.4.sp
        ),
        color = MaterialTheme.colorScheme.secondary
    )
}

@Composable
private fun EditorChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
