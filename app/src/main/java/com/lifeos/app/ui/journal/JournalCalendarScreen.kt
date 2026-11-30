package com.lifeos.app.ui.journal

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.usecase.DiaryMonth
import com.lifeos.app.domain.usecase.GetDiaryCalendarUseCase
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

data class JournalCalendarUiState(
    val year: Int,
    val month: Int,
    val selectedDay: Long,
    val todayEpochDay: Long,
    val monthData: DiaryMonth,
    val selectedDayEntries: List<JournalEntryCardModel> = emptyList(),
    val isLoading: Boolean = true
) {
    val isCurrentMonth: Boolean
        get() {
            val today = LocalDate.ofEpochDay(todayEpochDay)
            return year == today.year && month == today.monthValue
        }
}

class JournalCalendarViewModel(
    private val getDiaryCalendarUseCase: GetDiaryCalendarUseCase,
    private val todayProvider: () -> LocalDate = { DateTimeUtils.today() }
) : ViewModel() {

    private val initialToday = todayProvider()
    private val _state = MutableStateFlow(
        JournalCalendarUiState(
            year = initialToday.year,
            month = initialToday.monthValue,
            selectedDay = initialToday.toEpochDay(),
            todayEpochDay = initialToday.toEpochDay(),
            monthData = DiaryMonth(initialToday.year, initialToday.monthValue, emptyList(), emptySet())
        )
    )
    val state: StateFlow<JournalCalendarUiState> = _state.asStateFlow()

    init {
        loadMonth(initialToday.year, initialToday.monthValue, initialToday.toEpochDay())
    }

    fun previousMonth() {
        val current = YearMonth.of(_state.value.year, _state.value.month).minusMonths(1)
        loadMonth(current.year, current.monthValue, current.atDay(1).toEpochDay())
    }

    fun nextMonth() {
        val today = todayProvider()
        val current = YearMonth.of(_state.value.year, _state.value.month)
        val next = current.plusMonths(1)
        if (next.isAfter(YearMonth.of(today.year, today.monthValue))) return
        val selectDay = if (next == YearMonth.of(today.year, today.monthValue)) {
            today.toEpochDay()
        } else {
            next.atDay(1).toEpochDay()
        }
        loadMonth(next.year, next.monthValue, selectDay)
    }

    fun jumpToToday() {
        val today = todayProvider()
        loadMonth(today.year, today.monthValue, today.toEpochDay())
    }

    fun selectDay(epochDay: Long) {
        _state.update { current ->
            val dayEntries = current.monthData.entries
                .filter { it.dateEpochDay == epochDay }
                .sortedByDescending { it.timeMinutes }
                .map { it.toJournalCardModel() }
            current.copy(selectedDay = epochDay, selectedDayEntries = dayEntries)
        }
    }

    private fun loadMonth(year: Int, month: Int, selectEpochDay: Long) {
        viewModelScope.launch {
            _state.update { it.copy(year = year, month = month, selectedDay = selectEpochDay, isLoading = true) }
            val result = getDiaryCalendarUseCase(year, month)
            val dayEntries = result.entries
                .filter { it.dateEpochDay == selectEpochDay }
                .sortedByDescending { it.timeMinutes }
                .map { it.toJournalCardModel() }
            _state.update {
                it.copy(
                    year = year,
                    month = month,
                    selectedDay = selectEpochDay,
                    todayEpochDay = todayProvider().toEpochDay(),
                    monthData = result,
                    selectedDayEntries = dayEntries,
                    isLoading = false
                )
            }
        }
    }
}

@Composable
fun JournalCalendarScreen(
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: JournalCalendarViewModel = viewModel(
        factory = LambdaViewModelFactory {
            JournalCalendarViewModel(locator.getDiaryCalendarUseCase)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalJournalPalette.current
    val ym = remember(state.year, state.month) { YearMonth.of(state.year, state.month) }
    val monthTitle = remember(ym) {
        "${ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${ym.year}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.inkPrimary)
            }
            Text(
                text = "Calendar Archive",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            if (!state.isCurrentMonth) {
                TextButton(onClick = viewModel::jumpToToday) {
                    Text("Today", color = palette.terracotta, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Month Grid Card
            item(key = "calendar_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.paperLeaf,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Month Navigation Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = viewModel::previousMonth,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("calendar_prev_month")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = palette.inkPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = monthTitle,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FrauncesFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "${state.monthData.entries.size} pages · ${state.monthData.daysWithEntries.size} days",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                    color = palette.inkMuted
                                )
                            }
                            IconButton(
                                onClick = viewModel::nextMonth,
                                enabled = !state.isCurrentMonth,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("calendar_next_month")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = if (state.isCurrentMonth) palette.inkMuted.copy(alpha = 0.35f) else palette.inkPrimary
                                )
                            }
                        }

                        // Weekday Headers (Mon–Sun)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DayOfWeek.entries.forEach { dow ->
                                Text(
                                    text = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Day Cells
                        val firstDay = ym.atDay(1)
                        val leadingBlanks = firstDay.dayOfWeek.value - 1
                        val daysInMonth = ym.lengthOfMonth()
                        val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowStart in 0 until totalCells step 7) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (offset in 0 until 7) {
                                        val cellIndex = rowStart + offset
                                        val dayNum = cellIndex - leadingBlanks + 1
                                        if (dayNum !in 1..daysInMonth) {
                                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val date = ym.atDay(dayNum)
                                            val epochDay = date.toEpochDay()
                                            val isSelected = epochDay == state.selectedDay
                                            val isToday = epochDay == state.todayEpochDay
                                            val isFuture = epochDay > state.todayEpochDay
                                            val hasEntry = epochDay in state.monthData.daysWithEntries

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> palette.forestInk
                                                            hasEntry -> palette.paperInset
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                                        color = if (isToday && !isSelected) palette.terracotta else Color.Transparent,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable(
                                                        enabled = !isFuture,
                                                        role = Role.Button
                                                    ) { viewModel.selectDay(epochDay) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = LifeOSMonoFamily,
                                                            fontWeight = if (isSelected || hasEntry) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = when {
                                                            isSelected -> palette.onForestInk
                                                            isFuture -> palette.inkMuted.copy(alpha = 0.35f)
                                                            else -> palette.inkPrimary
                                                        }
                                                    )
                                                    if (hasEntry) {
                                                        Spacer(Modifier.height(2.dp))
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.terracotta)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Section Header
            item(key = "selected_day_heading") {
                Text(
                    text = formatJournalFullDate(state.selectedDay),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkPrimary
                )
            }

            if (state.isLoading) {
                item(key = "calendar_loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.forestInk)
                    }
                }
            } else if (state.selectedDayEntries.isEmpty()) {
                item(key = "calendar_empty_day") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.paperLeaf,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No pages written on this date.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.selectedDayEntries, key = { it.id }) { entry ->
                    JournalEntryCard(
                        entry = entry,
                        onOpen = { onOpenEntry(entry.id) }
                    )
                }
            }
        }
    }
}
