package com.lifeos.app.core.ai

import com.lifeos.app.data.db.entities.ReminderRepeatType
import com.lifeos.app.data.db.entities.RepeatRule
import com.lifeos.app.data.db.entities.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Structured action parsed from a natural-language sentence either offline
 * or via Gemini AI.
 */
sealed interface SmartCommand {
    data class CreateTask(
        val title: String,
        val dueDateEpochDay: Long,
        val dueTimeMinutes: Int?,
        val reminderEpochMillis: Long?,
        val reminderRepeatType: ReminderRepeatType = ReminderRepeatType.ONCE,
        val repeatRule: RepeatRule = RepeatRule.NONE,
        val priority: TaskPriority = TaskPriority.MEDIUM,
        val category: String? = null
    ) : SmartCommand {
        val summaryLabel: String
            get() {
                val today = LocalDate.now().toEpochDay()
                val dayPart = when (dueDateEpochDay) {
                    today -> "Today"
                    today + 1 -> "Tomorrow"
                    else -> LocalDate.ofEpochDay(dueDateEpochDay)
                        .format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
                }
                val timePart = dueTimeMinutes?.let { mins ->
                    val h24 = (mins / 60).coerceIn(0, 23)
                    val m = (mins % 60).coerceIn(0, 59)
                    val amPm = if (h24 >= 12) "PM" else "AM"
                    val h12 = when {
                        h24 == 0 -> 12
                        h24 > 12 -> h24 - 12
                        else -> h24
                    }
                    if (m == 0) "$h12 $amPm" else String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
                }
                val repeatPart = when (repeatRule) {
                    RepeatRule.DAILY -> "Daily"
                    RepeatRule.WEEKLY -> "Weekly"
                    RepeatRule.MONTHLY -> "Monthly"
                    RepeatRule.CUSTOM_DAYS -> "Repeating"
                    RepeatRule.NONE -> null
                }
                return listOfNotNull(title, dayPart, timePart, repeatPart).joinToString(" · ")
            }
    }

    data class LogExpense(
        val amount: Double,
        val category: String,
        val merchant: String?
    ) : SmartCommand

    data class AskCompanion(
        val prompt: String
    ) : SmartCommand
}

/**
 * Pure Kotlin, 100% offline natural-language parser for tasks, reminders,
 * exact alarm times, expenses, diary hashtags, and empathetic offline fallback
 * replies. Designed to run instantaneously with zero network dependency.
 */
object OfflineSmartCommandParser {

