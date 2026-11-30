package com.lifeos.app.ui.ai

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.ai.CompanionTurn
import com.lifeos.app.core.ai.HybridAiCompanionService
import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.CurrencyFormatter
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.repository.CaptureRepository
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.data.repository.ExpenseRepository
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.ui.components.rememberReminderPermissionHost
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AiAction(val label: String) {
    LIFE("Open Life"),
    DIARY("Open Diary"),
    TASKS("Open Tasks"),
    HABITS("Open Habits"),
    EXPENSES("Open Spending"),
    SEARCH("Search everything")
}

data class AiMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val action: AiAction? = null,
    val command: SmartCommand? = null,
    val commandApplied: Boolean = false,
    val suggestedHashtags: List<String> = emptyList(),
    val diarySaved: Boolean = false,
    val isOffline: Boolean = false
)

data class AiUiState(
    val messages: List<AiMessage> = emptyList(),
    val thinking: Boolean = false,
    val isOfflineMode: Boolean = false
)

/**
 * ViewModel powering the Hybrid Gemini 3.8 Flash + Offline Fallback Companion.
 * Streams natural human-like conversation, extracts actionable tasks/reminders/expenses,
 * suggests diary #hashtags, and writes confirmed actions directly to local repositories.
 */
class AiAssistantViewModel(
    private val companionService: HybridAiCompanionService,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val expenseRepository: ExpenseRepository,
    private val diaryRepository: DiaryRepository,
    private val captureRepository: CaptureRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        AiUiState(
            messages = listOf(
                AiMessage(
                    id = 0,
                    fromUser = false,
                    text = "Hey! I'm your LifeOS companion. Talk to me like a friend — I can help you reflect for your diary, suggest #hashtags, or set tasks and exact alarm reminders like \"Remind me to call Mom tomorrow 7pm\"."
                )
            )
        )
    )
    val state: StateFlow<AiUiState> = _state.asStateFlow()

    private var nextId = 1L

    fun ask(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return

        val historyBefore = _state.value.messages
            .drop(1)
            .map { CompanionTurn(fromUser = it.fromUser, text = it.text) }

        val userMessage = AiMessage(id = nextId++, fromUser = true, text = q)
        val replyId = nextId++

        _state.update {
            it.copy(
                messages = it.messages + userMessage + AiMessage(id = replyId, fromUser = false, text = ""),
                thinking = true
            )
        }

        viewModelScope.launch {
            val contextSummary = buildLocalSnapshot()
            companionService.streamReply(
                history = historyBefore,
                userMessage = q,
                localContextSummary = contextSummary
            ).collect { chunk ->
                val action = when (chunk.detectedCommand) {
                    is SmartCommand.CreateTask -> AiAction.TASKS
                    is SmartCommand.LogExpense -> AiAction.EXPENSES
                    else -> inferAction(q)
                }
                _state.update { current ->
                    val updated = current.messages.map { msg ->
                        if (msg.id == replyId) {
                            msg.copy(
                                text = chunk.accumulatedText,
                                action = action,
                                command = chunk.detectedCommand,
                                suggestedHashtags = chunk.suggestedHashtags,
                                isOffline = chunk.isOfflineFallback
                            )
                        } else {
                            msg
                        }
                    }
                    current.copy(
                        messages = updated,
                        thinking = !chunk.isFinished,
                        isOfflineMode = chunk.isOfflineFallback
                    )
                }
            }
        }
    }

    fun applyCommand(messageId: Long, command: SmartCommand) {
        viewModelScope.launch {
            when (command) {
                is SmartCommand.CreateTask -> {
                    taskRepository.createTask(
                        title = command.title,
                        description = null,
                        dueDateEpochDay = command.dueDateEpochDay,
                        dueTimeMinutes = command.dueTimeMinutes,
                        priority = command.priority,
                        category = command.category,
                        reminderEpochMillis = command.reminderEpochMillis,
                        reminderRepeatType = command.reminderRepeatType,
                        repeatRule = command.repeatRule
                    )
                }
                is SmartCommand.LogExpense -> {
                    val now = DateTimeUtils.today()
                    val mins = LocalTime.now().let { it.hour * 60 + it.minute }
                    expenseRepository.addExpense(
                        amount = command.amount,
                        category = command.category,
                        dateEpochDay = now.toEpochDay(),
                        timeMinutes = mins,
                        merchant = command.merchant
                    )
                }
                is SmartCommand.AskCompanion -> return@launch
            }
            _state.update { current ->
                current.copy(
                    messages = current.messages.map { msg ->
                        if (msg.id == messageId) msg.copy(commandApplied = true) else msg
                    }
                )
            }
        }
    }

    fun saveMessageToDiary(messageId: Long, contentText: String, tags: List<String>) {
        viewModelScope.launch {
            val today = DateTimeUtils.today()
            val mins = LocalTime.now().let { it.hour * 60 + it.minute }
            val resolvedTags = tags.ifEmpty { OfflineSmartCommandParser.suggestDiaryHashtags(contentText) }
            diaryRepository.createEntry(
                title = "Companion reflection",
                content = contentText,
                mood = null,
                tags = resolvedTags,
                dateEpochDay = today.toEpochDay(),
                timeMinutes = mins
            )
            _state.update { current ->
                current.copy(
                    messages = current.messages.map { msg ->
                        if (msg.id == messageId) msg.copy(diarySaved = true) else msg
                    }
                )
            }
        }
    }

    private suspend fun buildLocalSnapshot(): String {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val monthStart = today.withDayOfMonth(1).toEpochDay()
        val tasksToday = runCatching { taskRepository.observeForDay(todayEpoch).first() }.getOrDefault(emptyList())
        val pendingTasks = tasksToday.count { !it.isCompleted }
        val completedTasks = tasksToday.count { it.isCompleted }
        val expenses = runCatching { expenseRepository.observeInRange(monthStart, todayEpoch).first() }.getOrDefault(emptyList())
        val totalSpend = expenses.sumOf { it.amount }
        val habitsCount = runCatching { habitRepository.observeAll().first().size }.getOrDefault(0)
        val diaryThisWeek = runCatching {
            diaryRepository.getAllInRange(today.minusDays(6).toEpochDay(), todayEpoch).size
        }.getOrDefault(0)
        val capturesCount = runCatching {
            val startMillis = today.withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val endMillis = today.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            captureRepository.getAllInRange(startMillis, endMillis).size
        }.getOrDefault(0)

        return "Today: $completedTasks/${pendingTasks + completedTasks} tasks done, $habitsCount habits tracked, " +
            "${CurrencyFormatter.format(totalSpend)} spent this month, $diaryThisWeek diary entries in last 7 days, $capturesCount captures this month."
    }

    private fun inferAction(question: String): AiAction? {
        val lower = question.lowercase(Locale.getDefault())
        return when {
            listOf("diary", "journal", "write", "feel", "mood", "hashtag").any { it in lower } -> AiAction.DIARY
            listOf("task", "remind", "todo", "alarm").any { it in lower } -> AiAction.TASKS
            listOf("spend", "expense", "money", "budget").any { it in lower } -> AiAction.EXPENSES
            listOf("habit", "streak", "routine").any { it in lower } -> AiAction.HABITS
            else -> null
        }
    }
}

