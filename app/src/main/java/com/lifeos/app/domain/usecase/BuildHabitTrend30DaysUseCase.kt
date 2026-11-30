package com.lifeos.app.domain.usecase

import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.HabitStatsCalculator
import com.lifeos.app.core.util.isCompletionDone
import com.lifeos.app.core.util.toSchedule
import com.lifeos.app.data.db.entities.HabitCompletionEntity
import com.lifeos.app.data.db.entities.HabitEntity
import com.lifeos.app.data.db.entities.HabitScheduleType
import com.lifeos.app.data.repository.HabitRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * Single calendar day inside the 30-day habit completion trend window.
 */
data class HabitTrendDay(
    val epochDay: Long,
    val completedCount: Int,
    val scheduledCount: Int,
    val completionRate: Float,
    val rolling7DayRate: Float
) {
    val completionPercent: Int get() = (completionRate * 100f).roundToInt().coerceIn(0, 100)
    val rolling7DayPercent: Int get() = (rolling7DayRate * 100f).roundToInt().coerceIn(0, 100)
}

/**
 * Aggregated 30-day habit completion trends for visualization on the Life Timeline.
 */
data class HabitTrendSummary(
    val days: List<HabitTrendDay>,
    val averageCompletionPercent: Int,
    val totalCompletions: Int,
    val activeDaysCount: Int,
    val bestDayCount: Int,
    val bestDayEpochDay: Long?,
    val trendDeltaPercent: Int?,
    val hasHabits: Boolean
) {
    val hasAnyCompletions: Boolean get() = totalCompletions > 0
}

/**
 * Pure, JVM-testable calculation engine that turns stored habits and completions
 * into a 30-day daily completion series + 7-day rolling average + summary metrics.
 */
object HabitTrendCalculator {

    const val DEFAULT_WINDOW_DAYS = 30

