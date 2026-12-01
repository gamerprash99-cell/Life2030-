package com.lifeos.app.ui.journal

import android.net.Uri
import com.lifeos.app.core.location.LocationFailure
import com.lifeos.app.core.location.LocationOutcome
import com.lifeos.app.core.location.LocationProvider
import com.lifeos.app.core.media.AudioPlayback
import com.lifeos.app.core.media.AudioRecorder
import com.lifeos.app.core.media.PhotoImporter
import com.lifeos.app.core.media.PlaybackState
import com.lifeos.app.core.media.RecordingState
import com.lifeos.app.data.db.dao.DiaryDao
import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.data.repository.WeatherRepository
import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryAttachments
import com.lifeos.app.domain.model.DiaryWeather
import com.lifeos.app.domain.usecase.GetDiaryCalendarUseCase
import com.lifeos.app.domain.usecase.GetDiaryInsightsUseCase
import com.lifeos.app.domain.usecase.SearchDiaryEntriesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class JournalFeatureTests {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate.of(2026, 6, 15)
    private val fixedEpochDay = fixedToday.toEpochDay()

    private lateinit var fakeDao: InMemoryDiaryDao
    private lateinit var repository: DiaryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = InMemoryDiaryDao()
        repository = DiaryRepository(fakeDao, io = testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun journalViewModel_filtersByFeedModeMoodAndFavoriteAndDelete() = runTest(testDispatcher) {
        val idToday = repository.createEntry(
            title = "Morning Walk",
            content = "Sunlit path through the pines.",
            mood = "happy",
            tags = listOf("nature"),
            dateEpochDay = fixedEpochDay,
            timeMinutes = 480
        )
        val idYesterday = repository.createEntry(
            title = "Quiet Evening",
            content = "Tea and a good book by the window.",
            mood = "calm",
            tags = listOf("reading"),
            dateEpochDay = fixedEpochDay - 1,
            timeMinutes = 1200
        )
        repository.setFavorite(idYesterday, true)

        val vm = JournalViewModel(
            diaryRepository = repository,
            getDiaryInsightsUseCase = GetDiaryInsightsUseCase(repository, compute = testDispatcher) { fixedEpochDay },
            todayProvider = { fixedEpochDay }
        )
        val collector = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.visibleEntries.size)
        assertEquals(2, vm.uiState.value.daysWithEntries.size)

        // By Day scope
        vm.selectDay(fixedEpochDay)
        advanceUntilIdle()
        assertEquals(JournalFeedMode.DAY, vm.uiState.value.feedMode)
        assertEquals(listOf(idToday), vm.uiState.value.visibleEntries.map { it.id })

        // Favorites scope
        vm.selectFeedMode(JournalFeedMode.FAVORITES)
        advanceUntilIdle()
        assertEquals(listOf(idYesterday), vm.uiState.value.visibleEntries.map { it.id })

        // All scope + mood filter
        vm.selectFeedMode(JournalFeedMode.ALL)
        vm.toggleMoodFilter("happy")
        advanceUntilIdle()
        assertEquals(listOf(idToday), vm.uiState.value.visibleEntries.map { it.id })

        // Clear mood filter + delete entry
        vm.toggleMoodFilter("happy")
        vm.requestDelete(idToday)
        advanceUntilIdle()
        assertEquals(idToday, vm.uiState.value.pendingDeleteId)

        vm.confirmDelete()
        advanceUntilIdle()
        assertNull(vm.uiState.value.pendingDeleteId)
        assertEquals(listOf(idYesterday), vm.uiState.value.visibleEntries.map { it.id })

        collector.cancel()
    }

    @Test
    fun composerViewModel_createsAndEditsEntryWithStationeryTagsAndLocationWeather() = runTest(testDispatcher) {
        val fakePlace = DiaryAttachment.Place(latitude = 37.7749, longitude = -122.4194, placeName = "San Francisco, CA")
        val fakeWeather = DiaryWeather.Available(
            temperatureCelsius = 19.5,
            condition = "Clear sky",
            observedAtEpochMillis = 1_700_000_000_000L
        )
        val vm = JournalComposerViewModel(
            diaryRepository = repository,
            photoImporter = FakePhotoImporter(),
            audioRecorder = FakeAudioRecorder(),
            audioPlayback = FakeAudioPlayback(),
            locationProvider = FakeLocationProvider(LocationOutcome.Success(fakePlace, "San Francisco, CA")),
            weatherRepository = FakeWeatherRepository(fakeWeather),
            ioDispatcher = testDispatcher,
            initialEpochDay = fixedEpochDay
        )

        assertFalse(vm.state.value.canSave)
        vm.onTitleChange("Golden Hour")
        vm.onContentChange("Watched the fog roll over the hills while sketching notes.")
        vm.onMoodSelect("calm")
        vm.onStationerySelect(JournalStationery.SAGE)
        vm.addTag("#sketching")
        vm.attachCurrentLocation()
        advanceUntilIdle()

        assertTrue(vm.state.value.canSave)
        assertTrue(vm.state.value.hasUnsavedChanges)
        assertEquals(10, vm.state.value.wordCount)
        assertEquals(fakePlace, vm.state.value.place)
        assertEquals(fakeWeather, vm.state.value.weather)

        vm.save()
        advanceUntilIdle()

        assertTrue(vm.state.value.isSaved)
        assertFalse(vm.state.value.hasUnsavedChanges)

        val savedRows = fakeDao.getAll()
        assertEquals(1, savedRows.size)
        val saved = savedRows.first()
        assertEquals("Golden Hour", saved.title)
        assertEquals("sketching", saved.tagsCsv)
        val attachments = DiaryAttachments.decode(saved.attachmentsJson)
        assertEquals(JournalStationery.SAGE.key, DiaryAttachments.themeStyle(attachments)?.key)
        assertEquals("San Francisco, CA", DiaryAttachments.place(attachments)?.placeName)

        // Edit the saved entry
        val editVm = JournalComposerViewModel(
            diaryRepository = repository,
            photoImporter = FakePhotoImporter(),
            audioRecorder = FakeAudioRecorder(),
            audioPlayback = FakeAudioPlayback(),
            locationProvider = FakeLocationProvider(LocationOutcome.Failure(LocationFailure.NO_FIX)),
            weatherRepository = FakeWeatherRepository(fakeWeather),
            ioDispatcher = testDispatcher,
            initialEntryId = saved.id
        )
        advanceUntilIdle()

        assertEquals("Golden Hour", editVm.state.value.title)
        assertEquals(JournalStationery.SAGE, editVm.state.value.stationery)
        assertFalse(editVm.state.value.hasUnsavedChanges)

        editVm.insertBlockSnippet("— Evening reflection")
        editVm.save()
        advanceUntilIdle()

        val updated = repository.getById(saved.id)
        assertNotNull(updated)
        assertTrue(updated!!.content.contains("Evening reflection"))
    }

    @Test
    fun calendarViewModel_navigatesMonthsAndFiltersSelectedDay() = runTest(testDispatcher) {
        repository.createEntry(
            title = "June Page",
            content = "Mid-June reflection.",
            mood = "happy",
            tags = emptyList(),
            dateEpochDay = fixedEpochDay,
            timeMinutes = 600
        )
        val mayDay = LocalDate.of(2026, 5, 10).toEpochDay()
        repository.createEntry(
            title = "May Page",
            content = "Spring rain notes.",
            mood = "calm",
            tags = emptyList(),
            dateEpochDay = mayDay,
            timeMinutes = 540
        )

        val vm = JournalCalendarViewModel(
            getDiaryCalendarUseCase = GetDiaryCalendarUseCase(repository),
            todayProvider = { fixedToday }
        )
        advanceUntilIdle()

        assertEquals(2026, vm.state.value.year)
        assertEquals(6, vm.state.value.month)
        assertEquals(1, vm.state.value.selectedDayEntries.size)

        // Cannot advance past current month
        vm.nextMonth()
        advanceUntilIdle()
        assertEquals(6, vm.state.value.month)

        // Navigate back to May and select the May 10 entry
        vm.previousMonth()
        advanceUntilIdle()
        assertEquals(5, vm.state.value.month)
        vm.selectDay(mayDay)
        assertEquals(1, vm.state.value.selectedDayEntries.size)
        assertEquals("May Page", vm.state.value.selectedDayEntries.first().title)

        // Navigate forward to June again
        vm.nextMonth()
        advanceUntilIdle()
        assertEquals(6, vm.state.value.month)
    }

    @Test
    fun searchViewModel_matchesQueryAndMoodFilterAndClears() = runTest(testDispatcher) {
        repository.createEntry(
            title = "Espresso Notes",
            content = "Dialed in the morning roast.",
            mood = "happy",
            tags = listOf("coffee"),
            dateEpochDay = fixedEpochDay,
            timeMinutes = 450
        )
        repository.createEntry(
            title = "Rainy Espresso",
            content = "Quiet afternoon espresso during thunder.",
            mood = "calm",
            tags = listOf("rain"),
            dateEpochDay = fixedEpochDay - 1,
            timeMinutes = 900
        )

        val vm = JournalSearchViewModel(
            searchUseCase = SearchDiaryEntriesUseCase(repository),
            debounceMillis = 0L
        )

        vm.onQueryChange("espresso")
        advanceUntilIdle()
        assertEquals(2, vm.state.value.results.size)
        assertTrue(vm.state.value.hasSearched)

        vm.onMoodSelect("calm")
        advanceUntilIdle()
        assertEquals(1, vm.state.value.results.size)
        assertEquals("Rainy Espresso", vm.state.value.results.first().title)

        vm.clearQuery()
        assertEquals("", vm.state.value.query)
        assertTrue(vm.state.value.results.isEmpty())
        assertFalse(vm.state.value.hasSearched)
    }

    @Test
    fun insightsViewModel_computesStreakAndEntrySummary() = runTest(testDispatcher) {
        repository.createEntry(
            title = "Day 1",
            content = "First day writing.",
            mood = "happy",
            tags = listOf("focus"),
            dateEpochDay = fixedEpochDay - 1,
            timeMinutes = 500
        )
        repository.createEntry(
            title = "Day 2",
            content = "Second consecutive day.",
            mood = "calm",
            tags = listOf("focus", "gratitude"),
            dateEpochDay = fixedEpochDay,
            timeMinutes = 520
        )

        val vm = JournalInsightsViewModel(
            getDiaryInsightsUseCase = GetDiaryInsightsUseCase(repository, compute = testDispatcher) { fixedEpochDay }
        )
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(2, vm.state.value.insights?.statistics?.entryCount)
        assertEquals(2, vm.state.value.streak?.currentLength)
    }

    // ---- Lightweight Fakes -------------------------------------------------

    private class InMemoryDiaryDao : DiaryDao {
        private val rows = MutableStateFlow<List<DiaryEntity>>(emptyList())

        override suspend fun upsert(entry: DiaryEntity) {
            val mutable = rows.value.filterNot { it.id == entry.id } + entry
            rows.value = mutable
        }

        override suspend fun delete(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }

        override fun observeAll(): Flow<List<DiaryEntity>> = rows.map { list ->
            list.sortedWith(compareByDescending<DiaryEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes })
        }

        override fun observeForDay(epochDay: Long): Flow<List<DiaryEntity>> = rows.map { list ->
            list.filter { it.dateEpochDay == epochDay }.sortedByDescending { it.timeMinutes }
        }

        override fun observeForEpochDays(epochDays: List<Long>): Flow<List<DiaryEntity>> {
            val daySet = epochDays.toSet()
            return rows.map { list ->
                list.filter { it.dateEpochDay in daySet }
                    .sortedWith(compareByDescending<DiaryEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes })
            }
        }

        override suspend fun getById(id: String): DiaryEntity? = rows.value.firstOrNull { it.id == id }

        override fun observeById(id: String): Flow<DiaryEntity?> = rows.map { list ->
            list.firstOrNull { it.id == id }
        }

        override suspend fun getAllForBackup(): List<DiaryEntity> = rows.value

        override suspend fun getAll(): List<DiaryEntity> = rows.value

        override suspend fun getAllInRange(fromEpochDay: Long, toEpochDay: Long): List<DiaryEntity> =
            rows.value
                .filter { it.dateEpochDay in fromEpochDay..toEpochDay }
                .sortedWith(compareByDescending<DiaryEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes })

        override suspend fun search(pattern: String, moodKey: String?): List<DiaryEntity> {
            val needle = pattern.removePrefix("%").removeSuffix("%")
                .replace("\\%", "%")
                .replace("\\_", "_")
                .replace("\\\\", "\\")
                .lowercase()
            return rows.value
                .filter { row ->
                    val textMatch = row.title.orEmpty().lowercase().contains(needle) ||
                        row.content.lowercase().contains(needle) ||
                        row.tagsCsv.lowercase().contains(needle)
                    val moodMatch = moodKey == null || row.mood.equals(moodKey, ignoreCase = true)
                    textMatch && moodMatch
                }
                .sortedWith(compareByDescending<DiaryEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes })
        }
    }

    private class FakePhotoImporter : PhotoImporter {
        override fun import(sourceUri: Uri): DiaryAttachment.Photo? = null
    }

    private class FakeAudioRecorder : AudioRecorder {
        override val state = MutableStateFlow<RecordingState>(RecordingState.Idle)
        override fun start(): RecordingState = RecordingState.Idle
        override fun tick(): RecordingState = RecordingState.Idle
        override fun stop(): RecordingState = RecordingState.Idle
        override fun cancel() = Unit
        override fun isRecording(): Boolean = false
    }

    private class FakeAudioPlayback : AudioPlayback {
        override val state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        override fun toggle(filePath: String): PlaybackState = PlaybackState.Idle
        override fun play(filePath: String): PlaybackState = PlaybackState.Idle
        override fun stop() = Unit
        override fun release() = Unit
    }

    private class FakeLocationProvider(
        private val outcome: LocationOutcome
    ) : LocationProvider {
        override fun hasLocationPermission(): Boolean = true
        override suspend fun currentPlace(): LocationOutcome = outcome
    }

    private class FakeWeatherRepository(
        private val response: DiaryWeather
    ) : WeatherRepository {
        override suspend fun weatherFor(place: DiaryAttachment.Place?): DiaryWeather = response
    }
}
