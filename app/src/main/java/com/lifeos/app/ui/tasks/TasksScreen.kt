package com.lifeos.app.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.NativeSegmentedControl
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Brand-new Tasks screen built from scratch with clean grouped sections,
 * daily completion summary, scope tabs, priority/category filtering,
 * tactile checkmarks, and a native bottom sheet composer.
 */
@Composable
fun TasksScreen(onBack: (() -> Unit)? = null) {
    val locator = LocalServiceLocator.current
    val viewModel: TasksViewModel = viewModel(
        factory = LambdaViewModelFactory { TasksViewModel(locator.taskRepository) }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingReminderTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editingRepeatType by remember { mutableStateOf(ReminderRepeatType.ONCE) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                text = {
                    Text(
                        text = "New Task",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                modifier = Modifier.testTag("tasks_add_button")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("tasks_screen"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Top Header
            item(key = "tasks_header") {
                TasksTopHeader(
                    todayDone = state.todayDoneCount,
                    todayTotal = state.todayTotalCount,
                    onBack = onBack
                )
            }

            // 2. Daily Progress & Stats Card
            item(key = "tasks_summary") {
                TasksProgressOverviewCard(
                    todayDone = state.todayDoneCount,
                    todayTotal = state.todayTotalCount,
                    overdueCount = state.overdueCount,
                    upcomingCount = state.upcomingCount,
                    fraction = state.todayCompletionFraction
                )
            }

            // 3. Scope Switcher (Today · Upcoming · All)
            item(key = "tasks_scope") {
                NativeSegmentedControl(
                    options = TaskTab.entries.toList(),
                    selected = state.selectedTab,
                    onSelect = viewModel::selectTab,
                    label = { tab ->
                        when (tab) {
                            TaskTab.TODAY -> "Today"
                            TaskTab.UPCOMING -> if (state.upcomingCount > 0) "Upcoming (${state.upcomingCount})" else "Upcoming"
                            TaskTab.ALL -> "All"
                        }
                    },
                    tagPrefix = "tasks_scope"
                )
            }

            // 4. Filter Strip (High priority + Categories when available)
            if (state.availableCategories.isNotEmpty() || state.pendingTasks.isNotEmpty() || state.overdueTasks.isNotEmpty()) {
                item(key = "tasks_filters") {
                    TasksFilterStrip(
                        highPriorityOnly = state.highPriorityOnly,
                        onToggleHighPriority = viewModel::toggleHighPriorityFilter,
                        categories = state.availableCategories,
                        selectedCategory = state.selectedCategory,
                        onSelectCategory = viewModel::selectCategory
                    )
                }
            }

            // 5. Overdue Section (when applicable)
            if (state.overdueTasks.isNotEmpty()) {
                item(key = "tasks_overdue") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupedSectionHeader(
                            title = "Overdue",
                            count = "${state.overdueTasks.size}"
                        )
                        GroupedCard {
                            state.overdueTasks.forEachIndexed { idx, task ->
                                if (idx > 0) GroupedInsetDivider(startIndent = 56.dp)
                                ModernTaskRow(
                                    task = task,
                                    todayEpochDay = state.todayEpochDay,
                                    isOverdue = true,
                                    onToggle = { viewModel.toggleCompleted(task.id, it) },
                                    onMoveToToday = { viewModel.moveToToday(task.id) },
                                    onMoveToTomorrow = { viewModel.moveToTomorrow(task.id) },
                                    onEditReminder = {
                                        viewModel.reminderRepeatFor(task.id) { repeat ->
                                            editingRepeatType = repeat
                                            editingReminderTask = task
                                        }
                                    },
                                    onDelete = { viewModel.deleteTask(task.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Active Tasks Section
            item(key = "tasks_pending") {
                val sectionTitle = when {
                    state.selectedCategory != null -> state.selectedCategory!!
                    state.selectedTab == TaskTab.TODAY -> "Today's Tasks"
                    state.selectedTab == TaskTab.UPCOMING -> "Scheduled Ahead"
                    else -> "Active Tasks"
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GroupedSectionHeader(
                        title = sectionTitle,
                        count = if (state.pendingTasks.isNotEmpty()) "${state.pendingTasks.size}" else null
                    )
                    if (state.pendingTasks.isEmpty()) {
                        TasksEmptyCard(
                            tab = state.selectedTab,
                            hasActiveFilter = state.selectedCategory != null || state.highPriorityOnly,
                            onClearFilters = {
                                viewModel.selectCategory(null)
                                if (state.highPriorityOnly) viewModel.toggleHighPriorityFilter()
                            },
                            onCreateTask = { showCreateSheet = true }
                        )
                    } else {
                        GroupedCard {
                            state.pendingTasks.forEachIndexed { idx, task ->
                                if (idx > 0) GroupedInsetDivider(startIndent = 56.dp)
                                ModernTaskRow(
                                    task = task,
                                    todayEpochDay = state.todayEpochDay,
                                    isOverdue = false,
                                    onToggle = { viewModel.toggleCompleted(task.id, it) },
                                    onMoveToToday = { viewModel.moveToToday(task.id) },
                                    onMoveToTomorrow = { viewModel.moveToTomorrow(task.id) },
                                    onEditReminder = {
                                        viewModel.reminderRepeatFor(task.id) { repeat ->
                                            editingRepeatType = repeat
                                            editingReminderTask = task
                                        }
                                    },
                                    onDelete = { viewModel.deleteTask(task.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 7. Collapsible Completed Section
            if (state.completedTasks.isNotEmpty()) {
                item(key = "tasks_completed") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { completedExpanded = !completedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("tasks_completed_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Completed",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.completedTasks.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (completedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (completedExpanded) "Collapse completed tasks" else "Expand completed tasks",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = completedExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            GroupedCard {
                                state.completedTasks.forEachIndexed { idx, task ->
                                    if (idx > 0) GroupedInsetDivider(startIndent = 56.dp)
                                    ModernTaskRow(
                                        task = task,
                                        todayEpochDay = state.todayEpochDay,
                                        isOverdue = false,
                                        onToggle = { viewModel.toggleCompleted(task.id, it) },
                                        onMoveToToday = { viewModel.moveToToday(task.id) },
                                        onMoveToTomorrow = { viewModel.moveToTomorrow(task.id) },
                                        onEditReminder = {},
                                        onDelete = { viewModel.deleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateTaskBottomSheet(
            todayEpochDay = state.todayEpochDay,
            defaultDueEpochDay = if (state.selectedTab == TaskTab.UPCOMING) state.todayEpochDay + 1 else state.todayEpochDay,
            onDismiss = { showCreateSheet = false },
            onCreate = { title, notes, dueEpochDay, priority, category, repeatRule, reminderTime, reminderRepeat ->
                viewModel.createTask(
                    title = title,
                    notes = notes,
                    dueDateEpochDay = dueEpochDay,
                    priority = priority,
                    category = category,
                    repeatRule = repeatRule,
                    reminderTime = reminderTime,
                    reminderRepeatType = reminderRepeat
                )
                showCreateSheet = false
            }
        )
    }

    editingReminderTask?.let { task ->
        TaskReminderBottomSheet(
            task = task,
            initialRepeatType = editingRepeatType,
            onDismiss = { editingReminderTask = null },
            onSave = { millis, repeatType ->
                viewModel.updateReminder(task.id, millis, repeatType)
                editingReminderTask = null
            }
        )
    }
}

@Composable
private fun TasksTopHeader(
    todayDone: Int,
    todayTotal: Int,
    onBack: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .testTag("tasks_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Tasks",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = DateTimeUtils.formatFullDate(DateTimeUtils.today()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (todayTotal > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "$todayDone/$todayTotal done",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = LifeOSMonoFamily
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun TasksProgressOverviewCard(
    todayDone: Int,
    todayTotal: Int,
    overdueCount: Int,
    upcomingCount: Int,
    fraction: Float
) {
    val animatedProgress by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "tasksProgressBar"
    )
    val semantic = LocalLifeOSSemanticColors.current
    val remaining = (todayTotal - todayDone).coerceAtLeast(0)

    GroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        todayTotal == 0 -> "No tasks planned for today"
                        remaining == 0 -> "All today's tasks complete"
                        remaining == 1 -> "1 task remaining today"
                        else -> "$remaining tasks remaining today"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = LifeOSMonoFamily
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Crisp progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (todayTotal > 0 && remaining == 0) semantic.success
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }

            // 3 compact metric pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    label = "Open",
                    value = "$remaining",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Overdue",
                    value = "$overdueCount",
                    tint = if (overdueCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Upcoming",
                    value = "$upcomingCount",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = LifeOSMonoFamily
            ),
            color = tint
        )
    }
}

@Composable
private fun TasksFilterStrip(
    highPriorityOnly: Boolean,
    onToggleHighPriority: () -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "filter_priority_high") {
            TaskFilterPill(
                label = "High priority",
                selected = highPriorityOnly,
                accentColor = MaterialTheme.colorScheme.error,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = if (highPriorityOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                },
                onClick = onToggleHighPriority
            )
        }

        if (categories.isNotEmpty()) {
            item(key = "filter_all_categories") {
                TaskFilterPill(
                    label = "All",
                    selected = selectedCategory == null,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectCategory(null) }
                )
            }
            items(categories, key = { "cat_$it" }) { cat ->
                TaskFilterPill(
                    label = cat,
                    selected = selectedCategory == cat,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) }
                )
            }
        }
    }
}

@Composable
private fun TaskFilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModernTaskRow(
    task: TaskEntity,
    todayEpochDay: Long,
    isOverdue: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveToToday: () -> Unit,
    onMoveToTomorrow: () -> Unit,
    onEditReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val semantic = LocalLifeOSSemanticColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val priorityRingColor = when (task.priority) {
        TaskPriority.HIGH -> MaterialTheme.colorScheme.error
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primary
        TaskPriority.LOW -> MaterialTheme.colorScheme.outline
    }
    val checkFill by animateColorAsState(
        targetValue = if (task.isCompleted) semantic.success else Color.Transparent,
        animationSpec = tween(160),
        label = "taskCheckFill"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "taskCheckScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle(!task.isCompleted)
            }
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("task_row_${task.id}"),
        verticalAlignment = Alignment.Top
    ) {
        // 48dp accessible checkbox target
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle(!task.isCompleted)
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(23.dp)
                    .scale(checkScale)
                    .clip(CircleShape)
                    .background(checkFill)
                    .then(
                        if (!task.isCompleted) Modifier.border(2.dp, priorityRingColor, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Mark incomplete",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 10.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            task.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Metadata chips
            val dueText = formatTaskDueDate(task.dueDateEpochDay, todayEpochDay)
            val hasMeta = dueText != null ||
                task.reminderEpochMillis != null ||
                (task.repeatRule != null && task.repeatRule != RepeatRule.NONE) ||
                !task.category.isNullOrBlank() ||
                (task.priority == TaskPriority.HIGH && !task.isCompleted)

            if (hasMeta) {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (task.priority == TaskPriority.HIGH && !task.isCompleted) {
                        MetaBadge(
                            text = "High",
                            tint = MaterialTheme.colorScheme.error,
                            bg = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        )
                    }
                    dueText?.let { label ->
                        val tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        val bg = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        MetaBadge(text = label, tint = tint, bg = bg)
                    }
                    task.reminderEpochMillis?.let { millis ->
                        val time = LocalTime.from(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
                        val formatted = DateTimeUtils.formatMinutes(time.hour * 60 + time.minute)
                        Surface(
                            onClick = { if (!task.isCompleted) onEditReminder() },
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = LifeOSMonoFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    task.repeatRule?.takeIf { it != RepeatRule.NONE }?.let { rule ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = repeatRuleLabel(rule),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    task.category?.takeIf { it.isNotBlank() }?.let { cat ->
                        MetaBadge(
                            text = "#$cat",
                            tint = MaterialTheme.colorScheme.secondary,
                            bg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Clean Overflow Action Menu (48dp touch target)
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("task_menu_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Task options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!task.isCompleted) {
                    DropdownMenuItem(
                        text = { Text(if (task.reminderEpochMillis != null) "Edit reminder" else "Add reminder") },
                        leadingIcon = { Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onEditReminder()
                        }
                    )
                    if (isOverdue || (task.dueDateEpochDay != null && task.dueDateEpochDay != todayEpochDay)) {
                        DropdownMenuItem(
                            text = { Text("Move to today") },
                            leadingIcon = { Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onMoveToToday()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Move to tomorrow") },
                        leadingIcon = { Icon(Icons.Filled.Upcoming, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onMoveToTomorrow()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete task", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun TasksEmptyCard(
    tab: TaskTab,
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
    onCreateTask: () -> Unit
) {
    GroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (tab == TaskTab.UPCOMING) Icons.Filled.CalendarToday else Icons.Filled.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = when {
                    hasActiveFilter -> "No tasks match your filter"
                    tab == TaskTab.TODAY -> "Clear schedule today"
                    tab == TaskTab.UPCOMING -> "Nothing scheduled ahead"
                    else -> "No tasks yet"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    hasActiveFilter -> "Try clearing your active filter to see other tasks."
                    tab == TaskTab.UPCOMING -> "Schedule tasks for tomorrow or later to plan your week."
                    else -> "Add a task with an optional reminder to stay effortlessly on track."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Surface(
                onClick = if (hasActiveFilter) onClearFilters else onCreateTask,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = if (hasActiveFilter) "Clear filters" else "Add a task",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private fun formatTaskDueDate(dueEpochDay: Long?, todayEpochDay: Long): String? {
    val epoch = dueEpochDay ?: return null
    return when (epoch) {
        todayEpochDay -> null
        todayEpochDay + 1 -> "Tomorrow"
        todayEpochDay - 1 -> "Yesterday"
        else -> LocalDate.ofEpochDay(epoch)
            .format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }
}

internal fun repeatRuleLabel(rule: RepeatRule): String = when (rule) {
    RepeatRule.NONE -> "No repeat"
    RepeatRule.DAILY -> "Daily"
    RepeatRule.WEEKLY -> "Weekly"
    RepeatRule.MONTHLY -> "Monthly"
    RepeatRule.CUSTOM_DAYS -> "Custom"
}