    fun compute(
        habits: List<HabitEntity>,
        completions: List<HabitCompletionEntity>,
        todayEpochDay: Long,
        windowDays: Int = DEFAULT_WINDOW_DAYS
    ): HabitTrendSummary {
        val activeHabits = habits.filter { !it.isArchived }
        val safeWindow = windowDays.coerceAtLeast(1)
        val startEpochDay = todayEpochDay - (safeWindow - 1).toLong()

        if (activeHabits.isEmpty()) {
            val emptyDays = (startEpochDay..todayEpochDay).map { day ->
                HabitTrendDay(
                    epochDay = day,
                    completedCount = 0,
                    scheduledCount = 0,
                    completionRate = 0f,
                    rolling7DayRate = 0f
                )
            }
            return HabitTrendSummary(
                days = emptyDays,
                averageCompletionPercent = 0,
                totalCompletions = 0,
                activeDaysCount = 0,
                bestDayCount = 0,
                bestDayEpochDay = null,
                trendDeltaPercent = null,
                hasHabits = false
            )
        }

        val completionsByHabit = completions.groupBy { it.habitId }
        val habitIndex = activeHabits.map { habit ->
            val schedule = habit.toSchedule()
            val doneDays = completionsByHabit[habit.id]
                .orEmpty()
                .filter { habit.isCompletionDone(it) }
                .mapTo(mutableSetOf()) { it.dateEpochDay }
            Triple(habit, schedule, doneDays)
        }

        data class RawDay(
            val epochDay: Long,
            val completedCount: Int,
            val scheduledCount: Int,
            val rate: Float
        )

        val rawDays = (startEpochDay..todayEpochDay).map { day ->
            var completed = 0
            var scheduled = 0
            habitIndex.forEach { (_, schedule, doneDays) ->
                val isDone = day in doneDays
                val isExpected = when (schedule.type) {
                    HabitScheduleType.TIMES_PER_WEEK,
                    HabitScheduleType.TIMES_PER_MONTH ->
                        isDone || HabitStatsCalculator.isDue(schedule, day, doneDays)
                    else -> HabitStatsCalculator.isScheduled(schedule, day)
                }
                if (isExpected) {
                    scheduled++
                    if (isDone) completed++
                }
            }
            val rate = if (scheduled > 0) {
                (completed.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            RawDay(
                epochDay = day,
                completedCount = completed,
                scheduledCount = scheduled,
                rate = rate
            )
        }

        val trendDays = rawDays.mapIndexed { index, raw ->
            val windowStart = (index - 6).coerceAtLeast(0)
            var rollingScheduled = 0
            var rollingCompleted = 0
            for (cursor in windowStart..index) {
                rollingScheduled += rawDays[cursor].scheduledCount
                rollingCompleted += rawDays[cursor].completedCount
            }
            val rollingRate = if (rollingScheduled > 0) {
                (rollingCompleted.toFloat() / rollingScheduled.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            HabitTrendDay(
                epochDay = raw.epochDay,
                completedCount = raw.completedCount,
                scheduledCount = raw.scheduledCount,
                completionRate = raw.rate,
                rolling7DayRate = rollingRate
            )
        }

        val totalCompletions = rawDays.sumOf { it.completedCount }
        val totalScheduled = rawDays.sumOf { it.scheduledCount }
        val averagePercent = if (totalScheduled > 0) {
            ((totalCompletions.toFloat() / totalScheduled.toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }
        val activeDays = rawDays.count { it.completedCount > 0 }
        val bestDay = rawDays.filter { it.completedCount > 0 }
            .maxWithOrNull(compareBy<RawDay> { it.completedCount }.thenBy { it.epochDay })

        val trendDelta = if (rawDays.size >= 14) {
            val recent = rawDays.takeLast(7)
            val previous = rawDays.dropLast(7).takeLast(7)
            val recentScheduled = recent.sumOf { it.scheduledCount }
            val previousScheduled = previous.sumOf { it.scheduledCount }
            if (recentScheduled > 0 && previousScheduled > 0) {
                val recentPct = ((recent.sumOf { it.completedCount }.toFloat() / recentScheduled) * 100f).roundToInt()
                val prevPct = ((previous.sumOf { it.completedCount }.toFloat() / previousScheduled) * 100f).roundToInt()
                recentPct - prevPct
            } else {
                null
            }
        } else {
            null
        }

        return HabitTrendSummary(
            days = trendDays,
            averageCompletionPercent = averagePercent,
            totalCompletions = totalCompletions,
            activeDaysCount = activeDays,
            bestDayCount = bestDay?.completedCount ?: 0,
            bestDayEpochDay = bestDay?.epochDay,
            trendDeltaPercent = trendDelta,
            hasHabits = true
        )
    }
}

/**
 * Loads active habits and their completions for the last 30 days (plus period
 * lookback for flexible weekly/monthly habits) and computes [HabitTrendSummary].
 */
class BuildHabitTrend30DaysUseCase(
    private val habitRepo: HabitRepository
) {
    suspend operator fun invoke(
        todayEpochDay: Long = DateTimeUtils.today().toEpochDay(),
        windowDays: Int = HabitTrendCalculator.DEFAULT_WINDOW_DAYS
    ): HabitTrendSummary = coroutineScope {
        val safeWindow = windowDays.coerceAtLeast(1)
        val lookbackStart = todayEpochDay - (safeWindow - 1).toLong() - PERIOD_LOOKBACK_DAYS
        val habitsDeferred = async { habitRepo.observeAll().first() }
        val completionsDeferred = async {
            habitRepo.observeAllInRange(lookbackStart, todayEpochDay).first()
        }
        HabitTrendCalculator.compute(
            habits = habitsDeferred.await(),
            completions = completionsDeferred.await(),
            todayEpochDay = todayEpochDay,
            windowDays = safeWindow
        )
    }

    private companion object {
        /** Extra lookback days so flexible weekly/monthly schedules evaluate accurately on day 1. */
        const val PERIOD_LOOKBACK_DAYS = 31L
    }
}
