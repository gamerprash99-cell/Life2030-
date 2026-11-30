package com.lifeos.app.ui.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.ui.components.ExactAlarmPermissionHost
import com.lifeos.app.ui.components.LifeOSCard
import com.lifeos.app.ui.components.LifeOSGradientButton
import com.lifeos.app.ui.components.LifeOSHeroCard
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSSegmentedControl
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.components.LiquidGlassFab
import com.lifeos.app.ui.components.LiquidGlassSurface
import com.lifeos.app.ui.components.ReminderPermissionHost
import com.lifeos.app.ui.components.ReminderRepeatSelector
import com.lifeos.app.ui.components.ReminderTimePickerDialog
import com.lifeos.app.ui.components.rememberExactAlarmPermissionHost
import com.lifeos.app.ui.components.rememberReminderPermissionHost
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import java.time.Instant

class TasksViewModel(private val taskRepository: TaskRepository) : ViewModel() {
    private val today = DateTimeUtils.today().toEpochDay()
    val tasksToday: StateFlow<List<TaskEntity>> = taskRepository.observeForDay(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val overdue: StateFlow<List<TaskEntity>> = taskRepository.observeOverdue(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Unfinished work due after today. Read only while the "Upcoming" filter is
     * actually selected, so the query's subscription is not paid for on every
     * visit to a screen most people use on today's plan.
     */
    val upcoming: StateFlow<List<TaskEntity>> = taskRepository.observeUpcoming(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleTask(id: String, completed: Boolean) = viewModelScope.launch { taskRepository.setCompleted(id, completed) }

    fun addTask(
        title: String,
        description: String?,
        category: String?,
        priority: TaskPriority,
        repeatRule: RepeatRule,
        reminderTime: LocalTime?,
        reminderRepeatType: ReminderRepeatType
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val reminder = reminderTime?.let { DateTimeUtils.today().atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            taskRepository.createTask(
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                dueDateEpochDay = today,
                dueTimeMinutes = reminderTime?.let { it.hour * 60 + it.minute },
                priority = priority,
                category = category?.trim()?.takeIf { it.isNotBlank() },
                reminderEpochMillis = reminder,
                reminderRepeatType = reminderRepeatType,
                repeatRule = repeatRule
            )
        }
    }

    fun keepForTomorrow(id: String) = viewModelScope.launch { taskRepository.keepForTomorrow(id, today) }

    /** Updates (or clears) a task's reminder time/cadence via the shared reminder pipeline. */
    fun updateReminder(id: String, reminderEpochMillis: Long?, repeatType: ReminderRepeatType) = viewModelScope.launch {
        taskRepository.setReminder(id, reminderEpochMillis, repeatType)
    }

    /** The task's current reminder repeat cadence (for the edit dialog's initial state). */
    fun reminderRepeatFor(taskId: String, onResult: (ReminderRepeatType) -> Unit) = viewModelScope.launch {
        onResult(taskRepository.getReminderFor(taskId)?.repeatType ?: ReminderRepeatType.ONCE)
    }
}

/** The three scopes the task list can be viewed through. */
private enum class TaskScope(val label: String) { ALL("All"), TODAY("Today"), UPCOMING("Upcoming") }

@Composable
fun TasksScreen() {
    val locator = LocalServiceLocator.current
    val viewModel: TasksViewModel = viewModel(factory = LambdaViewModelFactory { TasksViewModel(locator.taskRepository) })
    val today by viewModel.tasksToday.collectAsState()
    val overdue by viewModel.overdue.collectAsState()
    // TODAY is the landing scope: it is the list the screen was built around, and
    // keeping it the default means the view a user first sees does not change when
    // `All` starts carrying the future as well.
    var scope by rememberSaveable { mutableStateOf(TaskScope.TODAY) }
    // Read only when a scope that shows it is on screen — see TasksViewModel.upcoming.
    val upcoming by remember(scope) {
        if (scope == TaskScope.ALL || scope == TaskScope.UPCOMING) viewModel.upcoming else flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var editReminderTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editRepeatType by remember { mutableStateOf(ReminderRepeatType.ONCE) }
    val coroutineScope = rememberCoroutineScope()

    // `All` was identical to `Today` — both read the same `today` list — so the
    // chip looked like a filter and did nothing. `All` now also carries everything
    // still ahead; overdue work keeps its own section above the list instead of
    // being listed twice, exactly as it already was under `Today`.
    val inScope = when (scope) {
        TaskScope.TODAY -> today
        TaskScope.ALL -> today + upcoming
        TaskScope.UPCOMING -> upcoming
    }
    val categories = remember(inScope) {
        inScope.mapNotNull { it.category }.distinct().sorted()
    }
    // A category chip for a category that no longer exists in the current scope
    // would silently show nothing, so an out-of-scope selection falls back to All.
    val activeCategory = category?.takeIf { it in categories }
    val filtered = activeCategory?.let { c -> inScope.filter { it.category == c } } ?: inScope
    val showOverdue = overdue.isNotEmpty() && scope != TaskScope.UPCOMING
    // The header counts what is actually on screen — the list plus the overdue
    // section when it is shown. De-duplicated because a task due today with a
    // time already past is reported by both the day query and the overdue query.
    val visible = if (showOverdue) (inScope + overdue).distinctBy { it.id } else inScope
    val pending = visible.count { !it.isCompleted }
    val completed = visible.count { it.isCompleted }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        // The parent LifeOSNavHost Scaffold has already inset this destination
        // for the status bar, the bottom navigation and the system navigation
        // area. `Modifier.padding` does not *consume* insets, so a nested
        // Scaffold asking for `systemBars` again added the status bar and the
        // navigation bar a second time — a blank band above the header and below
        // the last card, and a FAB pushed down under the bottom navigation.
        // Zeroing the nested content insets leaves the destination's own real
        // safe area exactly as the NavHost computed it.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            LiquidGlassFab(
                icon = Icons.Filled.Add,
                contentDescription = "Add task",
                onClick = { showAddDialog = true }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth().padding(padding),
            contentPadding = PaddingValues(
                start = LifeOSSpacing.screenPadding,
                end = LifeOSSpacing.screenPadding,
                top = 8.dp,
                bottom = LifeOSSpacing.fabContentClearance
            ),
            verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sectionSpacing)
        ) {
            item { TasksHeader(pending = pending, completed = completed) }
            if (pending + completed > 0) {
                item { TasksProgressHero(pending = pending, completed = completed) }
            }
            item { TaskScopeRow(selected = scope, onSelect = { scope = it }) }
            // The category chips only earn their row once there is more than one
            // real category to switch between; with none, they duplicated the
            // scope row and made a single "All" chip look like a broken filter.
            if (categories.size > 1) {
                item {
                    CategoryFilterRow(
                        categories = categories,
                        selected = activeCategory,
                        onSelect = { category = it }
                    )
                }
            }
            if (showOverdue) {
                item { TasksSectionHeader(title = "Overdue", count = overdue.size) }
                items(overdue, key = { "overdue-${it.id}" }) { task ->
                    TaskCard(
                        task = task,
                        onToggle = { viewModel.toggleTask(task.id, it) },
                        onKeepForTomorrow = { viewModel.keepForTomorrow(task.id) },
                        onEditReminder = {
                            coroutineScope.launch {
                                viewModel.reminderRepeatFor(task.id) { editRepeatType = it }
                                editReminderTask = task
                            }
                        }
                    )
                }
            }
            item {
                TasksSectionHeader(
                    title = if (activeCategory != null) activeCategory else scope.focusTitle(),
                    count = filtered.count { !it.isCompleted }
                )
            }
            val pendingTasks = filtered.filter { !it.isCompleted }
            if (pendingTasks.isEmpty()) {
                item {
                    EmptyFocusCard(
                        scope = scope,
                        currentFilter = activeCategory,
                        onAddTask = { showAddDialog = true }
                    )
                }
            } else {
                items(pendingTasks, key = { "${scope.name}-${it.id}" }) { task ->
                    TaskCard(
                        task = task,
                        onToggle = { viewModel.toggleTask(task.id, it) },
                        onKeepForTomorrow = { viewModel.keepForTomorrow(task.id) },
                        onEditReminder = {
                            coroutineScope.launch {
                                viewModel.reminderRepeatFor(task.id) { editRepeatType = it }
                                editReminderTask = task
                            }
                        }
                    )
                }
            }
            if (scope != TaskScope.UPCOMING && completed > 0) {
                item { TasksSectionHeader(title = "Completed", count = completed) }
                items(filtered.filter { t -> t.isCompleted }, key = { t -> "done-${t.id}" }) { task ->
                    TaskCard(
                        task = task,
                        onToggle = { viewModel.toggleTask(task.id, it) },
                        onKeepForTomorrow = {},
                        onEditReminder = {
                            coroutineScope.launch {
                                viewModel.reminderRepeatFor(task.id) { editRepeatType = it }
                                editReminderTask = task
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        NewTaskDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, description, category, priority, repeatRule, reminderTime, reminderRepeatType ->
                viewModel.addTask(
                    title = title,
                    description = description,
                    category = category,
                    priority = priority,
                    repeatRule = repeatRule,
                    reminderTime = reminderTime,
                    reminderRepeatType = reminderRepeatType
                )
                showAddDialog = false
            }
        )
    }

    editReminderTask?.let { task ->
        TaskReminderEditorDialog(
            task = task,
            initialRepeatType = editRepeatType,
            onDismiss = { editReminderTask = null },
            onSave = { millis, repeatType ->
                viewModel.updateReminder(task.id, millis, repeatType)
                editReminderTask = null
            }
        )
    }
}

@Composable
private fun TasksHeader(pending: Int, completed: Int) {
    LifeOSTopBar(
        title = "Tasks & Projects",
        subtitle = "$pending pending · $completed completed",
        modifier = Modifier
    )
}

/**
 * The one thing that leads Tasks: how much of the visible list is cleared, as a
 * single animated ratio. Both numbers are the same counts the header states, so
 * the hero can never disagree with the list beneath it.
 */
@Composable
private fun TasksProgressHero(pending: Int, completed: Int) {
    val total = pending + completed
    val fraction = if (total > 0) completed.toFloat() / total else 0f
    val progress by animateFloatAsState(fraction, tween(600), label = "tasksProgress")
    LifeOSHeroCard {
        Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "IN FOCUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = com.lifeos.app.ui.theme.LifeOSGoldBright
                    )
                    Text(
                        "$completed of $total",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = com.lifeos.app.ui.theme.LifeOSMonoFamily),
                        color = Color.White
                    )
                    Text(
                        if (pending == 0) "Every task cleared" else "$pending still open",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Box(
                    Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${(fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.lifeos.app.ui.theme.LifeOSMonoFamily),
                        color = Color.White
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(LifeOSRadius.pill))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(LifeOSRadius.pill))
                        .background(com.lifeos.app.ui.theme.LifeOSGoldBright)
                )
            }
        }
    }
}

/**
 * Scope chips. Given zero horizontal content padding of its own: the chips live
 * inside the screen's padded LazyColumn, and a LazyRow that also padded itself
 * pushed the row that far right and made it look misaligned against the header
 * and the section titles above it.
 */
@Composable
private fun TaskScopeRow(selected: TaskScope, onSelect: (TaskScope) -> Unit) {
    LifeOSSegmentedControl(
        options = TaskScope.entries.toList(),
        selected = selected,
        onSelect = onSelect,
        label = { it.label }
    )
}

@Composable
private fun CategoryFilterRow(categories: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("All categories") },
                shape = RoundedCornerShape(11.dp)
            )
        }
        items(categories, key = { it }) { category ->
            val isSelected = category == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(category) },
                label = {
                    Text(category, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    iconColor = MaterialTheme.colorScheme.primary,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    selectedTrailingIconColor = MaterialTheme.colorScheme.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                    selectedBorderColor = Color.Transparent,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 0.dp
                )
            )
        }
    }
}

