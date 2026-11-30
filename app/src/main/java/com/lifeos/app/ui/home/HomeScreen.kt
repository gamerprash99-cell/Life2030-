package com.lifeos.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.R
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.TaskEntity
import com.lifeos.app.domain.model.TimelineItem
import com.lifeos.app.domain.usecase.HabitSummaryRow
import com.lifeos.app.domain.usecase.HomeSummary
import com.lifeos.app.ui.components.LifeOSBanner
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.components.LifeOSTimelineItem
import com.lifeos.app.ui.components.LifeOSWeeklyRhythm
import com.lifeos.app.ui.components.ProfileAvatar
import com.lifeos.app.ui.components.liquidGlass
import com.lifeos.app.ui.components.prismBrush
import com.lifeos.app.ui.theme.LifeOSElevation
import com.lifeos.app.ui.theme.LifeOSGoldBright
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenTasks: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSnap: () -> Unit,
    onOpenTimelineItem: (TimelineItem) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenTranscribe: () -> Unit = {}
) {
    val locator = LocalServiceLocator.current
    val viewModel: HomeViewModel = viewModel(
        factory = LambdaViewModelFactory {
            HomeViewModel(locator.getHomeSummaryUseCase, locator.taskRepository, locator.habitRepository)
        }
    )
    val summary by viewModel.summary.collectAsStateWithLifecycle()

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = LifeOSSpacing.screenPadding,
            end = LifeOSSpacing.screenPadding,
            top = LifeOSSpacing.md,
            bottom = 140.dp
        ),
        verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sectionSpacing)
    ) {
        item { HomeHeader(summary, onOpenTranscribe, onOpenSearch, onOpenProfile) }

        item { DailyUpdateHero(summary) }

        item {
            QuickActionRow(
                onOpenTasks = onOpenTasks,
                onOpenHabits = onOpenHabits,
                onOpenExpenses = onOpenExpenses,
                onOpenDiary = onOpenDiary
            )
        }

        summary?.let { s ->
            if (s.overdueTaskCount > 0) {
                item {
                    LifeOSBanner(
                        icon = Icons.Filled.WarningAmber,
                        text = "${s.overdueTaskCount} task${if (s.overdueTaskCount == 1) "" else "s"} slipped past their day. Reschedule or clear them on Tasks.",
                        tint = LocalLifeOSSemanticColors.current.warning,
                        action = "Review",
                        onAction = onOpenTasks
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Today's tasks",
                    trailing = if (s.tasksTotalToday > 0) "${s.tasksCompletedToday}/${s.tasksTotalToday}" else null,
                    onSeeAll = onOpenTasks
                )
            }
            if (s.tasksToday.isEmpty()) {
                item {
                    EmptyRow(
                        icon = Icons.Outlined.CheckCircle,
                        title = "A clear slate today",
                        body = "Add a priority task to anchor your afternoon.",
                        action = "Add task",
                        onAction = onOpenTasks
                    )
                }
            } else {
                items(s.tasksToday.take(5), key = { it.id }) { task ->
                    TaskRow(task = task, onToggle = { viewModel.toggleTask(task.id, !task.isCompleted) })
                }
            }

            item {
                SectionHeader(
                    title = "Daily rituals",
                    trailing = if (s.habitsToday.isNotEmpty()) "${s.habitsToday.count { it.isDone }}/${s.habitsToday.size}" else null,
                    onSeeAll = onOpenHabits
                )
            }
            if (s.habitsToday.isEmpty()) {
                item {
                    EmptyRow(
                        icon = Icons.Filled.LocalFireDepartment,
                        title = "No habits started yet",
                        body = "Small daily repetitions compound effortlessly.",
                        action = "Start one",
                        onAction = onOpenHabits
                    )
                }
            } else {
                items(s.habitsToday.take(5), key = { it.habit.id }) { row ->
                    HabitRow(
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

            item {
                LifeOSSurface(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "WEEKLY RHYTHM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    "This week",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LifeOSPill(
                                text = "${s.weeklyDoneDays}/7 days",
                                tint = LocalLifeOSSemanticColors.current.success
                            )
                        }
                        LifeOSWeeklyRhythm(days = s.weeklyConsistency, dotSize = 34.dp)
                        Text(
                            when {
                                s.weeklyDoneDays >= 6 -> "A strong week. Keep the calm cadence."
                                s.weeklyDoneDays >= 3 -> "Momentum is building — stack another day."
                                s.weeklyDoneDays > 0 -> "Off the mark. One steady step today."
                                else -> "A fresh week waiting for your first check-in."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
                ) {
                    BentoStatTile(
                        label = "Spent today",
                        value = formatMoney(s.todaySpend),
                        caption = "Tap for ledger",
                        icon = Icons.Filled.Payments,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenExpenses,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_spent_today_tile")
                    )
                    BentoStatTile(
                        label = "Quick capture",
                        value = "Snap",
                        caption = "Photo, voice & mood",
                        icon = Icons.Filled.CameraAlt,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenSnap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_capture_tile")
                    )
                }
            }

            if (s.recentActivity.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent memories",
                        trailing = null,
                        onSeeAll = onOpenTimeline
                    )
                }
                items(s.recentActivity.take(4), key = { it.id }) { activity ->
                    LifeOSTimelineItem(
                        item = activity,
                        onClick = { onOpenTimelineItem(activity) },
                        showDate = true
                    )
                }
            }

            item { AiNudge(onOpenAi) }
        }
    }
}

@Composable
private fun HomeHeader(
    summary: HomeSummary?,
    onOpenTranscribe: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Text(
                    (summary?.dateLabel?.takeIf { it.isNotBlank() } ?: "TODAY").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                summary?.greeting ?: "Hello",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        LifeOSIconButton(
            icon = Icons.Filled.Mic,
            contentDescription = "Transcribe audio",
            onClick = onOpenTranscribe,
            modifier = Modifier.testTag("home_transcribe_button")
        )
        LifeOSIconButton(
            icon = Icons.Filled.Search,
            contentDescription = "Search",
            onClick = onOpenSearch,
            size = 48.dp,
            modifier = Modifier.testTag("home_search_button")
        )
        ProfileAvatar(
            size = 48.dp,
            onClick = onOpenProfile,
            modifier = Modifier.testTag("home_profile_avatar")
        )
    }
}

@Composable
private fun DailyUpdateHero(summary: HomeSummary?) {
    val percent = summary?.dailyUpdatePercent ?: 0
    val progress by animateFloatAsState(percent / 100f, tween(650), label = "dailyUpdate")
    val done = (summary?.tasksCompletedToday ?: 0) + (summary?.habitsToday?.count { it.isDone } ?: 0)
    val total = (summary?.tasksTotalToday ?: 0) + (summary?.habitsToday?.size ?: 0)
    val shape = RoundedCornerShape(LifeOSRadius.xlarge)
    val shadowColor = LocalLifeOSSemanticColors.current.shadow

    Box(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = LifeOSElevation.hero,
                shape = shape,
                ambientColor = shadowColor.copy(alpha = 0.16f),
                spotColor = shadowColor.copy(alpha = 0.24f)
            )
            .clip(shape)
    ) {
        // Generated botanical editorial hero texture
        Image(
            painter = painterResource(id = R.drawable.img_home_hero_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        // Contrast scrim ensuring crisp WCAG AA+ white typography over the artwork
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xE0143B32),
                            0.62f to Color(0xBA143B32),
                            1f to Color(0x8A0E2922)
                        )
                    )
                )
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(LifeOSRadius.pill))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            (summary?.dayStatusLabel ?: "DAY STARTING").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = LifeOSGoldBright
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (total == 0) "Ready when you are"
                        else "$done of $total goals complete",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        if (total == 0) "Add a task or habit to start your day's rhythm."
                        else "Tasks and daily rituals tracked privately on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 2
                    )
                }

                // Luminous Circular Completion Gauge
                Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.20f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(LifeOSGoldBright, Color(0xFFF08A65), Color.White, LifeOSGoldBright)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        "$percent%",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = LifeOSMonoFamily),
                        color = Color.White
                    )
                }
            }

            // Sleek horizontal progress track
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(LifeOSRadius.pill))
                    .background(Color.White.copy(alpha = 0.20f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(LifeOSRadius.pill))
                        .background(
                            Brush.horizontalGradient(listOf(LifeOSGoldBright, Color.White))
                        )
                )
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    onOpenTasks: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenDiary: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAction(
            icon = Icons.Outlined.CheckCircle,
            label = "Tasks",
            tint = LocalLifeOSSemanticColors.current.success,
            onClick = onOpenTasks,
            modifier = Modifier.weight(1f).testTag("home_quick_tasks")
        )
        QuickAction(
            icon = Icons.Filled.LocalFireDepartment,
            label = "Habits",
            tint = MaterialTheme.colorScheme.secondary,
            onClick = onOpenHabits,
            modifier = Modifier.weight(1f).testTag("home_quick_habits")
        )
        QuickAction(
            icon = Icons.Filled.Payments,
            label = "Money",
            tint = MaterialTheme.colorScheme.primary,
            onClick = onOpenExpenses,
            modifier = Modifier.weight(1f).testTag("home_quick_money")
        )
        QuickAction(
            icon = Icons.Filled.Book,
            label = "Diary",
            tint = LocalLifeOSSemanticColors.current.gold,
            onClick = onOpenDiary,
            modifier = Modifier.weight(1f).testTag("home_quick_diary")
        )
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(RoundedCornerShape(LifeOSRadius.large))
            .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.large), tint = tint, interactive = true)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LifeOSIconBadge(icon = icon, contentDescription = null, tint = tint, size = 38.dp)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun AiNudge(onOpenAi: () -> Unit) {
    LifeOSSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_ai_nudge"),
        tint = MaterialTheme.colorScheme.secondary,
        onClick = onOpenAi,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(prismBrush()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Ask LifeOS Intelligence",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "“What did I spend this month?” · 100% on-device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String?, onSeeAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        trailing?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "See all",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(LifeOSRadius.pill))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onToggle: () -> Unit) {
    val checkColor by animateColorAsState(
        if (task.isCompleted) LocalLifeOSSemanticColors.current.success else Color.Transparent,
        label = "taskCheck"
    )
    LifeOSSurface(
        modifier = Modifier.fillMaxWidth(),
        tint = if (task.isCompleted) LocalLifeOSSemanticColors.current.success else null,
        onClick = onToggle,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(checkColor)
                    .then(
                        if (!task.isCompleted) Modifier.border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(Icons.Filled.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (task.priority.name == "HIGH") {
                LifeOSPill(text = "High", tint = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun HabitRow(row: HabitSummaryRow, onToggle: () -> Unit) {
    LifeOSSurface(
        modifier = Modifier.fillMaxWidth(),
        tint = if (row.isDone) LocalLifeOSSemanticColors.current.success else null,
        onClick = onToggle,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(LifeOSRadius.medium))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Text(row.habit.icon, style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    row.habit.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (row.currentStreak > 0) {
                        "${row.currentStreak}-${row.streakUnit} streak · ${row.progressCount}/${row.goalCount} today"
                    } else {
                        "${row.progressCount}/${row.goalCount} today"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .then(
                        if (row.isDone) Modifier.background(LocalLifeOSSemanticColors.current.success)
                        else Modifier.border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (row.isDone) {
                    Icon(Icons.Filled.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BentoStatTile(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(RoundedCornerShape(LifeOSRadius.xlarge))
            .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.xlarge), tint = tint, interactive = true)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LifeOSIconBadge(icon = icon, contentDescription = null, tint = tint, size = 38.dp)
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LifeOSMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                caption,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyRow(
    icon: ImageVector,
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit
) {
    LifeOSSurface(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
        ) {
            LifeOSIconBadge(icon = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                action,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(LifeOSRadius.pill))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

private fun formatMoney(amount: Double): String {
    val digits = if (amount % 1.0 == 0.0) 0 else 2
    return "₹" + String.format(Locale.getDefault(), "%,.${digits}f", amount)
}
