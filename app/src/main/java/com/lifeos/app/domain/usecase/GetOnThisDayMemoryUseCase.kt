package com.lifeos.app.domain.usecase

import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.repository.DiaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class OnThisDayMemory(
    val entryId: String,
    val badgeLabel: String,
    val dateLabel: String,
    val title: String,
    val excerpt: String,
    val moodKey: String?
)

/**
 * Surfaces private historical journal memories from 1 year, 6 months, 1 month,
 * or 1 week ago — or falls back to a quiet past memory from an earlier date
 * when the user has historical entries. Returns null when no past entries exist.
 */
class GetOnThisDayMemoryUseCase(
    private val diaryRepository: DiaryRepository
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<OnThisDayMemory?> =
        diaryRepository.observeAll().map { entries ->
            selectBestMemory(entries, today)
        }

    companion object {
        fun selectBestMemory(
            entries: List<DiaryEntity>,
            today: LocalDate = LocalDate.now()
        ): OnThisDayMemory? {
            if (entries.isEmpty()) return null
            val todayEpoch = today.toEpochDay()
            val pastEntries = entries.filter { it.dateEpochDay < todayEpoch }
            if (pastEntries.isEmpty()) return null

            val exactMilestones = listOf(
                today.minusYears(1) to "1 year ago",
                today.minusMonths(6) to "6 months ago",
                today.minusMonths(1) to "1 month ago",
                today.minusWeeks(1) to "1 week ago"
            )

            for ((targetDate, label) in exactMilestones) {
                val match = pastEntries.firstOrNull { it.dateEpochDay == targetDate.toEpochDay() }
                if (match != null) {
                    return match.toMemory(label)
                }
            }

            // Soft fallback: any entry at least 3 days old (preferring favorites or richer notes)
            val older = pastEntries
                .filter { todayEpoch - it.dateEpochDay >= 3L }
                .sortedWith(compareByDescending<DiaryEntity> { it.isFavorite }.thenByDescending { it.content.length })
                .firstOrNull()
                ?: return null

            val daysAgo = ChronoUnit.DAYS.between(LocalDate.ofEpochDay(older.dateEpochDay), today)
            val label = when {
                daysAgo >= 365 -> "${daysAgo / 365}y ago"
                daysAgo >= 30 -> "${daysAgo / 30} mo ago"
                daysAgo >= 7 -> "${daysAgo / 7} wk ago"
                else -> "$daysAgo days ago"
            }
            return older.toMemory(label)
        }

        private fun DiaryEntity.toMemory(badge: String): OnThisDayMemory {
            val date = LocalDate.ofEpochDay(dateEpochDay)
            val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            val cleanBody = content.trim().replace(Regex("""\s+"""), " ")
            val displayTitle = title?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanBody.take(46).let { if (cleanBody.length > 46) "$it…" else it }.ifBlank { "Journal memory" }
            val excerpt = cleanBody.take(140).let { if (cleanBody.length > 140) "$it…" else it }
            return OnThisDayMemory(
                entryId = id,
                badgeLabel = badge,
                dateLabel = dateLabel,
                title = displayTitle,
                excerpt = excerpt,
                moodKey = mood
            )
        }
    }
}
