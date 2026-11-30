package com.lifeos.app

import com.lifeos.app.core.ai.OfflineSmartCommandParser
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.TaskPriority
import com.lifeos.app.domain.usecase.GetOnThisDayMemoryUseCase
import com.lifeos.app.ui.theme.AppThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HybridAiAndRedesignTests {

    private val fixedNow = LocalDateTime.of(2026, 6, 15, 10, 0) // Monday 10:00 AM
    private val fixedZone = ZoneId.of("UTC")

    // ── OfflineSmartCommandParser: Tasks & Reminders ─────────────────────────

    @Test
    fun parsesTomorrowWithExplicitEveningTime() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "Remind me to call dentist tomorrow at 7:30pm",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.CreateTask)
        val task = result as SmartCommand.CreateTask
        assertEquals("Call dentist", task.title)
        assertEquals(LocalDate.of(2026, 6, 16).toEpochDay(), task.dueDateEpochDay)
        assertEquals(19 * 60 + 30, task.dueTimeMinutes)
        assertNotNull(task.reminderEpochMillis)
    }

    @Test
    fun parsesRelativeMinutesAndUrgentPriority() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "Urgent remind me to take medicine in 30 minutes",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.CreateTask)
        val task = result as SmartCommand.CreateTask
        assertEquals(TaskPriority.HIGH, task.priority)
        assertEquals(10 * 60 + 30, task.dueTimeMinutes)
        assertEquals(LocalDate.of(2026, 6, 15).toEpochDay(), task.dueDateEpochDay)
        assertNotNull(task.reminderEpochMillis)
    }

    @Test
    fun parsesDailyRepeatingTask() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "Remind me to drink water every day at 8am",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.CreateTask)
        val task = result as SmartCommand.CreateTask
        assertEquals(RepeatRule.DAILY, task.repeatRule)
        assertEquals(ReminderRepeatType.DAILY, task.reminderRepeatType)
        assertEquals(8 * 60, task.dueTimeMinutes)
    }

    // ── OfflineSmartCommandParser: Expenses ──────────────────────────────────

    @Test
    fun parsesNaturalLanguageExpense() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "Spent 450 on coffee with Priya",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.LogExpense)
        val exp = result as SmartCommand.LogExpense
        assertEquals(450.0, exp.amount, 0.001)
        assertEquals("Food", exp.category)
        assertEquals("Coffee with Priya", exp.merchant)
    }

    @Test
    fun parsesCurrencyPrefixedExpense() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "₹1200 uber airport ride",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.LogExpense)
        val exp = result as SmartCommand.LogExpense
        assertEquals(1200.0, exp.amount, 0.001)
        assertEquals("Transport", exp.category)
    }

    // ── OfflineSmartCommandParser: Companion & Diary Helpers ─────────────────

    @Test
    fun routesConversationalPromptToCompanion() {
        val result = OfflineSmartCommandParser.parse(
            rawInput = "Help me reflect on a stressful week at work?",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(result is SmartCommand.AskCompanion)
    }

    @Test
    fun suggestsRelevantHashtagsForDiaryEntry() {
        val tags = OfflineSmartCommandParser.suggestDiaryHashtags(
            text = "Morning Run. Finished a 5k workout and felt grateful after coffee with family.",
            moodKey = "happy"
        )
        assertTrue(tags.isNotEmpty())
        assertTrue(tags.any { it in listOf("fitness", "gratitude", "family", "morning", "happy") })
    }

    @Test
    fun extractsTasksFromDiaryProse() {
        val tasks = OfflineSmartCommandParser.extractTasksFromDiaryText(
            body = "Great meeting today. I need to send the invoice tomorrow at 11am. Also remind me to buy milk tonight.",
            now = fixedNow,
            zone = fixedZone
        )
        assertTrue(tasks.isNotEmpty())
        assertTrue(tasks.any { it.title.contains("invoice", ignoreCase = true) || it.title.contains("milk", ignoreCase = true) })
    }

    // ── GetOnThisDayMemoryUseCase ────────────────────────────────────────────

    @Test
    fun onThisDayReturnsNullWhenNoPastEntriesExist() {
        val today = LocalDate.of(2026, 6, 15)
        val todayEntry = sampleDiary("1", today.toEpochDay(), "Wrote today")
        assertNull(GetOnThisDayMemoryUseCase.selectBestMemory(emptyList(), today))
        assertNull(GetOnThisDayMemoryUseCase.selectBestMemory(listOf(todayEntry), today))
    }

    @Test
    fun onThisDayPrefersOneYearAnniversaryOverRecentMemory() {
        val today = LocalDate.of(2026, 6, 15)
        val lastWeek = sampleDiary("w1", today.minusWeeks(1).toEpochDay(), "Last week memory")
        val lastYear = sampleDiary("y1", today.minusYears(1).toEpochDay(), "One year ago memory", title = "Summer trip")

        val memory = GetOnThisDayMemoryUseCase.selectBestMemory(listOf(lastWeek, lastYear), today)
        assertNotNull(memory)
        assertEquals("y1", memory!!.entryId)
        assertEquals("1 year ago", memory.badgeLabel)
        assertEquals("Summer trip", memory.title)
    }

    @Test
    fun onThisDayFallsBackToOlderMemoryAtLeastThreeDaysOld() {
        val today = LocalDate.of(2026, 6, 15)
        val twoDaysAgo = sampleDiary("d2", today.minusDays(2).toEpochDay(), "Too recent")
        val tenDaysAgo = sampleDiary("d10", today.minusDays(10).toEpochDay(), "Quiet evening walk by the lake")

        val memory = GetOnThisDayMemoryUseCase.selectBestMemory(listOf(twoDaysAgo, tenDaysAgo), today)
        assertNotNull(memory)
        assertEquals("d10", memory!!.entryId)
    }

    // ── AppThemePalette ──────────────────────────────────────────────────────

    @Test
    fun themePaletteResolvesAllPalettesAndFallsBackSafely() {
        assertEquals(AppThemePalette.SLATE_COBALT, AppThemePalette.fromKey("SLATE_COBALT"))
        assertEquals(AppThemePalette.MONOCHROME_EMBER, AppThemePalette.fromKey("monochrome_ember"))
        assertEquals(AppThemePalette.OCEAN_MINT, AppThemePalette.fromKey("ocean_mint"))
        assertEquals(AppThemePalette.OBSIDIAN_GOLD, AppThemePalette.fromKey("OBSIDIAN_GOLD"))
        assertEquals(AppThemePalette.SLATE_COBALT, AppThemePalette.fromKey("unknown_legacy_value"))
        assertEquals(AppThemePalette.SLATE_COBALT, AppThemePalette.fromKey(null))
    }

    private fun sampleDiary(
        id: String,
        epochDay: Long,
        content: String,
        title: String? = null
    ) = DiaryEntity(
        id = id,
        dateEpochDay = epochDay,
        timeMinutes = 540,
        title = title,
        content = content,
        mood = "calm",
        tagsCsv = "reflection",
        isFavorite = false,
        attachmentsJson = "[]",
        createdAt = 1_000L,
        updatedAt = 1_000L
    )
}
