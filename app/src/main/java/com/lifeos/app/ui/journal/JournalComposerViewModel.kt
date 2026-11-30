package com.lifeos.app.ui.journal

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.location.LocationFailure
import com.lifeos.app.core.location.LocationOutcome
import com.lifeos.app.core.location.LocationProvider
import com.lifeos.app.core.media.AudioPlayback
import com.lifeos.app.core.media.AudioRecorder
import com.lifeos.app.core.media.PhotoImporter
import com.lifeos.app.core.media.PlaybackState
import com.lifeos.app.core.media.RecordingFailure
import com.lifeos.app.core.media.RecordingState
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.MediaStorage
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.data.repository.WeatherRepository
import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryAttachments
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.domain.model.DiaryWeather
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Active bottom tool sheet in the Journal writing studio. */
enum class JournalStudioSheet {
    NONE,
    STUDIO_STYLE,
    TAGS,
    INSERT_BLOCK,
    AI_COPILOT
}

/** Location fetch UI status. */
sealed interface JournalLocationStatus {
    data object Idle : JournalLocationStatus
    data object Loading : JournalLocationStatus
    data class Error(val message: String) : JournalLocationStatus
}

data class JournalComposerState(
    val entryId: String? = null,
    val title: String = "",
    val content: String = "",
    val moodKey: String? = DiaryMoods.DEFAULT.key,
    val tags: List<String> = emptyList(),
    val dateEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    val timeMinutes: Int = DateTimeUtils.nowMinutesOfDay(),
    val photos: List<DiaryAttachment.Photo> = emptyList(),
    val voiceNote: DiaryAttachment.VoiceNote? = null,
    val place: DiaryAttachment.Place? = null,
    val weather: DiaryWeather = DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NO_LOCATION),
    val stationery: JournalStationery = JournalStationery.COTTON,
    val paperPattern: JournalPaperPattern = JournalPaperPattern.RULED,
    val fontStyle: JournalFontStyle = JournalFontStyle.EDITORIAL,
    val recordingState: RecordingState = RecordingState.Idle,
    val playbackState: PlaybackState = PlaybackState.Idle,
    val locationStatus: JournalLocationStatus = JournalLocationStatus.Idle,
    val openSheet: JournalStudioSheet = JournalStudioSheet.NONE,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val hasUnsavedChanges: Boolean = false
) {
    val wordCount: Int
        get() = content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    val readingMinutes: Int
        get() = ((wordCount + 199) / 200).coerceAtLeast(if (wordCount > 0) 1 else 0)

    val canSave: Boolean
        get() = content.isNotBlank() && !isSaving && recordingState !is RecordingState.Recording
}

