package com.lifeos.app.ui.life

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.model.TimelineItem
import com.lifeos.app.ui.components.LifeOSDateHeader
import com.lifeos.app.ui.components.LifeOSEmptyState
import com.lifeos.app.ui.components.LifeOSLoadingState
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSTimelineItem
import com.lifeos.app.ui.components.ProfileAvatar
import com.lifeos.app.ui.theme.LifeOSSpacing
import kotlinx.coroutines.launch

/**
 * Life — the app's chronological memory timeline with clean header alignment,
 * unified search & module filter chips, collapsible 30-day habit trend, and
 * reliable scroll-to-top and jump-to-date navigation.
 */
@Composable
fun LifeTimelineScreen(
    onOpenItem: (TimelineItem) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locator = LocalServiceLocator.current
    val viewModel: LifeTimelineViewModel = viewModel(
        factory = LambdaViewModelFactory {
            LifeTimelineViewModel(
                buildTimeline = locator.buildLifeTimelineUseCase,
                buildHabitTrend = locator.buildHabitTrend30DaysUseCase
            )
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingScrollToDay by remember { mutableStateOf<Long?>(null) }
    val todayEpochDay = state.todayEpochDay

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val rows = remember(state.sections) { state.sections.toRows() }
    val showHabitTrend = state.query.isBlank() &&
        state.selectedFilter == TimelineFilter.ALL &&
        state.habitTrend != null
    val leadingItemCount = if (showHabitTrend) 3 else 2

    LaunchedEffect(pendingScrollToDay, rows, leadingItemCount) {
        val target = pendingScrollToDay ?: return@LaunchedEffect
        val index = rows.indexOfFirst { it is LifeTimelineRow.Day && it.section.epochDay == target }
        if (index >= 0) {
            listState.animateScrollToItem(index + leadingItemCount)
            pendingScrollToDay = null
        }
    }

    Box(modifier.fillMaxSize().testTag("life_timeline_screen")) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 84.dp
            )
        ) {
            // 1. Clean, properly aligned Timeline Header + Search Bar
            item(key = "life_header") {
                LifeTimelineHeader(
                    totalEntries = state.totalEntries,
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    onOpenProfile = onOpenProfile,
                    onOpenSearch = onOpenSearch,
                    onPickDate = { showDatePicker = true }
                )
            }

            // 2. Module Filter Chip Strip
            item(key = "life_filter_chips") {
                TimelineFilterRow(
                    selected = state.selectedFilter,
                    onSelect = viewModel::onFilterChange,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            // 3. 30-Day Habit Trend Card (when unfiltered)
            if (showHabitTrend) {
                state.habitTrend?.let { trendSummary ->
                    item(key = "life_habit_trend") {
                        HabitCompletionTrendCard(
                            summary = trendSummary,
                            todayEpochDay = todayEpochDay,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    }
                }
            }

            when {
                state.loading -> item(key = "life_loading") {
                    LifeOSLoadingState(label = "Gathering your memories…")
                }

                state.sections.isEmpty() -> item(key = "life_empty") {
                    LifeTimelineEmptyState(
                        filtered = state.isFilteredEmpty,
                        query = state.query,
                        filter = state.selectedFilter,
                        onClearQuery = viewModel::clearQuery
                    )
                }

                else -> {
                    rows.forEach { row ->
                        when (row) {
                            is LifeTimelineRow.Day -> item(key = "day_${row.section.epochDay}") {
                                LifeOSDateHeader(
                                    label = row.section.label,
                                    epochDay = row.section.epochDay,
                                    entryCount = row.section.items.size
                                )
                            }

                            is LifeTimelineRow.Entry -> item(key = row.item.id) {
                                LifeOSTimelineItem(
                                    item = row.item,
                                    onClick = { onOpenItem(row.item) },
                                    isFirst = row.isFirstInDay,
                                    isLast = row.isLastInDay,
                                    modifier = Modifier.animateContentSize()
                                )
                            }

                            LifeTimelineRow.Footer -> item(key = "life_footer") {
                                TimelineFooter(
                                    hasMoreHistory = state.hasMoreHistory,
                                    loadingOlder = state.loadingOlder,
                                    windowDays = state.windowDays,
                                    onLoadOlder = viewModel::loadOlder
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reliable elevated "Back to top" pill once scrolled down
        AnimatedVisibility(
            visible = listState.firstVisibleItemIndex > 2,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            Surface(
                onClick = {
                    coroutineScope.launch { listState.animateScrollToItem(0) }
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("timeline_scroll_top_button")
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerticalAlignTop,
                        contentDescription = "Scroll to top",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Top",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        JumpToDateDialog(
            todayEpochDay = todayEpochDay,
            onDismiss = { showDatePicker = false },
            onPick = { epochDay ->
                showDatePicker = false
                viewModel.ensureDayLoaded(epochDay)
                pendingScrollToDay = epochDay
            }
        )
    }
}

/**
 * Clean, properly balanced Timeline header matching HomeScreen:
 * - Left: Title + date & count subtitle
 * - Right: Calendar Jump-to-Date button + Profile Avatar (zero duplicate Search buttons)
 * - Below: Crisp native search/filter field with inline clear or Global Search trigger
 */
@Composable
private fun LifeTimelineHeader(
    totalEntries: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    onPickDate: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    text = "Timeline",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                val subtitle = buildString {
                    append(DateTimeUtils.formatFullDate(DateTimeUtils.today()))
                    if (totalEntries > 0) {
                        append(" · ")
                        append(if (totalEntries == 1) "1 memory" else "$totalEntries memories")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPickDate,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .testTag("timeline_jump_date_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = "Jump to a date",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            ProfileAvatar(
                size = 44.dp,
                onClick = onOpenProfile,
                modifier = Modifier.testTag("timeline_profile_avatar")
            )
        }

        // Crisp native inline filter bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Filter timeline memories…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timeline_filter_input")
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear filter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("timeline_global_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ManageSearch,
                            contentDescription = "Search all history",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineFilterRow(
    selected: TimelineFilter,
    onSelect: (TimelineFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(TimelineFilter.entries.toList(), key = { it.name }) { filter ->
            val isSelected = filter == selected
            Surface(
                onClick = { onSelect(filter) },
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 0.dp else 0.75.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("timeline_filter_${filter.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LifeTimelineEmptyState(
    filtered: Boolean,
    query: String,
    filter: TimelineFilter,
    onClearQuery: () -> Unit
) {
    if (filtered) {
        val title = when {
            query.isNotBlank() -> "No memories match “$query”"
            else -> "No ${filter.label.lowercase()} entries here"
        }
        LifeOSEmptyState(
            icon = Icons.Filled.Search,
            title = title,
            body = "Clear the active filter to view all records in your loaded timeline.",
            actionLabel = "Clear filter",
            onAction = onClearQuery,
            modifier = Modifier.padding(top = LifeOSSpacing.xl)
        )
    } else {
        LifeOSEmptyState(
            icon = Icons.Filled.Timeline,
            title = "Your timeline starts here",
            body = "Everything you save in LifeOS lands here in order — diary entries, completed tasks, habit days, spending, photos, videos and voice notes.",
            modifier = Modifier.padding(top = LifeOSSpacing.xl)
        )
    }
}

@Composable
private fun TimelineFooter(
    hasMoreHistory: Boolean,
    loadingOlder: Boolean,
    windowDays: Long,
    onLoadOlder: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = LifeOSSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
    ) {
        when {
            loadingOlder -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Loading older days…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            hasMoreHistory -> {
                Text(
                    "Showing your last $windowDays days",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LifeOSPrimaryButton(text = "Load older history", onClick = onLoadOlder)
            }

            else -> Text(
                "That's everything you've saved.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JumpToDateDialog(
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    val todayMillis = DateTimeUtils.startOfLocalDayMillis(todayEpochDay)
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = todayMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                utcTimeMillis <= todayMillis + DAY_MILLIS

            override fun isSelectableYear(year: Int) =
                year <= DateTimeUtils.today().year
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val picked = pickerState.selectedDateMillis
                    if (picked != null) onPick(DateTimeUtils.epochDayOf(picked))
                }
            ) { Text("Show that day") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    "Jump to a day",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = LifeOSSpacing.xl, top = LifeOSSpacing.lg, bottom = LifeOSSpacing.xs)
                )
            },
            headline = {
                Text(
                    "Find the memories you saved on a particular day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = LifeOSSpacing.xl)
                )
            }
        )
    }
}

private sealed interface LifeTimelineRow {
    data class Day(val section: TimelineDaySection) : LifeTimelineRow
    data class Entry(
        val item: TimelineItem,
        val isFirstInDay: Boolean,
        val isLastInDay: Boolean
    ) : LifeTimelineRow
    data object Footer : LifeTimelineRow
}

private fun List<TimelineDaySection>.toRows(): List<LifeTimelineRow> = buildList {
    this@toRows.forEach { section ->
        add(LifeTimelineRow.Day(section))
        section.items.forEachIndexed { index, item ->
            add(
                LifeTimelineRow.Entry(
                    item = item,
                    isFirstInDay = index == 0,
                    isLastInDay = index == section.items.lastIndex
                )
            )
        }
    }
    add(LifeTimelineRow.Footer)
}

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
