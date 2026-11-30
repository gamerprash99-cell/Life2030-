package com.lifeos.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.CurrencyFormatter
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.domain.usecase.HabitSummaryRow
import com.lifeos.app.domain.usecase.HomeSummary
import com.lifeos.app.domain.usecase.OnThisDayMemory
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.ProfileAvatar
import com.lifeos.app.ui.components.rememberReminderPermissionHost
import com.lifeos.app.ui.rituals.RitualProgressRing
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Crisp native iOS-style Grouped List Home screen:
 * - Clean greeting header (no weather clutter, no lock icon, no ALL-CAPS eyebrows)
 * - Smart Natural-Language Task & Reminder Bar (instant offline parsing + AI Companion routing)
 * - Balanced 4-tile Quick Launch strip (Journal, Tasks, AI Friend, Voice AI)
 * - Private "On This Day" Memory Flashback card (when past entries exist)
 * - Single grouped Today's Focus, Tasks, and Habits containers with hairline inset dividers
 * - 60-Second Evening Wind-Down daily ritual launcher
 */
@Composable
fun HomeScreen(
    onOpenTasks: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenDiaryEntry: (String) -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTranscribe: () -> Unit = {},
    onOpenAiCompanion: (String?) -> Unit = {},
    onOpenWindDown: () -> Unit = {}
) {
    val locator = LocalServiceLocator.current
    val viewModel: HomeViewModel = viewModel(
        factory = LambdaViewModelFactory {
            HomeViewModel(
                getHomeSummary = locator.getHomeSummaryUseCase,
                getOnThisDayMemory = locator.getOnThisDayMemoryUseCase,
                taskRepository = locator.taskRepository,
                habitRepository = locator.habitRepository,
                expenseRepository = locator.expenseRepository
            )
        }
    )
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val memory by viewModel.onThisDayMemory.collectAsStateWithLifecycle()
    val quickStatus by viewModel.quickStatus.collectAsStateWithLifecycle()
    val reminderPermissionHost = rememberReminderPermissionHost()

    var commandText by rememberSaveable { mutableStateOf("") }
    val previewCommand = remember(commandText) {
        if (commandText.trim().length >= 3) OfflineSmartCommandParser.parse(commandText) else null
    }

    LaunchedEffect(quickStatus) {
        if (quickStatus != null) {
            delay(3500)
            viewModel.dismissQuickStatus()
        }
    }

    fun submitCommand() {
        val raw = commandText.trim()
        if (raw.isBlank()) return
        val parsed = OfflineSmartCommandParser.parse(raw)
        when (parsed) {
            is SmartCommand.AskCompanion -> {
                commandText = ""
                onOpenAiCompanion(parsed.prompt)
            }
            is SmartCommand.CreateTask -> {
                val run = {
                    viewModel.executeSmartCommand(raw)
                    commandText = ""
                }
                if (parsed.reminderEpochMillis != null) {
                    reminderPermissionHost.runProtectedOrContinue(run)
                } else {
                    run()
                }
            }
            is SmartCommand.LogExpense -> {
                viewModel.executeSmartCommand(raw)
                commandText = ""
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Native Header
        item(key = "home_header") {
            NativeHomeHeader(
                summary = summary,
                onOpenSearch = onOpenSearch,
                onOpenProfile = onOpenProfile
            )
        }

        // 2. Smart Natural-Language Command & Reminder Bar
        item(key = "home_smart_bar") {
            SmartCommandBar(
                value = commandText,
                onValueChange = { commandText = it },
                preview = previewCommand,
                statusToast = quickStatus,
                onSubmit = ::submitCommand
            )
        }

        // 3. Compact Daily Focus Card (single ring — no duplicate progress bar)
        item(key = "home_focus_card") {
            GroupedFocusCard(summary = summary)
        }

        // 4. Balanced 4-item Quick Launch Row
        item(key = "home_quick_grid") {
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickLaunchTile(
                        icon = Icons.Filled.Book,
                        label = "Journal",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenDiary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_diary")
                    )
                    QuickLaunchTile(
                        icon = Icons.Outlined.CheckCircle,
                        label = "Tasks",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenTasks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_tasks")
                    )
                    QuickLaunchTile(
                        icon = Icons.Filled.AutoAwesome,
                        label = "AI Friend",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenAiCompanion(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_ai")
                    )
                    QuickLaunchTile(
                        icon = Icons.Filled.Mic,
                        label = "Voice AI",
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenTranscribe,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_transcribe_button")
                    )
                }
            }
        }

        // 5. Private "On This Day" Memory Flashback (only shown when past entries exist)
        memory?.let { mem ->
            item(key = "home_on_this_day") {
                OnThisDayCard(
                    memory = mem,
                    onClick = { onOpenDiaryEntry(mem.entryId) }
                )
            }
        }

        summary?.let { s ->
            // Overdue quiet grouped alert
            if (s.overdueTaskCount > 0) {
                item(key = "home_overdue") {
                    val warning = LocalLifeOSSemanticColors.current.warning
                    GroupedCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenTasks)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${s.overdueTaskCount} overdue ${if (s.overdueTaskCount == 1) "task" else "tasks"} waiting",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Review",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 6. Grouped Today's Tasks
            item(key = "home_tasks_section") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GroupedSectionHeader(
                        title = "Today's Tasks",
                        count = if (s.tasksTotalToday > 0) "${s.tasksCompletedToday}/${s.tasksTotalToday}" else null,
                        actionLabel = if (s.tasksToday.isEmpty()) "Add" else "See all",
                        onAction = onOpenTasks
                    )
                    GroupedCard {
                        if (s.tasksToday.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenTasks)
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No tasks due today — type one above or tap Add.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val visibleTasks = s.tasksToday.take(5)
                            visibleTasks.forEachIndexed { idx, task ->
                                if (idx > 0) GroupedInsetDivider(startIndent = 52.dp)
                                GroupedTaskRow(
                                    task = task,
                                    onToggle = { viewModel.toggleTask(task.id, !task.isCompleted) }
                                )
                            }
                        }
                    }
                }
            }

            // 7. Grouped Today's Habits
            item(key = "home_habits_section") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GroupedSectionHeader(
                        title = "Daily Habits",
                        count = if (s.habitsToday.isNotEmpty()) "${s.habitsToday.count { it.isDone }}/${s.habitsToday.size}" else null,
                        actionLabel = if (s.habitsToday.isEmpty()) "Start" else "See all",
                        onAction = onOpenHabits
                    )
                    GroupedCard {
                        if (s.habitsToday.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenHabits)
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No habits yet — tap Start to build a daily ritual.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val visibleHabits = s.habitsToday.take(5)
                            visibleHabits.forEachIndexed { idx, row ->
                                if (idx > 0) GroupedInsetDivider(startIndent = 52.dp)
                                GroupedHabitRow(
                                    row = row,
                                    onToggle = {
                                        if (row.habit.trackingMode == HabitTrackingMode.CHECKLIST) {
                                            onOpenHabits()
                                        } else {
                                            viewModel.toggleHabit(row.habit.id, row.isDone, row.goalCount)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. 60-Second Evening Wind-Down Launcher
        item(key = "home_wind_down") {
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenWindDown)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("home_wind_down_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Evening Wind-Down",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "60-second close · rollover tasks, reflect & set tomorrow",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NativeHomeHeader(
    summary: HomeSummary?,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = summary?.greeting ?: "Hello",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summary?.dateLabel?.takeIf { it.isNotBlank() } ?: DateTimeUtils.formatFullDate(DateTimeUtils.today()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onOpenSearch,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .testTag("home_search_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        ProfileAvatar(
            size = 44.dp,
            onClick = onOpenProfile,
            modifier = Modifier.testTag("home_profile_avatar")
        )
    }
}

@Composable
private fun SmartCommandBar(
    value: String,
    onValueChange: (String) -> Unit,
    preview: SmartCommand?,
    statusToast: String?,
    onSubmit: () -> Unit
) {
    val semantic = LocalLifeOSSemanticColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Remind me tomorrow 7pm, log ₹250, or ask AI…",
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
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_smart_command_input")
                        )
                    }
                    if (value.isNotBlank()) {
                        IconButton(
                            onClick = onSubmit,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("home_smart_command_submit")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Run command",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Live instant preview chip as the user types
                AnimatedVisibility(visible = preview != null) {
                    preview?.let { cmd ->
                        val previewText = when (cmd) {
                            is SmartCommand.CreateTask -> {
                                val today = LocalDate.now().toEpochDay()
                                val dayStr = when (cmd.dueDateEpochDay) {
                                    today -> "Today"
                                    today + 1 -> "Tomorrow"
                                    else -> LocalDate.ofEpochDay(cmd.dueDateEpochDay)
                                        .format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
                                }
                                val timeStr = cmd.dueTimeMinutes?.let { " · Alarm ${DateTimeUtils.formatMinutes(it)}" }.orEmpty()
                                "Task: ${cmd.title} ($dayStr$timeStr)"
                            }
                            is SmartCommand.LogExpense ->
                                "Expense: ${CurrencyFormatter.format(cmd.amount)} · ${cmd.category}"
                            is SmartCommand.AskCompanion ->
                                "Ask LifeOS Companion →"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                .clickable(onClick = onSubmit)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (cmd is SmartCommand.CreateTask && cmd.reminderEpochMillis != null) {
                                    Icons.Filled.Alarm
                                } else {
                                    Icons.Filled.AutoAwesome
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = statusToast != null) {
            statusToast?.let { toast ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.success.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = semantic.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = toast,
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupedFocusCard(summary: HomeSummary?) {
    val percent = summary?.dailyUpdatePercent ?: 0
    val done = (summary?.tasksCompletedToday ?: 0) + (summary?.habitsToday?.count { it.isDone } ?: 0)
    val total = (summary?.tasksTotalToday ?: 0) + (summary?.habitsToday?.size ?: 0)

    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (total == 0) "Open slate today" else "$done of $total completed",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (total == 0) {
                        "Type a reminder above or tap Tasks to plan your day."
                    } else {
                        "Combined progress across today's tasks and habits."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            RitualProgressRing(
                percent = percent,
                size = 58.dp,
                strokeWidth = 5.5.dp
            )
        }
    }
}

@Composable
private fun QuickLaunchTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OnThisDayCard(
    memory: OnThisDayMemory,
    onClick: () -> Unit
) {
    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("home_on_this_day_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "On This Day · ${memory.badgeLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = memory.dateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = memory.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (memory.excerpt.isNotBlank()) {
                    Text(
                        text = memory.excerpt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GroupedTaskRow(task: TaskEntity, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val success = LocalLifeOSSemanticColors.current.success
    val checkBg by animateColorAsState(
        if (task.isCompleted) success else Color.Transparent,
        tween(160),
        label = "homeTaskBg"
    )
    val scale by animateFloatAsState(
        if (task.isCompleted) 1.05f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "homeTaskScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(checkBg)
                .then(
                    if (!task.isCompleted) Modifier.border(1.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (task.isCompleted) {
                Icon(Icons.Filled.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            task.dueTimeMinutes?.let { mins ->
                Text(
                    text = DateTimeUtils.formatMinutes(mins),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (task.priority.name == "HIGH" && !task.isCompleted) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "High",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun GroupedHabitRow(row: HabitSummaryRow, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val accent = if (row.habit.colorArgb != 0L) Color(row.habit.colorArgb) else MaterialTheme.colorScheme.primary
    val checkBg by animateColorAsState(
        if (row.isDone) accent else Color.Transparent,
        tween(160),
        label = "homeHabitBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(row.habit.icon, style = MaterialTheme.typography.titleMedium)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = row.habit.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (row.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (row.currentStreak > 0) {
                    "${row.currentStreak}-${row.streakUnit} streak · ${row.progressCount}/${row.goalCount}"
                } else {
                    "${row.progressCount}/${row.goalCount} today"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(checkBg)
                .then(
                    if (!row.isDone) Modifier.border(1.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (row.isDone) {
                Icon(Icons.Filled.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}