    private val EXPENSE_PREFIX = Regex(
        """^(?:spent|paid|expense|bought|cost)\s+(?:₹|rs\.?|inr|\$)?\s*(\d+(?:\.\d{1,2})?)\s*(?:(?:on|for|at)\s+(.+))?$""",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_FIRST_EXPENSE = Regex(
        """^(?:₹|rs\.?|inr)\s*(\d+(?:\.\d{1,2})?)\s+(?:(?:on|for|at)\s+)?(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val RELATIVE_MINUTES = Regex("""\bin\s+(\d{1,3})\s*(?:min|mins|minute|minutes)\b""", RegexOption.IGNORE_CASE)
    private val RELATIVE_HOURS = Regex("""\bin\s+(\d{1,2})\s*(?:hr|hrs|hour|hours)\b""", RegexOption.IGNORE_CASE)
    private val RELATIVE_DAYS = Regex("""\bin\s+(\d{1,2})\s*(?:day|days)\b""", RegexOption.IGNORE_CASE)
    private val EXPLICIT_TIME = Regex(
        """\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b|\bat\s+(\d{1,2}):(\d{2})\b""",
        RegexOption.IGNORE_CASE
    )
    private val REMINDER_TRIGGERS = listOf(
        "remind me to ",
        "remind me ",
        "set a reminder to ",
        "set reminder to ",
        "set reminder for ",
        "set reminder ",
        "reminder to ",
        "reminder: ",
        "reminder ",
        "add task to ",
        "add task ",
        "todo: ",
        "todo ",
        "task: ",
        "i need to ",
        "don't forget to ",
        "dont forget to "
    )

    fun parse(
        rawInput: String,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): SmartCommand {
        val text = rawInput.trim()
        if (text.isBlank()) return SmartCommand.AskCompanion("")

        // 1. Check for natural-language expense logging
        parseExpense(text)?.let { return it }

        // 2. Check for explicit task / reminder triggers or embedded date/time cues
        val lower = text.lowercase(Locale.getDefault())
        val hasExplicitTrigger = REMINDER_TRIGGERS.any { lower.startsWith(it) } ||
            lower.contains("remind me") ||
            lower.contains("set alarm") ||
            lower.contains("notify me")

        val hasDateCue = lower.contains("tomorrow") ||
            lower.contains("today") ||
            lower.contains("tonight") ||
            lower.contains("next week") ||
            RELATIVE_MINUTES.containsMatchIn(text) ||
            RELATIVE_HOURS.containsMatchIn(text) ||
            RELATIVE_DAYS.containsMatchIn(text) ||
            extractWeekday(lower) != null

        val hasTimeCue = EXPLICIT_TIME.containsMatchIn(text) ||
            lower.contains("morning") ||
            lower.contains("afternoon") ||
            lower.contains("evening") ||
            lower.contains("tonight")

        val looksLikeQuestion = text.endsWith("?") ||
            lower.startsWith("how ") ||
            lower.startsWith("what ") ||
            lower.startsWith("why ") ||
            lower.startsWith("help me ") ||
            lower.startsWith("can you ") ||
            lower.startsWith("write ")

        if (hasExplicitTrigger || ((hasDateCue || hasTimeCue) && !looksLikeQuestion)) {
            return parseTaskOrReminder(text, now, zone)
        }

        return SmartCommand.AskCompanion(text)
    }

    fun parseTaskOrReminder(
        rawInput: String,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): SmartCommand.CreateTask {
        var working = rawInput.trim()
        val lowerOriginal = working.lowercase(Locale.getDefault())

        // Strip leading reminder/task trigger phrase
        for (trigger in REMINDER_TRIGGERS) {
            if (working.lowercase(Locale.getDefault()).startsWith(trigger)) {
                working = working.substring(trigger.length).trim()
                break
            }
        }
        working = working.replace(Regex("""^(?:notify me to|notify me|set alarm for|set alarm to)\s+""", RegexOption.IGNORE_CASE), "").trim()

        var targetDate: LocalDate = now.toLocalDate()
        var targetTime: LocalTime? = null
        var repeatType = ReminderRepeatType.ONCE
        var repeatRule = RepeatRule.NONE

        // Repeat cadence
        when {
            lowerOriginal.contains("every day") || lowerOriginal.contains("everyday") || lowerOriginal.contains("daily") -> {
                repeatType = ReminderRepeatType.DAILY
                repeatRule = RepeatRule.DAILY
                working = working.replace(Regex("""\b(?:every\s+day|everyday|daily)\b""", RegexOption.IGNORE_CASE), "")
            }
            lowerOriginal.contains("every weekday") || lowerOriginal.contains("weekdays") -> {
                repeatType = ReminderRepeatType.WEEKDAYS
                repeatRule = RepeatRule.CUSTOM_DAYS
                working = working.replace(Regex("""\b(?:every\s+weekday|weekdays)\b""", RegexOption.IGNORE_CASE), "")
            }
            lowerOriginal.contains("every week") || lowerOriginal.contains("weekly") -> {
                repeatType = ReminderRepeatType.ONCE
                repeatRule = RepeatRule.WEEKLY
                working = working.replace(Regex("""\b(?:every\s+week|weekly)\b""", RegexOption.IGNORE_CASE), "")
            }
        }

        // Priority cues
        val priority = when {
            lowerOriginal.contains("urgent") || lowerOriginal.contains("important") || lowerOriginal.contains("high priority") || lowerOriginal.contains("asap") -> {
                working = working.replace(Regex("""\b(?:urgent|high\s+priority|asap)\b""", RegexOption.IGNORE_CASE), "")
                TaskPriority.HIGH
            }
            lowerOriginal.contains("low priority") || lowerOriginal.contains("whenever") -> {
                working = working.replace(Regex("""\b(?:low\s+priority)\b""", RegexOption.IGNORE_CASE), "")
                TaskPriority.LOW
            }
            else -> TaskPriority.MEDIUM
        }

        // Relative offsets (in X minutes / hours / days)
        val relMin = RELATIVE_MINUTES.find(working)
        val relHour = RELATIVE_HOURS.find(working)
        val relDay = RELATIVE_DAYS.find(working)

        when {
            relMin != null -> {
                val mins = relMin.groupValues[1].toLongOrNull() ?: 15L
                val dt = now.plusMinutes(mins)
                targetDate = dt.toLocalDate()
                targetTime = dt.toLocalTime().withSecond(0).withNano(0)
                working = working.removeRange(relMin.range)
            }
            relHour != null -> {
                val hrs = relHour.groupValues[1].toLongOrNull() ?: 1L
                val dt = now.plusHours(hrs)
                targetDate = dt.toLocalDate()
                targetTime = dt.toLocalTime().withSecond(0).withNano(0)
                working = working.removeRange(relHour.range)
            }
            relDay != null -> {
                val days = relDay.groupValues[1].toLongOrNull() ?: 1L
                targetDate = now.toLocalDate().plusDays(days)
                working = working.removeRange(relDay.range)
            }
        }

        // Named day cues
        val lowerWorking = working.lowercase(Locale.getDefault())
        when {
            Regex("""\btomorrow\b""").containsMatchIn(lowerWorking) -> {
                targetDate = now.toLocalDate().plusDays(1)
                working = working.replace(Regex("""\b(?:on\s+)?tomorrow\b""", RegexOption.IGNORE_CASE), "")
            }
            Regex("""\btonight\b""").containsMatchIn(lowerWorking) -> {
                targetDate = now.toLocalDate()
                if (targetTime == null) targetTime = LocalTime.of(20, 0)
                working = working.replace(Regex("""\btonight\b""", RegexOption.IGNORE_CASE), "")
            }
            Regex("""\btoday\b""").containsMatchIn(lowerWorking) -> {
                targetDate = now.toLocalDate()
                working = working.replace(Regex("""\btoday\b""", RegexOption.IGNORE_CASE), "")
            }
            Regex("""\bnext\s+week\b""").containsMatchIn(lowerWorking) -> {
                targetDate = now.toLocalDate().plusWeeks(1)
                working = working.replace(Regex("""\bnext\s+week\b""", RegexOption.IGNORE_CASE), "")
            }
            else -> {
                extractWeekday(lowerWorking)?.let { (dayOfWeek, token) ->
                    targetDate = now.toLocalDate().with(TemporalAdjusters.next(dayOfWeek))
                    working = working.replace(Regex("""\b(?:on\s+|next\s+)?$token\b""", RegexOption.IGNORE_CASE), "")
                }
            }
        }

        // Explicit clock times (e.g. "at 7pm", "7:30 am", "at 18:30")
        val timeMatch = EXPLICIT_TIME.find(working)
        if (timeMatch != null) {
            val h12 = timeMatch.groupValues[1].toIntOrNull()
            val m12 = timeMatch.groupValues[2].toIntOrNull() ?: 0
            val amPm = timeMatch.groupValues[3].lowercase(Locale.getDefault())
            val h24 = timeMatch.groupValues[4].toIntOrNull()
            val m24 = timeMatch.groupValues[5].toIntOrNull() ?: 0

            targetTime = when {
                h12 != null && h12 in 1..12 -> {
                    val hour24 = when {
                        amPm == "pm" && h12 != 12 -> h12 + 12
                        amPm == "am" && h12 == 12 -> 0
                        else -> h12
                    }
                    LocalTime.of(hour24, m12.coerceIn(0, 59))
                }
                h24 != null && h24 in 0..23 -> LocalTime.of(h24, m24.coerceIn(0, 59))
                else -> targetTime
            }
            working = working.removeRange(timeMatch.range)
        } else if (targetTime == null) {
            // Soft time-of-day hints
            when {
                Regex("""\b(?:in\s+the\s+)?morning\b""", RegexOption.IGNORE_CASE).containsMatchIn(working) -> {
                    targetTime = LocalTime.of(9, 0)
                    working = working.replace(Regex("""\b(?:in\s+the\s+)?morning\b""", RegexOption.IGNORE_CASE), "")
                }
                Regex("""\b(?:in\s+the\s+)?afternoon\b""", RegexOption.IGNORE_CASE).containsMatchIn(working) -> {
                    targetTime = LocalTime.of(14, 0)
                    working = working.replace(Regex("""\b(?:in\s+the\s+)?afternoon\b""", RegexOption.IGNORE_CASE), "")
                }
                Regex("""\b(?:in\s+the\s+)?evening\b""", RegexOption.IGNORE_CASE).containsMatchIn(working) -> {
                    targetTime = LocalTime.of(19, 0)
                    working = working.replace(Regex("""\b(?:in\s+the\s+)?evening\b""", RegexOption.IGNORE_CASE), "")
                }
            }
        }

        // If user explicitly asked for a reminder with a time that already passed today, bump to tomorrow
        val computedReminderMillis = targetTime?.let { t ->
            var dt = LocalDateTime.of(targetDate, t)
            if (!dt.isAfter(now) && targetDate == now.toLocalDate()) {
                dt = dt.plusDays(1)
                targetDate = dt.toLocalDate()
            }
            dt.atZone(zone).toInstant().toEpochMilli()
        }

        val cleanedTitle = working
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim(',', '.', '-', ':', ';')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            .ifBlank { rawInput.trim() }

        val category = inferCategory(cleanedTitle)

        return SmartCommand.CreateTask(
            title = cleanedTitle,
            dueDateEpochDay = targetDate.toEpochDay(),
            dueTimeMinutes = targetTime?.let { it.hour * 60 + it.minute },
            reminderEpochMillis = computedReminderMillis,
            reminderRepeatType = repeatType,
            repeatRule = repeatRule,
            priority = priority,
            category = category
        )
    }

    private fun parseExpense(text: String): SmartCommand.LogExpense? {
        val m1 = EXPENSE_PREFIX.matchEntire(text)
        val m2 = if (m1 == null) CURRENCY_FIRST_EXPENSE.matchEntire(text) else null
        val match = m1 ?: m2 ?: return null
        val amount = match.groupValues[1].toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
        val rawNote = match.groupValues.getOrNull(2)?.trim()?.takeIf { it.isNotBlank() }
        val category = inferExpenseCategory(rawNote.orEmpty())
        val merchant = rawNote?.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        return SmartCommand.LogExpense(amount = amount, category = category, merchant = merchant)
    }

    private fun extractWeekday(lower: String): Pair<DayOfWeek, String>? {
        val days = listOf(
            DayOfWeek.MONDAY to "monday",
            DayOfWeek.TUESDAY to "tuesday",
            DayOfWeek.WEDNESDAY to "wednesday",
            DayOfWeek.THURSDAY to "thursday",
            DayOfWeek.FRIDAY to "friday",
            DayOfWeek.SATURDAY to "saturday",
            DayOfWeek.SUNDAY to "sunday"
        )
        return days.firstOrNull { (_, name) -> Regex("""\b$name\b""").containsMatchIn(lower) }
    }

    private fun inferCategory(title: String): String? {
        val lower = title.lowercase(Locale.getDefault())
        return when {
            listOf("call", "mom", "dad", "friend", "family", "birthday", "dinner").any { it in lower } -> "Personal"
            listOf("pay", "bill", "rent", "bank", "tax", "invoice", "budget").any { it in lower } -> "Finance"
            listOf("gym", "run", "walk", "doctor", "dentist", "water", "medicine", "workout").any { it in lower } -> "Health"
            listOf("meeting", "report", "email", "client", "code", "deploy", "review", "work").any { it in lower } -> "Work"
            listOf("buy", "groceries", "milk", "order", "shop", "pickup").any { it in lower } -> "Errands"
            else -> null
        }
    }

    private fun inferExpenseCategory(note: String): String {
        val lower = note.lowercase(Locale.getDefault())
        return when {
            listOf("coffee", "lunch", "dinner", "breakfast", "food", "snack", "pizza", "tea", "restaurant", "cafe").any { it in lower } -> "Food"
            listOf("uber", "ola", "taxi", "cab", "metro", "bus", "fuel", "petrol", "gas", "flight", "train").any { it in lower } -> "Transport"
            listOf("grocer", "milk", "veg", "supermarket", "mart").any { it in lower } -> "Groceries"
            listOf("rent", "electric", "wifi", "internet", "water", "bill", "recharge").any { it in lower } -> "Bills"
            listOf("medicine", "pharmacy", "doctor", "gym", "clinic").any { it in lower } -> "Health"
            listOf("movie", "netflix", "spotify", "game", "concert").any { it in lower } -> "Entertainment"
            listOf("amazon", "clothes", "shoes", "shirt", "shop").any { it in lower } -> "Shopping"
            else -> "Other"
        }
    }

    /**
     * Suggests 3–6 clean hashtags offline from diary text and optional mood.
     * Returned strings do NOT include the leading `#` (matches DiaryTag storage).
     */
    fun suggestDiaryHashtags(text: String, moodKey: String? = null): List<String> {
        val lower = text.lowercase(Locale.getDefault())
        val tags = linkedSetOf<String>()

        val topicRules = listOf(
            "gratitude" to listOf("grateful", "thankful", "blessed", "appreciate", "lucky"),
            "family" to listOf("mom", "dad", "mother", "father", "sister", "brother", "family", "home", "parents"),
            "friends" to listOf("friend", "friends", "hangout", "catch up", "laughed"),
            "work" to listOf("work", "office", "meeting", "project", "deadline", "boss", "client", "career", "code"),
            "health" to listOf("gym", "workout", "run", "walk", "sleep", "tired", "energy", "yoga", "meditate"),
            "mindfulness" to listOf("calm", "peace", "breathe", "quiet", "slow", "stillness", "mindful"),
            "growth" to listOf("learned", "lesson", "mistake", "better", "improve", "goal", "focus", "habit"),
            "wins" to listOf("finished", "shipped", "achieved", "proud", "success", "completed", "milestone"),
            "travel" to listOf("trip", "flight", "beach", "mountain", "drive", "train", "explore", "sunset"),
            "food" to listOf("coffee", "cooked", "dinner", "lunch", "breakfast", "tea", "bake", "meal"),
            "creativity" to listOf("write", "music", "draw", "design", "idea", "book", "read", "art"),
            "finance" to listOf("money", "save", "budget", "spent", "salary", "invest", "bill"),
            "evening" to listOf("tonight", "evening", "bed", "night", "stars", "wind down"),
            "morning" to listOf("morning", "sunrise", "woke up", "early")
        )

        for ((tag, keywords) in topicRules) {
            if (keywords.any { kw -> lower.contains(kw) }) {
                tags.add(tag)
            }
        }

        // Also preserve any user-typed #hashtags already in the text
        Regex("""#([a-zA-Z0-9_]{2,20})""").findAll(text).forEach { match ->
            tags.add(match.groupValues[1].lowercase(Locale.getDefault()))
        }

        moodKey?.lowercase(Locale.getDefault())?.let { mood ->
            when {
                "happy" in mood -> tags.add("goodvibes")
                "calm" in mood -> tags.add("calm")
                "excited" in mood -> tags.add("energy")
                "sad" in mood -> tags.add("honest")
                "anxious" in mood || "stressed" in mood -> tags.add("letgo")
                "tired" in mood -> tags.add("rest")
            }
        }

        if (tags.isEmpty()) {
            tags.addAll(listOf("daily", "reflection", "journal"))
        } else if (tags.size < 3) {
            tags.add("reflection")
            if (tags.size < 3) tags.add("daily")
        }

        return tags.take(6).toList()
    }

