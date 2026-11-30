package com.lifeos.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.rememberReminderPermissionHost
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId

/**
 * 60-Second Evening Wind-Down Daily Ritual:
 * Step 1: Close out or roll over today's unfinished tasks to tomorrow.
 * Step 2: Capture a 1-sentence reflection (with mood + AI hashtag suggestions) straight to Diary.
 * Step 3: Set tomorrow's first priority reminder with an exact alarm notification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EveningWindDownScreen(
    onClose: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val scope = rememberCoroutineScope()
    val today = remember { DateTimeUtils.today() }
    val todayEpoch = today.toEpochDay()
    val tomorrow = remember { today.plusDays(1) }

    val tasksToday by locator.taskRepository.observeForDay(todayEpoch).collectAsState(initial = emptyList())
    val unfinished = remember(tasksToday) { tasksToday.filter { !it.isCompleted } }

    var step by rememberSaveable { mutableIntStateOf(0) }
    var reflectionText by rememberSaveable { mutableStateOf("") }
    var selectedMoodKey by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loadingTags by remember { mutableStateOf(false) }

    var tomorrowTaskTitle by rememberSaveable { mutableStateOf("") }
    var tomorrowReminderHour by rememberSaveable { mutableIntStateOf(9) }
    var tomorrowReminderMinute by rememberSaveable { mutableIntStateOf(0) }
    var armTomorrowAlarm by rememberSaveable { mutableStateOf(true) }
    var finished by remember { mutableStateOf(false) }

    val reminderPermissionHost = rememberReminderPermissionHost()
    val semantic = LocalLifeOSSemanticColors.current

    fun commitWindDown() {
        scope.launch {
            val nowMins = LocalTime.now().let { it.hour * 60 + it.minute }
            if (reflectionText.isNotBlank()) {
                val tags = selectedTags.toList().ifEmpty {
                    OfflineSmartCommandParser.suggestDiaryHashtags(reflectionText, selectedMoodKey)
                }
                locator.diaryRepository.createEntry(
                    title = "Evening wind-down",
                    content = reflectionText.trim(),
                    mood = selectedMoodKey,
                    tags = tags,
                    dateEpochDay = todayEpoch,
                    timeMinutes = nowMins
                )
            }
            if (tomorrowTaskTitle.isNotBlank()) {
                val time = LocalTime.of(tomorrowReminderHour, tomorrowReminderMinute)
                val alarmMillis = if (armTomorrowAlarm) {
                    tomorrow.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                } else {
                    null
                }
                locator.taskRepository.createTask(
                    title = tomorrowTaskTitle.trim(),
                    description = "First priority from Evening Wind-Down",
                    dueDateEpochDay = tomorrow.toEpochDay(),
                    dueTimeMinutes = if (armTomorrowAlarm) tomorrowReminderHour * 60 + tomorrowReminderMinute else null,
                    priority = TaskPriority.HIGH,
                    category = "Focus",
                    reminderEpochMillis = alarmMillis,
                    reminderRepeatType = ReminderRepeatType.ONCE,
                    repeatRule = RepeatRule.NONE
                )
            }
            finished = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("wind_down_screen")
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Evening Wind-Down",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (finished) "All wrapped up" else "Step ${step + 1} of 3 · 60-second daily close",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wind_down_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close wind-down",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Subtle 3-segment progress bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (finished || idx <= step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (finished) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(semantic.success.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = semantic.success,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Day closed peacefully",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Your reflection and tomorrow's focus are saved locally. Rest well.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("wind_down_done_button")
                ) {
                    Text("Back to Home")
                }
            }
        } else {
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "windDownStep"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                text = "Clear today's loose ends",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Check off what you finished or carry unfinished tasks cleanly into tomorrow.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (unfinished.isEmpty()) {
                                GroupedCard {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = semantic.success,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "All tasks cleared for today",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Nothing left hanging — move on to your 1-sentence reflection.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                GroupedSectionHeader(
                                    title = "Unfinished today",
                                    count = "${unfinished.size}"
                                )
                                GroupedCard {
                                    unfinished.forEachIndexed { index, task ->
                                        if (index > 0) GroupedInsetDivider(startIndent = 16.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                onClick = { scope.launch { locator.taskRepository.setCompleted(task.id, true) } },
                                                shape = RoundedCornerShape(8.dp),
                                                color = semantic.success.copy(alpha = 0.14f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Mark done",
                                                    tint = semantic.success,
                                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = { scope.launch { locator.taskRepository.keepForTomorrow(task.id, todayEpoch) } },
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "Tomorrow",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "One honest line for your diary",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "What's one moment, win, or feeling worth remembering from today?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiaryMoods.OPTIONS.take(6).forEach { mood ->
                                    val isSelected = selectedMoodKey == mood.key
                                    Surface(
                                        onClick = { selectedMoodKey = if (isSelected) null else mood.key },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = "${mood.emoji} ${mood.label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = reflectionText,
                                onValueChange = { reflectionText = it },
                                label = { Text("Today's reflection (optional)") },
                                placeholder = { Text("Write a sentence or two…") },
                                minLines = 4,
                                maxLines = 6,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wind_down_reflection_input")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        if (!loadingTags && reflectionText.isNotBlank()) {
                                            loadingTags = true
                                            scope.launch {
                                                val result = locator.hybridAiCompanionService.analyzeDiaryDraft(
                                                    title = "Evening wind-down",
                                                    body = reflectionText,
                                                    moodKey = selectedMoodKey
                                                )
                                                suggestedTags = result.hashtags
                                                selectedTags = result.hashtags.take(3).toSet()
                                                loadingTags = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (loadingTags) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = "Suggest #hashtags",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            if (suggestedTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    suggestedTags.forEach { tag ->
                                        val active = tag in selectedTags
                                        Surface(
                                            onClick = {
                                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = "Set tomorrow's first priority",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Wake up knowing the one thing that matters first. We'll arm an exact reminder notification if you want.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = tomorrowTaskTitle,
                                onValueChange = { tomorrowTaskTitle = it },
                                label = { Text("Tomorrow's #1 task (optional)") },
                                placeholder = { Text("e.g., Finish proposal draft") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wind_down_tomorrow_input")
                            )

                            GroupedSectionHeader(title = "Morning reminder")
                            GroupedCard {
                                val presets = listOf(
                                    Triple("8:00 AM", 8, 0),
                                    Triple("9:00 AM", 9, 0),
                                    Triple("10:00 AM", 10, 0)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    presets.forEach { (label, hr, min) ->
                                        val active = armTomorrowAlarm && tomorrowReminderHour == hr && tomorrowReminderMinute == min
                                        Surface(
                                            onClick = {
                                                armTomorrowAlarm = true
                                                tomorrowReminderHour = hr
                                                tomorrowReminderMinute = min
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Alarm,
                                                    contentDescription = null,
                                                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.size(4.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                                GroupedInsetDivider(startIndent = 16.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { armTomorrowAlarm = !armTomorrowAlarm }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (armTomorrowAlarm) "Exact notification armed" else "No alarm notification",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (armTomorrowAlarm) "Turn off" else "Turn on",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Stepper Footer
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 0) {
                            TextButton(
                                onClick = { step -= 1 },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Back")
                            }
                        } else {
                            Spacer(Modifier.weight(0.4f))
                        }
                        Button(
                            onClick = {
                                if (step < 2) {
                                    step += 1
                                } else {
                                    if (tomorrowTaskTitle.isNotBlank() && armTomorrowAlarm) {
                                        reminderPermissionHost.runProtectedOrContinue { commitWindDown() }
                                    } else {
                                        commitWindDown()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wind_down_next_button")
                        ) {
                            Text(if (step < 2) "Continue" else "Finish Wind-Down")
                        }
                    }
                }
            }
        }
    }
}
