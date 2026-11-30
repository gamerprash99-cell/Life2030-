package com.lifeos.app.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.domain.intelligence.DiaryQuestion
import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryAttachments
import com.lifeos.app.domain.usecase.GetDiaryInsightsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Feed scope modes on the rebuilt Journal home screen. */
enum class JournalFeedMode(val label: String) {
    ALL("All Pages"),
    DAY("By Day"),
    FAVORITES("Starred")
}

/** UI projection of a persisted DiaryEntity with decoded attachments and word count. */
data class JournalEntryCardModel(
    val id: String,
    val title: String?,
    val content: String,
    val moodKey: String?,
    val tags: List<String>,
    val dateEpochDay: Long,
    val timeMinutes: Int,
    val isFavorite: Boolean,
    val photos: List<DiaryAttachment.Photo>,
    val voiceNote: DiaryAttachment.VoiceNote?,
    val place: DiaryAttachment.Place?,
    val stationery: JournalStationery,
    val wordCount: Int
)

fun DiaryEntity.toJournalCardModel(): JournalEntryCardModel {
    val decoded = DiaryAttachments.decode(attachmentsJson)
    val words = content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    val tagList = tagsCsv.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return JournalEntryCardModel(
        id = id,
        title = title?.takeIf { it.isNotBlank() },
        content = content,
        moodKey = mood?.takeIf { it.isNotBlank() },
        tags = tagList,
        dateEpochDay = dateEpochDay,
        timeMinutes = timeMinutes,
        isFavorite = isFavorite,
        photos = DiaryAttachments.photos(decoded),
        voiceNote = DiaryAttachments.voiceNote(decoded),
        place = DiaryAttachments.place(decoded),
        stationery = JournalStationery.fromKey(DiaryAttachments.themeStyle(decoded)?.key),
        wordCount = words
    )
}

/** Active composer modal target on JournalHomeScreen. */
sealed interface ActiveComposerTarget {
    data class NewEntry(
        val epochDay: Long,
        val initialPrompt: String? = null
    ) : ActiveComposerTarget

    data class EditEntry(val entryId: String) : ActiveComposerTarget
}

data class JournalHomeUiState(
    val feedMode: JournalFeedMode = JournalFeedMode.ALL,
    val selectedDay: Long = DateTimeUtils.today().toEpochDay(),
    val todayEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    val selectedMoodKey: String? = null,
    val allEntries: List<JournalEntryCardModel> = emptyList(),
    val visibleEntries: List<JournalEntryCardModel> = emptyList(),
    val daysWithEntries: Set<Long> = emptySet(),
    val streakDays: Int = 0,
    val totalWords: Int = 0,
    val reflectionPrompt: DiaryQuestion = DiaryQuestion.forDay(DateTimeUtils.today().toEpochDay()),
    val activeComposer: ActiveComposerTarget? = null,
    val pendingDeleteId: String? = null,
    val isLoaded: Boolean = false
)

class JournalViewModel(
    private val diaryRepository: DiaryRepository,
    private val getDiaryInsightsUseCase: GetDiaryInsightsUseCase,
    private val todayProvider: () -> Long = { DateTimeUtils.today().toEpochDay() }
) : ViewModel() {

    private val feedMode = MutableStateFlow(JournalFeedMode.ALL)
    private val selectedDay = MutableStateFlow(todayProvider())
    private val selectedMoodKey = MutableStateFlow<String?>(null)
    private val activeComposer = MutableStateFlow<ActiveComposerTarget?>(null)
    private val pendingDeleteId = MutableStateFlow<String?>(null)
    private val streakDays = MutableStateFlow(0)
    private val reflectionPrompt = MutableStateFlow(DiaryQuestion.forDay(todayProvider()))

    private data class FilterControls(
        val mode: JournalFeedMode,
        val day: Long,
        val moodKey: String?,
        val composer: ActiveComposerTarget?,
        val deleteId: String?
    )

    private val filterControls = combine(
        feedMode,
        selectedDay,
        selectedMoodKey,
        activeComposer,
        pendingDeleteId
    ) { mode, day, mood, composer, deleteId ->
        FilterControls(mode, day, mood, composer, deleteId)
    }

    val uiState: StateFlow<JournalHomeUiState> = combine(
        diaryRepository.observeAll(),
        filterControls,
        streakDays,
        reflectionPrompt
    ) { entities, controls, streak, prompt ->
        val today = todayProvider()
        val mapped = entities
            .sortedWith(compareByDescending<DiaryEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes })
            .map { it.toJournalCardModel() }

        val days = mapped.map { it.dateEpochDay }.toSet()
        val totalWords = mapped.sumOf { it.wordCount }

        val scoped = when (controls.mode) {
            JournalFeedMode.ALL -> mapped
            JournalFeedMode.DAY -> mapped.filter { it.dateEpochDay == controls.day }
            JournalFeedMode.FAVORITES -> mapped.filter { it.isFavorite }
        }
        val filtered = if (controls.moodKey != null) {
            scoped.filter { it.moodKey.equals(controls.moodKey, ignoreCase = true) }
        } else {
            scoped
        }

        JournalHomeUiState(
            feedMode = controls.mode,
            selectedDay = controls.day,
            todayEpochDay = today,
            selectedMoodKey = controls.moodKey,
            allEntries = mapped,
            visibleEntries = filtered,
            daysWithEntries = days,
            streakDays = streak,
            totalWords = totalWords,
            reflectionPrompt = prompt,
            activeComposer = controls.composer,
            pendingDeleteId = controls.deleteId,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JournalHomeUiState(
            selectedDay = todayProvider(),
            todayEpochDay = todayProvider()
        )
    )

    init {
        refreshInsightsSummary()
    }

    fun refreshInsightsSummary() {
        viewModelScope.launch {
            runCatching { getDiaryInsightsUseCase() }.onSuccess { result ->
                streakDays.value = result.streak.currentLength
                reflectionPrompt.value = result.insights.question
            }
        }
    }

    fun selectFeedMode(mode: JournalFeedMode) {
        feedMode.value = mode
    }

    fun selectDay(epochDay: Long) {
        selectedDay.value = epochDay
        feedMode.value = JournalFeedMode.DAY
    }

    fun jumpToToday() {
        selectedDay.value = todayProvider()
    }

    fun toggleMoodFilter(moodKey: String?) {
        selectedMoodKey.update { current -> if (current == moodKey) null else moodKey }
    }

    fun openNewEntry(prompt: String? = null) {
        val targetDay = if (feedMode.value == JournalFeedMode.DAY) selectedDay.value else todayProvider()
        activeComposer.value = ActiveComposerTarget.NewEntry(epochDay = targetDay, initialPrompt = prompt)
    }

    fun openEditEntry(entryId: String) {
        activeComposer.value = ActiveComposerTarget.EditEntry(entryId)
    }

    fun closeComposer(didSave: Boolean = false) {
        activeComposer.value = null
        if (didSave) refreshInsightsSummary()
    }

    fun toggleFavorite(entryId: String) {
        viewModelScope.launch {
            diaryRepository.toggleFavorite(entryId)
        }
    }

    fun requestDelete(entryId: String) {
        pendingDeleteId.value = entryId
    }

    fun dismissDelete() {
        pendingDeleteId.value = null
    }

    fun confirmDelete() {
        val id = pendingDeleteId.value ?: return
        pendingDeleteId.value = null
        viewModelScope.launch {
            diaryRepository.delete(id)
            refreshInsightsSummary()
        }
    }
}
