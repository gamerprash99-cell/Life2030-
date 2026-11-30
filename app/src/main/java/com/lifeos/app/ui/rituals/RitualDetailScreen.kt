package com.lifeos.app.ui.rituals

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.completionTarget
import com.lifeos.app.core.util.isCompletionDone
import com.lifeos.app.data.db.entities.HabitEntity
import com.lifeos.app.data.db.entities.HabitScheduleType
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.HabitType
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.domain.model.HabitAnalytics
import com.lifeos.app.domain.model.HeatmapCell
import com.lifeos.app.domain.model.HeatmapIntensity
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSSpacing
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RitualDetailUiState(
    val habit: HabitEntity? = null,
    val analytics: HabitAnalytics? = null,
    val heatmap: List<HeatmapCell> = emptyList(),
    val todayEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    val todayProgress: Int = 0,
    val todayTarget: Int = 1,
    val isDoneToday: Boolean = false,
    val checklistSteps: List<RitualChecklistStepState> = emptyList(),
    val isLoaded: Boolean = false
)

class RitualDetailViewModel(
    private val habitId: String,
    private val habitRepository: HabitRepository,
    private val todayProvider: () -> LocalDate = { DateTimeUtils.today() }
) : ViewModel() {

    private val todayEpoch = todayProvider().toEpochDay()
    private val heatmapStart = todayEpoch - 83L // 12 full weeks (84 days)

    val uiState: StateFlow<RitualDetailUiState> = combine(
        habitRepository.observeAll(),
        habitRepository.observeArchived(),
        habitRepository.observeAllCompletions(),
        habitRepository.observeChecklistItems(habitId),
        habitRepository.observeChecklistChecks(habitId, todayEpoch)
    ) { active, archived, completions, items, checks ->
        val habit = active.firstOrNull { it.id == habitId }
            ?: archived.firstOrNull { it.id == habitId }
        if (habit == null) {
            RitualDetailUiState(isLoaded = true)
        } else {
            val today = todayProvider()
            val tEpoch = today.toEpochDay()
            val habitCompletions = completions.filter { it.habitId == habitId }
            val analytics = habitRepository.analyticsFor(habit, habitCompletions, today)
            val heatmap = habitRepository.heatmapFor(habit, habitCompletions, heatmapStart, tEpoch, tEpoch)
            val todayComp = habitCompletions.firstOrNull { it.dateEpochDay == tEpoch }

            val checkedIds = checks.filter { it.isChecked }.mapTo(mutableSetOf()) { it.itemId }
            val steps = items.sortedBy { it.position }.map { item ->
                RitualChecklistStepState(item.id, item.label, item.id in checkedIds)
            }
            val target = if (habit.trackingMode == HabitTrackingMode.CHECKLIST && steps.isNotEmpty()) {
                steps.size
            } else {
                habit.completionTarget(todayComp)
            }
            val progress = if (habit.trackingMode == HabitTrackingMode.CHECKLIST && steps.isNotEmpty()) {
                steps.count { it.checked }
            } else {
                todayComp?.progressCount ?: 0
            }

            RitualDetailUiState(
                habit = habit,
                analytics = analytics,
                heatmap = heatmap,
                todayEpochDay = tEpoch,
                todayProgress = progress,
                todayTarget = target.coerceAtLeast(1),
                isDoneToday = todayComp != null && habit.isCompletionDone(todayComp),
                checklistSteps = steps,
                isLoaded = true
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RitualDetailUiState()
    )

    fun toggleDay(epochDay: Long, currentlyDone: Boolean) {
        if (epochDay > todayProvider().toEpochDay()) return
        viewModelScope.launch {
            habitRepository.setTick(habitId, epochDay, !currentlyDone)
        }
    }

    fun incrementToday() {
        val current = uiState.value.todayProgress
        viewModelScope.launch {
            habitRepository.setCount(habitId, todayProvider().toEpochDay(), (current + 1).coerceAtMost(999))
        }
    }

    fun decrementToday() {
        val current = uiState.value.todayProgress
        viewModelScope.launch {
            habitRepository.setCount(habitId, todayProvider().toEpochDay(), (current - 1).coerceAtLeast(0))
        }
    }

    fun toggleStep(step: RitualChecklistStepState) {
        viewModelScope.launch {
            habitRepository.setChecklistItemChecked(habitId, todayProvider().toEpochDay(), step.id, !step.checked)
        }
    }

    fun archive(onDone: () -> Unit) {
        viewModelScope.launch {
            habitRepository.archive(habitId)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            habitRepository.delete(habitId)
            onDone()
        }
    }
}

/**
 * Brand-new Habit Detail & 12-Week Heatmap screen built from scratch.
 */
@Composable
fun RitualDetailScreen(
    habitId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locator = LocalServiceLocator.current
    val viewModel: RitualDetailViewModel = viewModel(
        key = "ritual_detail_$habitId",
        factory = LambdaViewModelFactory {
            RitualDetailViewModel(habitId, locator.habitRepository)
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (!state.isLoaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val habit = state.habit
    if (habit == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Habit not found", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    val analytics = state.analytics
    val accent = ritualAccentColor(habit.colorArgb)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ritual_detail_screen"),
        contentPadding = PaddingValues(
            start = LifeOSSpacing.screenPadding,
            end = LifeOSSpacing.screenPadding,
            top = LifeOSSpacing.sm,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top navigation & action bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ritual_detail_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        val shareBody = buildString {
                            append("${habit.icon} ${habit.name}\n")
                            if (analytics != null) {
                                append("Current streak: ${analytics.currentStreak} ${analytics.streakUnit}(s)\n")
                                append("Best streak: ${analytics.longestStreak} · This month: ${analytics.completionPercentThisMonth}%")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share habit progress"))
                    },
                    modifier = Modifier.testTag("ritual_detail_share")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share progress")
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("ritual_detail_edit")) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit habit")
                }
                IconButton(
                    onClick = { viewModel.archive(onBack) },
                    modifier = Modifier.testTag("ritual_detail_archive")
                ) {
                    Icon(Icons.Filled.Archive, contentDescription = "Archive habit")
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("ritual_detail_delete")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Hero identity + today's check-in card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.25.dp, accent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(habit.icon, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val scheduleSummary = when (habit.scheduleType) {
                                HabitScheduleType.EVERY_DAY -> "Every day"
                                HabitScheduleType.WEEKDAYS -> "Selected weekdays"
                                HabitScheduleType.TIMES_PER_WEEK -> "${habit.timesPerPeriod ?: 3}x per week"
                                HabitScheduleType.TIMES_PER_MONTH -> "${habit.timesPerPeriod ?: 10}x per month"
                                HabitScheduleType.MONTH_DAYS -> "Selected month days"
                                HabitScheduleType.LEGACY -> habit.frequency.name.lowercase()
                                    .replaceFirstChar { it.uppercase() }
                            }
                            Text(
                                text = if (habit.habitType == HabitType.QUIT) "Quit · $scheduleSummary" else scheduleSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                        if (habit.trackingMode == HabitTrackingMode.TICK) {
                            RitualCheckOrb(
                                checked = state.isDoneToday,
                                accent = accent,
                                contentDescriptionText = "Toggle today",
                                onToggle = { viewModel.toggleDay(state.todayEpochDay, state.isDoneToday) }
                            )
                        }
                    }

                    habit.description?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Count controls
                    if (habit.trackingMode == HabitTrackingMode.COUNT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Today: ${state.todayProgress} / ${state.todayTarget}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = LifeOSMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.decrementToday()
                                    },
                                    enabled = state.todayProgress > 0,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                                    }
                                }
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.incrementToday()
                                    },
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Checklist items for today
                    if (habit.trackingMode == HabitTrackingMode.CHECKLIST && state.checklistSteps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.checklistSteps.forEach { step ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleStep(step)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(22.dp),
                                        shape = CircleShape,
                                        color = if (step.checked) accent else Color.Transparent,
                                        border = BorderStroke(1.5.dp, if (step.checked) accent else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        if (step.checked) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = step.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (step.checked) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (step.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    habit.reminderEpochMillis?.let { millis ->
                        val minutes = DateTimeUtils.minutesOfDay(millis)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Daily reminder at ${DateTimeUtils.formatMinutes(minutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Metrics
        if (analytics != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "CURRENT STREAK",
                            value = "${analytics.currentStreak}",
                            caption = "${analytics.streakUnit}(s)",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "BEST STREAK",
                            value = "${analytics.longestStreak}",
                            caption = "personal record",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "THIS MONTH",
                            value = "${analytics.completionPercentThisMonth}%",
                            caption = "${analytics.completionsThisMonth}/${analytics.totalDaysThisMonth} days",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "ALL-TIME",
                            value = "${analytics.totalCompletionsAllTime}",
                            caption = "completed days",
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Interactive 12-week heatmap
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "12-WEEK HISTORY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LifeOSMonoFamily,
                                    letterSpacing = 1.4.sp
                                ),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Tap any day to toggle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 12 columns (weeks) x 7 rows (days)
                    val weeks = remember(state.heatmap) { state.heatmap.chunked(7) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weeks.forEach { week ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { cell ->
                                    val isDone = cell.intensity == HeatmapIntensity.COMPLETED ||
                                        cell.intensity == HeatmapIntensity.EXCEPTIONAL
                                    val cellColor by animateColorAsState(
                                        targetValue = when (cell.intensity) {
                                            HeatmapIntensity.EXCEPTIONAL -> accent
                                            HeatmapIntensity.COMPLETED -> accent.copy(alpha = 0.85f)
                                            HeatmapIntensity.PARTIAL -> accent.copy(alpha = 0.35f)
                                            HeatmapIntensity.MISSED -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            HeatmapIntensity.NO_DATA -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f)
                                        },
                                        animationSpec = tween(220),
                                        label = "heat_${cell.epochDay}"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cellColor)
                                            .clickable(enabled = cell.epochDay <= state.todayEpochDay) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleDay(cell.epochDay, isDone)
                                            }
                                    )
                                }
                            }
                        }
                    }

                    val startStr = remember(state.heatmap) {
                        state.heatmap.firstOrNull()?.let {
                            LocalDate.ofEpochDay(it.epochDay)
                                .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                        }.orEmpty()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(startStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${habit.name}\"?") },
            text = { Text("This removes the habit and all recorded history permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(onBack)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LifeOSMonoFamily,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = LifeOSMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
