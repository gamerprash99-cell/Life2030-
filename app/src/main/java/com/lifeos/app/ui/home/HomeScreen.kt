package com.lifeos.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.domain.usecase.HabitSummaryRow
import com.lifeos.app.domain.usecase.HomeSummary
import com.lifeos.app.domain.usecase.OnThisDayMemory
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.ProfileAvatar
import com.lifeos.app.ui.rituals.RitualProgressRing
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.io.File

/**
 * Clean, minimal native Grouped List Home screen:
 * - Clean greeting header (Search + Profile)
 * - Compact Daily Focus summary ring
 * - Focused 2-card Quick Access strip (Journal & Tasks — the two modules not in the bottom bar)
 * - Private "On This Day" previous-year memory carousel (only shown when real memories exist)
 * - Grouped Overdue alert, Today's Tasks, and Daily Habits sections
 */
@Composable
fun HomeScreen(
    onOpenTasks: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenDiaryEntry: (String) -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: HomeViewModel = viewModel(
        factory = LambdaViewModelFactory {
            HomeViewModel(
                getHomeSummary = locator.getHomeSummaryUseCase,
                getOnThisDayMemory = locator.getOnThisDayMemoryUseCase,
                taskRepository = locator.taskRepository,
                habitRepository = locator.habitRepository
            )
        }
    )
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val onThisDayMemories by viewModel.onThisDayMemories.collectAsStateWithLifecycle()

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

        // 2. Compact Daily Focus Card
        item(key = "home_focus_card") {
            GroupedFocusCard(summary = summary)
        }

        // 3. Focused Quick Access Row (Journal & Tasks)
        item(key = "home_quick_grid") {
            val openTaskCount = summary?.let { it.tasksTotalToday - it.tasksCompletedToday } ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickAccessCard(
                    icon = Icons.Filled.Book,
                    title = "Journal",
                    subtitle = "Write & reflect",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenDiary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_diary")
                )
                QuickAccessCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Tasks",
                    subtitle = if (openTaskCount > 0) "$openTaskCount open today" else "Plan your day",
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenTasks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_tasks")
                )
            }
        }

        // 4. Private "On This Day" Memory Carousel (only shown when previous-year entries exist in Room)
        if (onThisDayMemories.isNotEmpty()) {
            item(key = "home_on_this_day") {
                OnThisDayCarouselSection(
                    memories = onThisDayMemories,
                    onOpenEntry = onOpenDiaryEntry,
                    onOpenDiary = onOpenDiary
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
                                .defaultMinSize(minHeight = 48.dp)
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

            // 5. Grouped Today's Tasks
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
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clickable(onClick = onOpenTasks)
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No tasks due today — tap Add to plan your day.",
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

            // 6. Grouped Today's Habits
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
                                    .defaultMinSize(minHeight = 52.dp)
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
                        "Tap Tasks or Habits to plan your day."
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
private fun QuickAccessCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GroupedCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OnThisDayCarouselSection(
    memories: List<OnThisDayMemory>,
    onOpenEntry: (String) -> Unit,
    onOpenDiary: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { memories.size })

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(
            title = "On This Day",
            count = if (memories.size > 1) "${pagerState.currentPage + 1}/${memories.size}" else null,
            actionLabel = "Journal",
            onAction = onOpenDiary
        )

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(end = if (memories.size > 1) 18.dp else 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_on_this_day_carousel")
        ) { page ->
            val memory = memories[page]
            OnThisDayMemoryCard(
                memory = memory,
                onClick = { onOpenEntry(memory.entryId) }
            )
        }

        if (memories.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .testTag("home_on_this_day_indicators"),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(memories.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 20.dp else 6.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
                        label = "onThisDayDotWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = tween(180),
                        label = "onThisDayDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnThisDayMemoryCard(
    memory: OnThisDayMemory,
    onClick: () -> Unit
) {
    val mood = remember(memory.moodKey) { DiaryMoods.fromStored(memory.moodKey) }
    val photoFile = remember(memory.photoPath) {
        memory.photoPath?.let { path -> File(path).takeIf(File::exists) }
    }
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        )
    )

    GroupedCard(
        modifier = Modifier.testTag("home_on_this_day_card_${memory.entryId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = memory.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1
                    )
                }

                Text(
                    text = memory.dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                mood?.let { m ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${m.emoji} ${m.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = memory.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (memory.excerpt.isNotBlank()) {
                        Text(
                            text = memory.excerpt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (photoFile != null) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = "Photo from ${memory.dateLabel}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    )
                }
            }

            GroupedInsetDivider(startIndent = 16.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    memory.tags.take(2).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = "Read memory",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open diary entry",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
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
