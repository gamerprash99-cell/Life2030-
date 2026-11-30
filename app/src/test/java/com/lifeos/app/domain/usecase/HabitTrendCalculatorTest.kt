package com.lifeos.app.domain.usecase

import com.lifeos.app.data.db.entities.HabitCompletionEntity
import com.lifeos.app.data.db.entities.HabitEntity
import com.lifeos.app.data.db.entities.HabitOutcome
import com.lifeos.app.data.db.entities.HabitScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitTrendCalculatorTest {

    private val todayEpochDay = LocalDate.of(2026, 11, 29).toEpochDay()

    private fun dailyHabit(
        id: String,
        startEpochDay: Long = todayEpochDay - 60L,
        isArchived: Boolean = false
    ) = HabitEntity(
        id = id,
        name = "Habit $id",
        icon = "🌱",
        startDateEpochDay = startEpochDay,
        isArchived = isArchived,
        createdAt = 1L,
        updatedAt = 1L,
        scheduleType = HabitScheduleType.EVERY_DAY
    )

    private fun done(habitId: String, epochDay: Long) = HabitCompletionEntity(
        habitId = habitId,
        dateEpochDay = epochDay,
        progressCount = 1,
        completedAtEpochMillis = 1000L,
        outcome = HabitOutcome.DONE,
        targetCount = 1
    )

    @Test
    fun `returns empty 30-day series when there are no active habits`() {
        val archived = dailyHabit("h1", isArchived = true)
        val summary = HabitTrendCalculator.compute(
            habits = listOf(archived),
            completions = listOf(done("h1", todayEpochDay)),
            todayEpochDay = todayEpochDay
        )

        assertFalse(summary.hasHabits)
        assertFalse(summary.hasAnyCompletions)
        assertEquals(30, summary.days.size)
        assertEquals(todayEpochDay - 29L, summary.days.first().epochDay)
        assertEquals(todayEpochDay, summary.days.last().epochDay)
        assertEquals(0, summary.averageCompletionPercent)
        assertNull(summary.trendDeltaPercent)
    }

    @Test
    fun `computes daily rates, rolling 7-day average, and positive week-over-week delta`() {
        val h1 = dailyHabit("h1")
        val h2 = dailyHabit("h2")
        // Previous 7 days (today-13 .. today-7): 1 of 2 habits completed each day -> 50%
        val previousWeek = ((todayEpochDay - 13L)..(todayEpochDay - 7L)).map { day ->
            done("h1", day)
        }
        // Most recent 7 days (today-6 .. today): both habits completed each day -> 100%
        val recentWeek = ((todayEpochDay - 6L)..todayEpochDay).flatMap { day ->
            listOf(done("h1", day), done("h2", day))
        }

        val summary = HabitTrendCalculator.compute(
            habits = listOf(h1, h2),
            completions = previousWeek + recentWeek,
            todayEpochDay = todayEpochDay
        )

        assertTrue(summary.hasHabits)
        assertTrue(summary.hasAnyCompletions)
        assertEquals(30, summary.days.size)
        assertEquals(21, summary.totalCompletions)
        assertEquals(14, summary.activeDaysCount)
        assertEquals(2, summary.bestDayCount)
        assertEquals(todayEpochDay, summary.bestDayEpochDay)
        // 21 / (30 * 2) = 35%
        assertEquals(35, summary.averageCompletionPercent)
        // Last 7 days 100% vs previous 7 days 50% -> +50%
        assertEquals(50, summary.trendDeltaPercent)
        // Last day has 100% daily rate and 100% 7-day rolling rate
        val lastDay = summary.days.last()
        assertEquals(100, lastDay.completionPercent)
        assertEquals(100, lastDay.rolling7DayPercent)
        assertEquals(2, lastDay.completedCount)
        assertEquals(2, lastDay.scheduledCount)
    }
}