@Composable
fun AiAssistantScreen(
    onBack: () -> Unit,
    onAction: (AiAction) -> Unit,
    initialPrompt: String? = null
) {
    val locator = LocalServiceLocator.current
    val viewModel: AiAssistantViewModel = viewModel(
        factory = LambdaViewModelFactory {
            AiAssistantViewModel(
                companionService = locator.hybridAiCompanionService,
                taskRepository = locator.taskRepository,
                habitRepository = locator.habitRepository,
                expenseRepository = locator.expenseRepository,
                diaryRepository = locator.diaryRepository,
                captureRepository = locator.captureRepository
            )
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    var consumedInitial by rememberSaveable { mutableStateOf(false) }
    val reminderPermissionHost = rememberReminderPermissionHost()

    LaunchedEffect(initialPrompt) {
        if (!consumedInitial && !initialPrompt.isNullOrBlank()) {
            consumedInitial = true
            viewModel.ask(initialPrompt)
        }
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val starters = remember {
        listOf(
            "Remind me to call Mom tomorrow 7pm",
            "Help me write today's diary",
            "Suggest #hashtags for a calm evening",
            "Spent 250 on coffee"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("ai_companion_screen")
    ) {
        // Crisp Native Top Bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LifeOS Companion",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.isOfflineMode) "Offline local mode" else "Gemini AI · Offline ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.isOfflineMode) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isOfflineMode) Icons.Filled.CloudOff else Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (state.isOfflineMode) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (state.isOfflineMode) "Offline" else "Hybrid AI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.isOfflineMode) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Conversation Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages, key = { it.id }) { message ->
                val previousUserText = remember(state.messages, message.id) {
                    val idx = state.messages.indexOfFirst { it.id == message.id }
                    if (idx > 0 && state.messages[idx - 1].fromUser) state.messages[idx - 1].text else message.text
                }
                CompanionMessageBubble(
                    message = message,
                    onAction = onAction,
                    onApplyCommand = { cmd ->
                        val commit = { viewModel.applyCommand(message.id, cmd) }
                        if (cmd is SmartCommand.CreateTask && cmd.reminderEpochMillis != null) {
                            reminderPermissionHost.runProtectedOrContinue(commit)
                        } else {
                            commit()
                        }
                    },
                    onSaveToDiary = {
                        viewModel.saveMessageToDiary(message.id, previousUserText, message.suggestedHashtags)
                    }
                )
            }
            if (state.thinking && state.messages.lastOrNull()?.text.isNullOrBlank()) {
                item(key = "thinking") {
                    Text(
                        text = "Thinking…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Quick Starter Prompts (shown when chat is fresh)
        if (state.messages.size <= 2) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                items(starters) { starter ->
                    Surface(
                        onClick = { viewModel.ask(starter) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("ai_starter_chip")
                    ) {
                        Text(
                            text = starter,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Native Docked Composer Bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    text = "Talk, ask for #hashtags, or set a reminder…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (input.isNotBlank() && !state.thinking) {
                                            viewModel.ask(input)
                                            input = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_question_input")
                            )
                        }
                    }

                    val canSend = input.isNotBlank() && !state.thinking
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable(enabled = canSend) {
                                viewModel.ask(input)
                                input = ""
                            }
                            .testTag("ai_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanionMessageBubble(
    message: AiMessage,
    onAction: (AiAction) -> Unit,
    onApplyCommand: (SmartCommand) -> Unit,
    onSaveToDiary: () -> Unit
) {
    if (!message.fromUser && message.text.isBlank()) return

    val isUser = message.fromUser
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 18.dp
    )
    val semantic = LocalLifeOSSemanticColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = shape,
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )

                // Hashtag chips + one-tap Save to Diary when reflecting
                if (!isUser && message.suggestedHashtags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        message.suggestedHashtags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { if (!message.diarySaved) onSaveToDiary() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (message.diarySaved) semantic.success.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (message.diarySaved) Icons.Filled.Check else Icons.Filled.Book,
                                    contentDescription = null,
                                    tint = if (message.diarySaved) semantic.success else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (message.diarySaved) "Saved to Diary" else "Save note to Diary",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (message.diarySaved) semantic.success else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Inline Action Card for Task/Reminder or Expense
                message.command?.let { cmd ->
                    CommandConfirmationCard(
                        command = cmd,
                        applied = message.commandApplied,
                        onApply = { onApplyCommand(cmd) }
                    )
                }

                // Quiet deep-link chip if relevant
                if (!isUser && message.action != null && message.command == null) {
                    Text(
                        text = "${message.action.label} →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onAction(message.action) }
                            .padding(vertical = 2.dp)
                            .testTag("ai_action_${message.action.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandConfirmationCard(
    command: SmartCommand,
    applied: Boolean,
    onApply: () -> Unit
) {
    val semantic = LocalLifeOSSemanticColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (command) {
                is SmartCommand.CreateTask -> {
                    val dateLabel = remember(command.dueDateEpochDay) {
                        val today = LocalDate.now().toEpochDay()
                        when (command.dueDateEpochDay) {
                            today -> "Today"
                            today + 1 -> "Tomorrow"
                            else -> LocalDate.ofEpochDay(command.dueDateEpochDay)
                                .format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
                        }
                    }
                    val timeLabel = command.dueTimeMinutes?.let { DateTimeUtils.formatMinutes(it) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = command.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(dateLabel)
                                    if (timeLabel != null) append(" · Alarm at $timeLabel")
                                    if (command.category != null) append(" · ${command.category}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is SmartCommand.LogExpense -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${CurrencyFormatter.format(command.amount)} · ${command.category}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            command.merchant?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is SmartCommand.AskCompanion -> Unit
            }

            Button(
                onClick = onApply,
                enabled = !applied,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (applied) semantic.success else MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = semantic.success.copy(alpha = 0.16f),
                    disabledContentColor = semantic.success
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_apply_command_button")
            ) {
                if (applied) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Saved & scheduled")
                } else {
                    Text(
                        when (command) {
                            is SmartCommand.CreateTask -> if (command.reminderEpochMillis != null) "Save task & set notification" else "Add to Tasks"
                            is SmartCommand.LogExpense -> "Log expense"
                            is SmartCommand.AskCompanion -> "Confirm"
                        }
                    )
                }
            }
        }
    }
}
