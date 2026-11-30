package com.lifeos.app.ui.rituals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.data.db.entities.HabitEntity
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.data.db.entities.HabitType
import com.lifeos.app.ui.components.NativeSegmentedControl
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Brand-new Habits Tracker Home screen built completely from zero with tactile spring animations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RitualsHomeScreen(
    onOpenHabit: (String) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: RitualsViewModel = viewModel(
        factory = LambdaViewModelFactory {
            RitualsViewModel(locator.habitRepository)
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showArchivedSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    val selectedDateLabel = remember(state.selectedDay, state.todayEpochDay) {
        when (state.selectedDay) {
            state.todayEpochDay -> "Today"
            state.todayEpochDay - 1 -> "Yesterday"
            else -> LocalDate.ofEpochDay(state.selectedDay)
                .format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rituals_home_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LifeOSSpacing.screenPadding,
                end = LifeOSSpacing.screenPadding,
                top = LifeOSSpacing.md,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Crisp Native Header
            item(key = "rituals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Habits",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = selectedDateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (state.archivedHabits.isNotEmpty()) {
                        IconButton(
                            onClick = { showArchivedSheet = true },
                            modifier = Modifier.testTag("rituals_archive_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = "Archived habits",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = onAddHabit,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("rituals_add_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "New habit",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Rolling 7-day interactive date strip
            item(key = "rituals_date_ribbon") {
                RitualWeekDateStrip(
                    days = state.weekRibbon,
                    selectedDay = state.selectedDay,
                    todayEpochDay = state.todayEpochDay,
                    onSelectDay = viewModel::selectDay
                )
            }

            // Animated Daily Momentum Card
            if (state.allItems.isNotEmpty()) {
                item(key = "rituals_momentum") {
                    RitualMomentumCard(
                        doneCount = state.doneCount,
                        dueCount = state.dueCount,
                        percent = state.completionPercent,
                        bestStreak = state.bestActiveStreak,
                        isToday = state.selectedDay == state.todayEpochDay,
                        onJumpToday = viewModel::jumpToToday
                    )
                }

                // Native Segmented Control
                item(key = "rituals_filters") {
                    NativeSegmentedControl(
                        options = RitualFilter.entries.toList(),
                        selected = state.filter,
                        onSelect = viewModel::selectFilter,
                        label = { it.label },
                        tagPrefix = "rituals_filter"
                    )
                }
            }

            // Empty state or Habit cards
            if (state.isLoaded && state.allItems.isEmpty()) {
                item(key = "rituals_empty") {
                    RitualsEmptyStarter(
                        onAddCustom = onAddHabit,
                        onPickTemplate = viewModel::quickCreateTemplate
                    )
                }
            } else if (state.visibleItems.isEmpty() && state.allItems.isNotEmpty()) {
                item(key = "rituals_filter_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (state.filter == RitualFilter.PENDING) {
                                    "Everything checked off!"
                                } else {
                                    "Nothing completed here yet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Switch filters or pick another day above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.visibleItems, key = { it.habit.id }) { item ->
                    RitualHabitCard(
                        item = item,
                        onOpenDetail = { onOpenHabit(item.habit.id) },
                        onToggleTick = { viewModel.toggleTick(item) },
                        onIncrement = { viewModel.incrementCount(item) },
                        onDecrement = { viewModel.decrementCount(item) },
                        onToggleStep = { step -> viewModel.toggleChecklistStep(item, step) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    )
                }
            }
        }

        // Celebration overlay on 100% completion or streak milestone
        RitualCelebrationOverlay(
            event = state.celebration,
            onDismiss = viewModel::dismissCelebration
        )
    }

    // Archived habits bottom sheet
    if (showArchivedSheet) {
        ModalBottomSheet(onDismissRequest = { showArchivedSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Archived habits", style = MaterialTheme.typography.headlineSmall)
                if (state.archivedHabits.isEmpty()) {
                    Text(
                        "No archived habits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.archivedHabits.forEach { archived ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(archived.icon, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    archived.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { viewModel.unarchiveHabit(archived.id) }) {
                                    Icon(Icons.Filled.Restore, contentDescription = "Restore habit")
                                }
                                IconButton(onClick = { pendingDelete = archived }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete habit",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This permanently removes the habit and all of its completion history.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteHabit(target.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RitualWeekDateStrip(
    days: List<RitualDayDot>,
    selectedDay: Long,
    todayEpochDay: Long,
    onSelectDay: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rituals_week_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { dot ->
            val date = remember(dot.epochDay) { LocalDate.ofEpochDay(dot.epochDay) }
            val isSelected = dot.epochDay == selectedDay
            val isToday = dot.epochDay == todayEpochDay
            val allDone = dot.dueCount > 0 && dot.completedCount >= dot.dueCount
            val hasSome = dot.completedCount > 0

            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
                animationSpec = tween(180),
                label = "dayBg_${dot.epochDay}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(180),
                label = "dayTxt_${dot.epochDay}"
            )

            Surface(
                onClick = { onSelectDay(dot.epochDay) },
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(
                    width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ritual_day_${dot.epochDay}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.72f)
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = LifeOSMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = contentColor
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    allDone && isSelected -> Color.White
                                    allDone -> MaterialTheme.colorScheme.primary
                                    hasSome && isSelected -> Color.White.copy(alpha = 0.6f)
                                    hasSome -> MaterialTheme.colorScheme.secondary
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun RitualMomentumCard(
    doneCount: Int,
    dueCount: Int,
    percent: Int,
    bestStreak: Int,
    isToday: Boolean,
    onJumpToday: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rituals_momentum_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            RitualProgressRing(percent = percent, size = 78.dp, strokeWidth = 7.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = when {
                        dueCount == 0 -> "Rest day"
                        doneCount >= dueCount -> "All rituals complete"
                        doneCount == 0 -> "Fresh slate"
                        else -> "In motion"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (dueCount == 0) {
                        "No habits scheduled for this day"
                    } else {
                        "$doneCount of $dueCount completed"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bestStreak > 0) {
                        RitualStreakBadge(
                            streak = bestStreak,
                            unit = "d",
                            accent = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (!isToday) {
                        Surface(
                            onClick = onJumpToday,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "Back to today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RitualHabitCard(
    item: RitualCardItem,
    onOpenDetail: () -> Unit,
    onToggleTick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onToggleStep: (RitualChecklistStepState) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = ritualAccentColor(item.habit.colorArgb)
    val haptic = LocalHapticFeedback.current
    var expandedChecklist by remember(item.habit.id) { mutableStateOf(false) }

    val progressFraction by animateFloatAsState(
        targetValue = (item.progressCount.toFloat() / item.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "habitBar_${item.habit.id}"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.82f, stiffness = 320f))
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onOpenDetail)
            .testTag("ritual_card_${item.habit.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.isDone) 1.5.dp else 1.dp,
            color = if (item.isDone) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Animated subtle top progress bar for COUNT & CHECKLIST modes
            if (item.habit.trackingMode != HabitTrackingMode.TICK) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accent.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(3.dp)
                            .background(accent)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Icon badge
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = if (item.isDone) 0.18f else 0.11f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(item.habit.icon, style = MaterialTheme.typography.titleLarge)
                        }
                    }

                    // Name + subtitle + streak
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.habit.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDecoration = if (item.isDone && item.habit.trackingMode == HabitTrackingMode.TICK) {
                                        TextDecoration.LineThrough
                                    } else TextDecoration.None
                                ),
                                color = if (item.isDone) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            RitualStreakBadge(
                                streak = item.analytics.currentStreak,
                                unit = item.analytics.streakUnit,
                                accent = accent
                            )
                        }

                        val meta = when (item.habit.trackingMode) {
                            HabitTrackingMode.TICK -> when {
                                item.habit.habitType == HabitType.QUIT && item.isSlipped -> "Slipped today"
                                item.habit.habitType == HabitType.QUIT && item.isDone -> "Stayed on track"
                                item.habit.description != null -> item.habit.description
                                else -> if (item.isDone) "Completed" else "Tap orb to complete"
                            }
                            HabitTrackingMode.COUNT -> "${item.progressCount} / ${item.targetCount} today"
                            HabitTrackingMode.CHECKLIST -> "${item.progressCount} of ${item.targetCount} steps"
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Mode-specific interactive control
                    when (item.habit.trackingMode) {
                        HabitTrackingMode.TICK -> {
                            RitualCheckOrb(
                                checked = item.isDone,
                                accent = accent,
                                contentDescriptionText = if (item.isDone) "Mark ${item.habit.name} incomplete" else "Complete ${item.habit.name}",
                                onToggle = onToggleTick,
                                modifier = Modifier.testTag("ritual_orb_${item.habit.id}")
                            )
                        }
                        HabitTrackingMode.COUNT -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDecrement()
                                    },
                                    enabled = item.progressCount > 0,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("ritual_minus_${item.habit.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "${item.progressCount}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = LifeOSMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (item.isDone) accent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onIncrement()
                                    },
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("ritual_plus_${item.habit.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = "Increase",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HabitTrackingMode.CHECKLIST -> {
                            IconButton(
                                onClick = { expandedChecklist = !expandedChecklist },
                                modifier = Modifier.testTag("ritual_expand_${item.habit.id}")
                            ) {
                                Icon(
                                    imageVector = if (expandedChecklist) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expandedChecklist) "Collapse steps" else "Expand steps",
                                    tint = accent
                                )
                            }
                        }
                    }
                }

                // Expandable inline checklist steps
                AnimatedVisibility(
                    visible = item.habit.trackingMode == HabitTrackingMode.CHECKLIST && expandedChecklist,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.checklistSteps.forEach { step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleStep(step)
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

                // Subtle 7-day momentum footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RitualMiniWeekStrip(daysDone = item.last7DaysDone, accent = accent)
                    Text(
                        text = "${item.analytics.completionPercentThisMonth}% this month",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RitualsEmptyStarter(
    onAddCustom: () -> Unit,
    onPickTemplate: (RitualTemplate) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RitualProgressRing(percent = 0, size = 74.dp, strokeWidth = 6.dp)
                Text(
                    text = "Build calm daily momentum",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Start with a single small habit below or craft your own.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onAddCustom,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("rituals_empty_create_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create custom habit")
                }
            }
        }

        Text(
            text = "ONE-TAP STARTERS",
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RITUAL_STARTER_TEMPLATES.forEach { template ->
                val color = Color(template.colorArgb)
                Surface(
                    onClick = { onPickTemplate(template) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                    modifier = Modifier.width(154.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(template.icon, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            template.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            template.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