@Composable
/** The heading for whichever scope is on screen, or for a single category within it. */
/** Reads naturally after "today"/"tomorrow"-style wording, e.g. "No work tasks today". */
private fun TaskScope.adverb(): String = when (this) {
    TaskScope.ALL -> "yet"
    TaskScope.TODAY -> "today"
    TaskScope.UPCOMING -> "coming up"
}

private fun TaskScope.focusTitle(): String = when (this) {
    TaskScope.ALL -> "All Tasks"
    TaskScope.TODAY -> "Today's Focus"
    TaskScope.UPCOMING -> "Upcoming"
}

@Composable
private fun TasksSectionHeader(title: String, count: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        LifeOSPill(text = "$count")
    }
}

@Composable
private fun EmptyFocusCard(scope: TaskScope, currentFilter: String?, onAddTask: () -> Unit) {
    LifeOSCard(
        modifier = Modifier.fillMaxWidth(),
        tint = MaterialTheme.colorScheme.primary
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Spa,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                when {
                    currentFilter != null -> "No $currentFilter tasks ${scope.adverb()}"
                    scope == TaskScope.UPCOMING -> "Nothing coming up"
                    scope == TaskScope.TODAY -> "Nothing scheduled today"
                    else -> "No tasks yet"
                },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                when {
                    currentFilter != null -> "Try another category, or add one here."
                    scope == TaskScope.UPCOMING -> "Add a task with a future due date and it will show up here."
                    else -> "Keep your plan small, calm, and intentional."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            com.lifeos.app.ui.components.LifeOSPrimaryButton(
                text = "Add a task",
                icon = Icons.Filled.Add,
                modifier = Modifier.fillMaxWidth(),
                onClick = onAddTask
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    onToggle: (Boolean) -> Unit,
    onKeepForTomorrow: () -> Unit,
    onEditReminder: () -> Unit
) {
    val semantic = LocalLifeOSSemanticColors.current
    LifeOSCard(
        modifier = Modifier.fillMaxWidth(),
        tint = if (task.isCompleted) semantic.success else Color.Unspecified
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) semantic.success else Color.Transparent)
                    .then(
                        if (!task.isCompleted) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        } else Modifier
                    )
                    .clickable { onToggle(!task.isCompleted) },
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Mark incomplete",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (!task.description.isNullOrBlank()) {
                    Text(
                        task.description!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                TaskMetaRow(task, onEditReminder)
            }
            if (!task.isCompleted) {
                IconButton(
                    onClick = onKeepForTomorrow,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Move to tomorrow",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskMetaRow(task: TaskEntity, onEditReminder: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        task.category?.let { category ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    "#$category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        task.repeatRule?.takeIf { it != RepeatRule.NONE }?.let { rule ->
            MetaItem(icon = Icons.Filled.Repeat, text = repeatLabel(rule))
        }
        task.reminderEpochMillis?.let { millis ->
            // Tappable reminder chip — opens the same full-screen aware
            // reminder editor used by habits (parity requirement).
            Surface(
                onClick = onEditReminder,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        reminderTimeLabel(millis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        dueDateLabel(task)?.let { time ->
            MetaItem(icon = Icons.Filled.Schedule, text = time)
        }
    }
}

@Composable
private fun reminderTimeLabel(epochMillis: Long): String {
    val time = LocalTime.from(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    return "Remind at ${DateTimeUtils.formatMinutes(time.hour * 60 + time.minute)}"
}

@Composable
private fun MetaItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TaskReminderEditorDialog(
    task: TaskEntity,
    initialRepeatType: ReminderRepeatType,
    onDismiss: () -> Unit,
    onSave: (Long?, ReminderRepeatType) -> Unit
) {
    var time by remember(task.id) {
        mutableStateOf(task.reminderEpochMillis?.let { LocalTime.from(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) })
    }
    var repeatType by remember(task.id) { mutableStateOf(initialRepeatType) }
    var showTimePicker by remember { mutableStateOf(false) }
    // Only reached when the user actually arms a timed reminder — never at startup.
    val permissionHost: ReminderPermissionHost = rememberReminderPermissionHost()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Task reminder", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Surface(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (time != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text("Reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    time?.let { "Remind at ${DateTimeUtils.formatMinutes(it.hour * 60 + it.minute)}" } ?: "Set a reminder",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (time != null) {
                                Surface(
                                    onClick = { time = null },
                                    shape = CircleShape,
                                    color = Color.Transparent
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Clear reminder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp).size(16.dp)
                                    )
                                }
                            } else {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (time != null) {
                        Text("Repeat reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ReminderRepeatSelector(selected = repeatType, onSelect = { repeatType = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss, shape = RoundedCornerShape(16.dp)) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                val millis = time?.let {
                                    DateTimeUtils.today().atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                }
                                val submit = { onSave(millis, repeatType); onDismiss() }
                                // Ask for notification permission when arming, but never
                                // drop the user's choice if it is declined: the reminder
                                // is stored and degrades to the silent scheduler path.
                                if (millis != null) permissionHost.runProtectedOrContinue(submit) else submit()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text("Save", modifier = Modifier.padding(horizontal = 6.dp)) }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initial = time ?: LocalTime.now(),
            onDismiss = { showTimePicker = false },
            onConfirm = {
                time = it
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun NewTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String?, String?, TaskPriority, RepeatRule, LocalTime?, ReminderRepeatType) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var repeatRule by remember { mutableStateOf(RepeatRule.NONE) }
    var reminderTime by remember { mutableStateOf<LocalTime?>(null) }
    var reminderRepeatType by remember { mutableStateOf(ReminderRepeatType.ONCE) }
    var showTimePicker by remember { mutableStateOf(false) }
    var priorityMenuOpen by remember { mutableStateOf(false) }
    var repeatMenuOpen by remember { mutableStateOf(false) }
    // Only reached when the user actually sets a timed reminder — never at startup.
    val permissionHost: ReminderPermissionHost = rememberReminderPermissionHost()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 560.dp)
                    .heightIn(max = 640.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                tonalElevation = 1.dp
            ) {
                Column(Modifier.padding(top = 18.dp, bottom = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("New task", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Add to today's plan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 24.dp, end = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LavenderTextField(value = title, onValueChange = { title = it }, placeholder = "What do you need to do?")
                        LavenderTextField(value = description, onValueChange = { description = it }, placeholder = "Description (optional)", maxLines = 3)
                        LavenderTextField(value = category, onValueChange = { category = it }, placeholder = "Category (optional)")

                        SelectField(
                            label = "Priority",
                            value = priorityLabel(priority),
                            expanded = priorityMenuOpen,
                            onToggle = { priorityMenuOpen = !priorityMenuOpen; repeatMenuOpen = false },
                            leadingContent = { PriorityDot(priority) }
                        ) {
                            TaskPriority.entries.forEach { option ->
                                MenuOption(
                                    text = priorityLabel(option),
                                    selected = option == priority,
                                    leading = { PriorityDot(option) },
                                    onClick = { priority = option; priorityMenuOpen = false }
                                )
                            }
                        }

                        SelectField(
                            label = "Repeat",
                            value = repeatLabel(repeatRule),
                            expanded = repeatMenuOpen,
                            onToggle = { repeatMenuOpen = !repeatMenuOpen; priorityMenuOpen = false }
                        ) {
                            RepeatRule.entries.forEach { rule ->
                                MenuOption(
                                    text = repeatLabel(rule),
                                    selected = rule == repeatRule,
                                    onClick = { repeatRule = rule; repeatMenuOpen = false }
                                )
                            }
                        }

                        Surface(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = if (reminderTime != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text("Reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        reminderTime?.let { "Remind at ${DateTimeUtils.formatMinutes(it.hour * 60 + it.minute)}" } ?: "Set a reminder",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (reminderTime != null) {
                                    Surface(
                                        onClick = { reminderTime = null },
                                        shape = CircleShape,
                                        color = Color.Transparent
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Clear reminder",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(8.dp).size(16.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        Icons.Filled.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (reminderTime != null) {
                            Text("Repeat reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ReminderRepeatSelector(selected = reminderRepeatType, onSelect = { reminderRepeatType = it })
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss, shape = RoundedCornerShape(16.dp)) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                val submit = {
                                    onAdd(title, description, category, priority, repeatRule, reminderTime, reminderRepeatType)
                                }
                                // The task is created either way; a declined
                                // notification permission must not discard it.
                                if (reminderTime != null) permissionHost.runProtectedOrContinue(submit) else submit()
                            },
                            enabled = title.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Add", modifier = Modifier.padding(horizontal = 6.dp))
                        }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initial = reminderTime ?: LocalTime.now(),
            onDismiss = { showTimePicker = false },
            onConfirm = {
                reminderTime = it
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun LavenderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge) },
        singleLine = maxLines == 1,
        maxLines = maxLines,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/** A tappable dropdown-style field with an anchored [DropdownMenu] rendered by [menu]. */
@Composable
private fun SelectField(
    label: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    leadingContent: @Composable () -> Unit = {},
    menu: @Composable () -> Unit
) {
    Box(Modifier.fillMaxWidth()) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                leadingContent()
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onToggle,
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.widthIn(min = 220.dp)
        ) {
            menu()
        }
    }
}

@Composable
private fun MenuOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f) else Color.Transparent)
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PriorityDot(priority: TaskPriority, size: Dp = 11.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(priorityColor(priority)))
}

@Composable
private fun priorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> MaterialTheme.colorScheme.error
    TaskPriority.MEDIUM -> LocalLifeOSSemanticColors.current.warning
    TaskPriority.LOW -> LocalLifeOSSemanticColors.current.success
}

private fun priorityLabel(priority: TaskPriority): String = when (priority) {
    TaskPriority.HIGH -> "High"
    TaskPriority.MEDIUM -> "Medium"
    TaskPriority.LOW -> "Low"
}

private fun repeatLabel(rule: RepeatRule): String = when (rule) {
    RepeatRule.NONE -> "Doesn't repeat"
    RepeatRule.DAILY -> "Repeat daily"
    RepeatRule.WEEKLY -> "Repeat weekly"
    RepeatRule.MONTHLY -> "Repeat monthly"
    RepeatRule.CUSTOM_DAYS -> "Custom days"
}

private fun dueDateLabel(task: TaskEntity): String? {
    val dueDay = task.dueDateEpochDay ?: return null
    val today = DateTimeUtils.today().toEpochDay()
    val day = when (dueDay) {
        today -> "Today"
        today + 1 -> "Tomorrow"
        else -> DateTimeUtils.formatFullDate(DateTimeUtils.epochDayToLocalDate(dueDay))
    }
    return task.dueTimeMinutes?.let { "$day · ${DateTimeUtils.formatMinutes(it)}" } ?: day
}