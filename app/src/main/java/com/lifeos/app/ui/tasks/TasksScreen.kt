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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.ui.components.ExactAlarmPermissionHost
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.LifeOSCard
import com.lifeos.app.ui.components.LifeOSGradientButton
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.components.LiquidGlassSurface
import com.lifeos.app.ui.components.NativeSegmentedControl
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

    fun addSmartTask(cmd: SmartCommand.CreateTask) {
        if (cmd.title.isBlank()) return
        viewModelScope.launch {
            taskRepository.createTask(
                title = cmd.title.trim(),
                description = null,
                dueDateEpochDay = cmd.dueDateEpochDay,
                dueTimeMinutes = cmd.dueTimeMinutes,
                priority = cmd.priority,
                category = cmd.category,
                reminderEpochMillis = cmd.reminderEpochMillis,
                reminderRepeatType = cmd.reminderRepeatType,
                repeatRule = cmd.repeatRule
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
fun TasksScreen(onBack: (() -> Unit)? = null) {
    val locator = LocalServiceLocator.current
    val viewModel: TasksViewModel = viewModel(factory = LambdaViewModelFactory { TasksViewModel(locator.taskRepository) })
    val today by viewModel.tasksToday.collectAsState()
    val overdue by viewModel.overdue.collectAsState()
    var scope by rememberSaveable { mutableStateOf(TaskScope.TODAY) }
    val upcoming by remember(scope) {
        if (scope == TaskScope.ALL || scope == TaskScope.UPCOMING) viewModel.upcoming else flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var editReminderTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editRepeatType by remember { mutableStateOf(ReminderRepeatType.ONCE) }
    var quickInput by rememberSaveable { mutableStateOf("") }
    val previewSmart = remember(quickInput) {
        if (quickInput.trim().length >= 2) OfflineSmartCommandParser.parseTaskOrReminder(quickInput) else null
    }
    val reminderPermissionHost = rememberReminderPermissionHost()
    val coroutineScope = rememberCoroutineScope()

    val inScope = when (scope) {
        TaskScope.TODAY -> today
        TaskScope.ALL -> today + upcoming
        TaskScope.UPCOMING -> upcoming
    }
    val categories = remember(inScope) {
        inScope.mapNotNull { it.category }.distinct().sorted()
    }
    val activeCategory = category?.takeIf { it in categories }
    val filtered = activeCategory?.let { c -> inScope.filter { it.category == c } } ?: inScope
    val showOverdue = overdue.isNotEmpty() && scope != TaskScope.UPCOMING
    val visible = if (showOverdue) (inScope + overdue).distinctBy { it.id } else inScope
    val pending = visible.count { !it.isCompleted }
    val completed = visible.count { it.isCompleted }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LifeOSTopBar(
                title = "Tasks",
                subtitle = "$pending open · $completed done",
                onBack = onBack,
                actions = {
                    Surface(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("tasks_add_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "Add task",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "New",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            )

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = LifeOSSpacing.screenPadding,
                    end = LifeOSSpacing.screenPadding,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "tasks_quick_bar") {
                    TasksQuickNaturalBar(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        preview = previewSmart,
                        onSubmit = {
                            val cmd = OfflineSmartCommandParser.parseTaskOrReminder(quickInput)
                            if (cmd != null) {
                                val run = {
                                    viewModel.addSmartTask(cmd)
                                    quickInput = ""
                                }
                                if (cmd.reminderEpochMillis != null) {
                                    reminderPermissionHost.runProtectedOrContinue(run)
                                } else {
                                    run()
                                }
                            }
                        }
                    )
                }

                item(key = "tasks_scope") {
                    NativeSegmentedControl(
                        options = TaskScope.entries.toList(),
                        selected = scope,
                        onSelect = { scope = it },
                        label = { it.label },
                        tagPrefix = "tasks_scope"
                    )
                }

                if (categories.size > 1) {
                    item(key = "tasks_categories") {
                        CategoryFilterRow(
                            categories = categories,
                            selected = activeCategory,
                            onSelect = { category = it }
                        )
                    }
                }

                if (showOverdue) {
                    item(key = "tasks_overdue_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GroupedSectionHeader(title = "Overdue", count = "${overdue.size}")
                            GroupedCard {
                                overdue.forEachIndexed { idx, task ->
                                    TaskGroupedRow(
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
                                    if (idx < overdue.lastIndex) GroupedInsetDivider(startIndent = 52.dp)
                                }
                            }
                        }
                    }
                }

                val pendingTasks = filtered.filter { !it.isCompleted }
                item(key = "tasks_pending_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupedSectionHeader(
                            title = activeCategory ?: scope.focusTitle(),
                            count = "${pendingTasks.size}"
                        )
                        if (pendingTasks.isEmpty()) {
                            EmptyFocusCard(
                                scope = scope,
                                currentFilter = activeCategory,
                                onAddTask = { showAddDialog = true }
                            )
                        } else {
                            GroupedCard {
                                pendingTasks.forEachIndexed { idx, task ->
                                    TaskGroupedRow(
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
                                    if (idx < pendingTasks.lastIndex) GroupedInsetDivider(startIndent = 52.dp)
                                }
                            }
                        }
                    }
                }

                val completedTasks = filtered.filter { it.isCompleted }
                if (scope != TaskScope.UPCOMING && completedTasks.isNotEmpty()) {
                    item(key = "tasks_completed_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GroupedSectionHeader(title = "Completed", count = "${completedTasks.size}")
                            GroupedCard {
                                completedTasks.forEachIndexed { idx, task ->
                                    TaskGroupedRow(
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
                                    if (idx < completedTasks.lastIndex) GroupedInsetDivider(startIndent = 52.dp)
                                }
                            }
                        }
                    }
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
private fun TasksQuickNaturalBar(
    value: String,
    onValueChange: (String) -> Unit,
    preview: SmartCommand.CreateTask?,
    onSubmit: () -> Unit
) {
    GroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            "Quick add: “Call Alex tomorrow 6pm”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasks_smart_input")
                    )
                }
                if (value.isNotBlank()) {
                    Surface(
                        onClick = onSubmit,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("tasks_smart_submit")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Add smart task",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            if (preview != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = preview.summaryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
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
private fun EmptyFocusCard(scope: TaskScope, currentFilter: String?, onAddTask: () -> Unit) {
    GroupedCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                when {
                    currentFilter != null -> "No $currentFilter tasks ${scope.adverb()}"
                    scope == TaskScope.UPCOMING -> "Nothing coming up"
                    scope == TaskScope.TODAY -> "Nothing scheduled today"
                    else -> "No tasks yet"
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                when {
                    currentFilter != null -> "Try another category or add one below."
                    scope == TaskScope.UPCOMING -> "Add a task with a future date using the smart bar above."
                    else -> "Type a reminder above or tap New to add a detailed task."
                },
                style = MaterialTheme.typography.bodySmall,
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
private fun TaskGroupedRow(
    task: TaskEntity,
    onToggle: (Boolean) -> Unit,
    onKeepForTomorrow: () -> Unit,
    onEditReminder: () -> Unit
) {
    val semantic = LocalLifeOSSemanticColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(if (task.isCompleted) semantic.success else Color.Transparent)
                .then(
                    if (!task.isCompleted) {
                        Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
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
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            TaskMetaRow(task, onEditReminder)
        }
        if (!task.isCompleted) {
            IconButton(
                onClick = onKeepForTomorrow,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Move to tomorrow",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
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