class JournalComposerViewModel(
    private val diaryRepository: DiaryRepository,
    private val photoImporter: PhotoImporter,
    private val audioRecorder: AudioRecorder,
    private val audioPlayback: AudioPlayback,
    private val locationProvider: LocationProvider,
    private val weatherRepository: WeatherRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    initialEntryId: String? = null,
    initialEpochDay: Long = DateTimeUtils.today().toEpochDay(),
    initialPrompt: String? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        JournalComposerState(
            entryId = initialEntryId,
            title = if (initialPrompt != null) initialPrompt else "",
            dateEpochDay = initialEpochDay,
            timeMinutes = DateTimeUtils.nowMinutesOfDay(),
            isLoading = initialEntryId != null
        )
    )
    val state: StateFlow<JournalComposerState> = _state.asStateFlow()

    /** Track files created during this session so discarding cleans them up cleanly. */
    private val sessionAddedMediaPaths = mutableSetOf<String>()
    private var recordingTickerJob: Job? = null

    init {
        viewModelScope.launch {
            audioPlayback.state.collect { playback ->
                _state.update { it.copy(playbackState = playback) }
            }
        }
        if (initialEntryId != null) {
            loadExistingEntry(initialEntryId)
        }
    }

    private fun loadExistingEntry(entryId: String) {
        viewModelScope.launch {
            val row = diaryRepository.getById(entryId)
            if (row == null) {
                _state.update { it.copy(isLoading = false, errorMessage = "Entry not found.") }
                return@launch
            }
            val attachments = DiaryAttachments.decode(row.attachmentsJson)
            val place = DiaryAttachments.place(attachments)
            val tags = row.tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            _state.update {
                it.copy(
                    entryId = row.id,
                    title = row.title.orEmpty(),
                    content = row.content,
                    moodKey = row.mood,
                    tags = tags,
                    dateEpochDay = row.dateEpochDay,
                    timeMinutes = row.timeMinutes,
                    photos = DiaryAttachments.photos(attachments),
                    voiceNote = DiaryAttachments.voiceNote(attachments),
                    place = place,
                    stationery = JournalStationery.fromKey(DiaryAttachments.themeStyle(attachments)?.key),
                    isLoading = false,
                    hasUnsavedChanges = false
                )
            }
            if (place != null) {
                fetchWeatherForPlace(place)
            }
        }
    }

    fun onTitleChange(value: String) {
        _state.update {
            it.copy(
                title = value.take(MAX_TITLE_LENGTH),
                hasUnsavedChanges = true,
                errorMessage = null
            )
        }
    }

    fun onContentChange(value: String) {
        _state.update {
            it.copy(
                content = value.take(MAX_CONTENT_LENGTH),
                hasUnsavedChanges = true,
                errorMessage = null
            )
        }
    }

    fun onMoodSelect(moodKey: String?) {
        _state.update { current ->
            val next = if (current.moodKey == moodKey) null else moodKey
            current.copy(moodKey = next, hasUnsavedChanges = true)
        }
    }

    fun onDateChange(epochDay: Long) {
        _state.update { it.copy(dateEpochDay = epochDay, hasUnsavedChanges = true) }
    }

    fun onTimeChange(minutesOfDay: Int) {
        _state.update { it.copy(timeMinutes = minutesOfDay.coerceIn(0, 1439), hasUnsavedChanges = true) }
    }

    fun onStationerySelect(stationery: JournalStationery) {
        _state.update { it.copy(stationery = stationery, hasUnsavedChanges = true) }
    }

    fun onPaperPatternSelect(pattern: JournalPaperPattern) {
        _state.update { it.copy(paperPattern = pattern) }
    }

    fun onFontStyleSelect(fontStyle: JournalFontStyle) {
        _state.update { it.copy(fontStyle = fontStyle) }
    }

    fun toggleSheet(sheet: JournalStudioSheet) {
        _state.update { current ->
            current.copy(openSheet = if (current.openSheet == sheet) JournalStudioSheet.NONE else sheet)
        }
    }

    fun dismissSheet() {
        _state.update { it.copy(openSheet = JournalStudioSheet.NONE) }
    }

    fun addTag(raw: String) {
        val cleaned = raw.trim().removePrefix("#").take(24)
        if (cleaned.isBlank()) return
        _state.update { current ->
            if (current.tags.any { it.equals(cleaned, ignoreCase = true) } || current.tags.size >= MAX_TAGS) {
                current
            } else {
                current.copy(tags = current.tags + cleaned, hasUnsavedChanges = true)
            }
        }
    }

    fun removeTag(tag: String) {
        _state.update { current ->
            current.copy(tags = current.tags.filterNot { it == tag }, hasUnsavedChanges = true)
        }
    }

    fun insertBlockSnippet(snippet: String) {
        _state.update { current ->
            val prefix = if (current.content.isEmpty() || current.content.endsWith("\n")) "" else "\n"
            val updated = (current.content + prefix + snippet).take(MAX_CONTENT_LENGTH)
            current.copy(
                content = updated,
                hasUnsavedChanges = true,
                openSheet = JournalStudioSheet.NONE
            )
        }
    }

    fun importPhoto(uri: Uri) {
        if (_state.value.photos.size >= MAX_PHOTOS) {
            _state.update { it.copy(errorMessage = "You can attach up to $MAX_PHOTOS photos per page.") }
            return
        }
        viewModelScope.launch {
            val imported = withContext(ioDispatcher) { photoImporter.import(uri) }
            if (imported == null) {
                _state.update { it.copy(errorMessage = "Could not import the selected photo.") }
            } else {
                sessionAddedMediaPaths += imported.filePath
                _state.update { current ->
                    current.copy(
                        photos = current.photos + imported,
                        hasUnsavedChanges = true,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun removePhoto(filePath: String) {
        _state.update { current ->
            current.copy(
                photos = current.photos.filterNot { it.filePath == filePath },
                hasUnsavedChanges = true
            )
        }
        if (sessionAddedMediaPaths.remove(filePath)) {
            viewModelScope.launch(ioDispatcher) { MediaStorage.deleteIfExists(filePath) }
        }
    }

    fun startVoiceRecording() {
        audioPlayback.stop()
        val result = audioRecorder.start()
        _state.update { it.copy(recordingState = result, errorMessage = null) }
        if (result is RecordingState.Recording) {
            recordingTickerJob?.cancel()
            recordingTickerJob = viewModelScope.launch {
                while (isActive && audioRecorder.isRecording()) {
                    delay(100L)
                    _state.update { it.copy(recordingState = audioRecorder.tick()) }
                }
            }
        } else if (result is RecordingState.Failure) {
            _state.update { it.copy(errorMessage = "Microphone could not start recording.") }
        }
    }

    fun stopVoiceRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        when (val result = audioRecorder.stop()) {
            is RecordingState.Finished -> {
                val previous = _state.value.voiceNote?.filePath
                sessionAddedMediaPaths += result.filePath
                _state.update {
                    it.copy(
                        voiceNote = DiaryAttachment.VoiceNote(
                            filePath = result.filePath,
                            durationMillis = result.durationMillis
                        ),
                        recordingState = RecordingState.Idle,
                        hasUnsavedChanges = true,
                        errorMessage = null
                    )
                }
                if (previous != null && sessionAddedMediaPaths.remove(previous)) {
                    viewModelScope.launch(ioDispatcher) { MediaStorage.deleteIfExists(previous) }
                }
            }
            is RecordingState.Failure -> {
                val msg = when (result.reason) {
                    RecordingFailure.TOO_SHORT -> "Hold a bit longer — voice memos need at least 1 second."
                    else -> "Recording could not be saved."
                }
                _state.update { it.copy(recordingState = RecordingState.Idle, errorMessage = msg) }
            }
            else -> _state.update { it.copy(recordingState = RecordingState.Idle) }
        }
    }

    fun cancelVoiceRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        audioRecorder.cancel()
        _state.update { it.copy(recordingState = RecordingState.Idle) }
    }

    fun toggleVoicePlayback() {
        val path = _state.value.voiceNote?.filePath ?: return
        audioPlayback.toggle(path)
    }

    fun removeVoiceNote() {
        audioPlayback.stop()
        val existingPath = _state.value.voiceNote?.filePath
        _state.update { it.copy(voiceNote = null, hasUnsavedChanges = true) }
        if (existingPath != null && sessionAddedMediaPaths.remove(existingPath)) {
            viewModelScope.launch(ioDispatcher) { MediaStorage.deleteIfExists(existingPath) }
        }
    }

    fun attachCurrentLocation() {
        viewModelScope.launch {
            _state.update { it.copy(locationStatus = JournalLocationStatus.Loading, errorMessage = null) }
            when (val outcome = locationProvider.currentPlace()) {
                is LocationOutcome.Success -> {
                    _state.update {
                        it.copy(
                            place = outcome.place,
                            locationStatus = JournalLocationStatus.Idle,
                            hasUnsavedChanges = true
                        )
                    }
                    fetchWeatherForPlace(outcome.place)
                }
                is LocationOutcome.Failure -> {
                    val message = when (outcome.reason) {
                        LocationFailure.PERMISSION_DENIED -> "Location permission was denied."
                        LocationFailure.PROVIDERS_DISABLED -> "Turn on device location to stamp your place."
                        LocationFailure.NO_PROVIDER -> "No location provider is available on this device."
                        LocationFailure.NO_FIX -> "Could not get a location fix right now."
                    }
                    _state.update { it.copy(locationStatus = JournalLocationStatus.Error(message)) }
                }
            }
        }
    }

    fun removeLocation() {
        _state.update {
            it.copy(
                place = null,
                weather = DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NO_LOCATION),
                locationStatus = JournalLocationStatus.Idle,
                hasUnsavedChanges = true
            )
        }
    }

    private fun fetchWeatherForPlace(place: DiaryAttachment.Place) {
        viewModelScope.launch {
            val live = weatherRepository.weatherFor(place)
            _state.update { it.copy(weather = live) }
        }
    }

    fun save() {
        val current = _state.value
        if (!current.canSave) return

        val attachments = buildList<DiaryAttachment> {
            addAll(current.photos)
            current.voiceNote?.let { add(it) }
            current.place?.let { add(it) }
            if (current.stationery != JournalStationery.COTTON) {
                add(DiaryAttachment.ThemeStyle(current.stationery.key))
            }
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                val cleanTitle = current.title.trim().takeIf { it.isNotEmpty() }
                val cleanContent = current.content.trim()
                if (current.entryId == null) {
                    diaryRepository.createEntry(
                        title = cleanTitle,
                        content = cleanContent,
                        mood = current.moodKey,
                        tags = current.tags,
                        dateEpochDay = current.dateEpochDay,
                        timeMinutes = current.timeMinutes,
                        attachments = attachments
                    )
                } else {
                    diaryRepository.updateEntry(
                        id = current.entryId,
                        title = cleanTitle,
                        content = cleanContent,
                        mood = current.moodKey,
                        tags = current.tags,
                        dateEpochDay = current.dateEpochDay,
                        timeMinutes = current.timeMinutes,
                        attachments = attachments
                    )
                }
            }.onSuccess {
                sessionAddedMediaPaths.clear()
                _state.update { it.copy(isSaving = false, isSaved = true, hasUnsavedChanges = false) }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Could not save this journal page."
                    )
                }
            }
        }
    }

    fun discardUnsavedMedia() {
        cancelVoiceRecording()
        audioPlayback.release()
        val toClean = sessionAddedMediaPaths.toList()
        sessionAddedMediaPaths.clear()
        if (toClean.isNotEmpty()) {
            viewModelScope.launch(ioDispatcher) {
                toClean.forEach { MediaStorage.deleteIfExists(it) }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        audioRecorder.cancel()
        audioPlayback.release()
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CONTENT_LENGTH = 10_000
        const val MAX_PHOTOS = 6
        const val MAX_TAGS = 10
    }
}
