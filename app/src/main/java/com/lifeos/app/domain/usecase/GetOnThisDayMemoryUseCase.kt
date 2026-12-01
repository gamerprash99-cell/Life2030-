package com.lifeos.app.domain.usecase

import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.domain.model.DiaryAttachments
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
    val moodKey: String?,
    val yearsAgo: Int = 0,
    val year: Int = 0,
    val photoPath: String? = null,
    val tags: List<String> = emptyList()
)

/**
 * Queries the Room database (via [DiaryRepository.observeOnThisDayEntries]) for
 * diary entries written on today's calendar month & day across previous years,
 * presenting them newest-year first for the main dashboard carousel.
 */
class GetOnThisDayMemoryUseCase(
    private val diaryRepository: DiaryRepository
) {
    /**
     * Reactive stream of all diary entries written on today's month & day
     * in previous years, ordered newest-year first.
     */
    fun observeMemories(today: LocalDate = LocalDate.now()): Flow<List<OnThisDayMemory>> =
        diaryRepository.observeOnThisDayEntries(today).map { entries ->
            mapPreviousYearEntries(entries, today)
        }

    /** Single-memory convenience accessor kept for backward compatibility. */
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<OnThisDayMemory?> =
        diaryRepository.observeAll().map { entries ->
            selectBestMemory(entries, today)
        }

    companion object {
        fun mapPreviousYearEntries(
            entries: List<DiaryEntity>,
            today: LocalDate = LocalDate.now()
        ): List<OnThisDayMemory> {
            if (entries.isEmpty()) return emptyList()
            return entries
                .asSequence()
                .mapNotNull { entry ->
                    val entryDate = LocalDate.ofEpochDay(entry.dateEpochDay)
                    val yearsAgo = today.year - entryDate.year
                    if (yearsAgo <= 0 ||
                        entryDate.monthValue != today.monthValue ||
                        entryDate.dayOfMonth != today.dayOfMonth
                    ) {
                        null
                    } else {
                        val badge = if (yearsAgo == 1) "1 year ago" else "$yearsAgo years ago"
                        entry.toMemory(badge = badge, yearsAgo = yearsAgo, year = entryDate.year)
                    }
                }
                .sortedWith(compareBy<OnThisDayMemory> { it.yearsAgo }.thenByDescending { it.entryId })
                .toList()
        }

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
                    val d = LocalDate.ofEpochDay(match.dateEpochDay)
                    return match.toMemory(
                        badge = label,
                        yearsAgo = (today.year - d.year).coerceAtLeast(0),
                        year = d.year
                    )
                }
            }

            // Soft fallback: any entry at least 3 days old (preferring favorites or richer notes)
            val older = pastEntries
                .filter { todayEpoch - it.dateEpochDay >= 3L }
                .sortedWith(compareByDescending<DiaryEntity> { it.isFavorite }.thenByDescending { it.content.length })
                .firstOrNull()
                ?: return null

            val olderDate = LocalDate.ofEpochDay(older.dateEpochDay)
            val daysAgo = ChronoUnit.DAYS.between(olderDate, today)
            val label = when {
                daysAgo >= 365 -> "${daysAgo / 365}y ago"
                daysAgo >= 30 -> "${daysAgo / 30} mo ago"
                daysAgo >= 7 -> "${daysAgo / 7} wk ago"
                else -> "$daysAgo days ago"
            }
            return older.toMemory(
                badge = label,
                yearsAgo = (today.year - olderDate.year).coerceAtLeast(0),
                year = olderDate.year
            )
        }

        private fun DiaryEntity.toMemory(
            badge: String,
            yearsAgo: Int,
            year: Int
        ): OnThisDayMemory {
            val date = LocalDate.ofEpochDay(dateEpochDay)
            val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            val cleanBody = content.trim().replace(Regex("""\s+"""), " ")
            val displayTitle = title?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanBody.take(50).let { if (cleanBody.length > 50) "$it…" else it }.ifBlank { "Journal memory" }
            val excerpt = cleanBody.take(160).let { if (cleanBody.length > 160) "$it…" else it }
            val photoPath = runCatching {
                DiaryAttachments.photos(DiaryAttachments.decode(attachmentsJson)).firstOrNull()?.filePath
            }.getOrNull()
            val tags = tagsCsv.split(',')
                .map { it.trim().removePrefix("#") }
                .filter { it.isNotEmpty() }
                .take(3)

            return OnThisDayMemory(
                entryId = id,
                badgeLabel = badge,
                dateLabel = dateLabel,
                title = displayTitle,
                excerpt = excerpt,
                moodKey = mood,
                yearsAgo = yearsAgo,
                year = year,
                photoPath = photoPath,
                tags = tags
            )
        }
    }
}