    /**
     * Generates a thoughtful, grounded offline companion reply when the device
     * has no internet access or Gemini times out.
     */
    fun buildOfflineCompanionReply(
        userMessage: String,
        localStatsSummary: String
    ): String {
        val lower = userMessage.lowercase(Locale.getDefault())
        return when {
            listOf("stressed", "overwhelmed", "anxious", "tired", "hard day", "exhausted", "sad").any { it in lower } ->
                "That sounds heavy — you don't have to solve everything tonight. Want to write down just the one thing weighing on you most, and turn the rest into a gentle reminder for tomorrow?"

            listOf("happy", "great", "amazing", "excited", "proud", "good day", "grateful").any { it in lower } ->
                "Love hearing that. Capture a quick detail about what made today feel good — future you will love reading it in On This Day. Want me to suggest a few #hashtags or save a diary note?"

            listOf("diary", "journal", "write", "prompt", "stuck", "what should i write").any { it in lower } ->
                "Here's an easy starter for your page: \"Right now my mind keeps coming back to…\" — write two honest sentences without editing, and tap Suggest Hashtags when you're ready."

            listOf("summary", "how am i", "today", "progress", "stats", "week", "spend", "budget").any { it in lower } ->
                localStatsSummary.ifBlank { "I'm running in offline mode right now, so I can still parse tasks, set exact reminders, log expenses, and help outline your diary." }

            else ->
                "I'm in offline mode right now, so my replies are shorter — but I can still set tasks & exact reminders (try \"Remind me to call Mom tomorrow 7pm\"), log expenses, or suggest diary hashtags. What's on your mind?"
        }
    }

    /**
     * Extracts candidate task lines from a diary paragraph completely offline.
     */
    fun extractTasksFromDiaryText(
        body: String,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<SmartCommand.CreateTask> {
        val sentences = body.split(Regex("""[.!?\n]+"""))
            .map { it.trim() }
            .filter { it.length >= 6 }

        val cues = listOf("need to ", "have to ", "must ", "remember to ", "remind me to ", "tomorrow ", "don't forget to ", "should ")
        return sentences
            .filter { s ->
                val l = s.lowercase(Locale.getDefault())
                cues.any { l.contains(it) }
            }
            .take(3)
            .map { sentence ->
                val cleaned = sentence.replace(
                    Regex("""^(?:i\s+)?(?:really\s+)?(?:need to|have to|must|should|remember to|remind me to|don't forget to)\s+""", RegexOption.IGNORE_CASE),
                    ""
                )
                parseTaskOrReminder(cleaned, now, zone)
            }
    }
}
