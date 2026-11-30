package com.lifeos.app.core.di

import android.content.Context
import com.lifeos.app.core.ai.AudioTranscriber
import com.lifeos.app.core.ai.FirebaseAudioTranscriptionService
import com.lifeos.app.core.ai.HybridAiCompanionService
import com.lifeos.app.core.location.DeviceLocationProvider
import com.lifeos.app.core.media.VoiceAudioPlayer
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.data.db.AppDatabase
import com.lifeos.app.data.repository.BackupRepository
import com.lifeos.app.data.repository.CaptureRepository
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.data.repository.ExpenseRepository
import com.lifeos.app.data.repository.NoteRepository
import com.lifeos.app.data.repository.HabitRepository
import com.lifeos.app.data.repository.ReminderRepository
import com.lifeos.app.data.repository.TaskRepository
import com.lifeos.app.data.repository.OpenMeteoWeatherSource
import com.lifeos.app.data.repository.WeatherRepository
import com.lifeos.app.data.repository.WeatherRepositoryImpl
import com.lifeos.app.domain.usecase.BuildHabitTrend30DaysUseCase
import com.lifeos.app.domain.usecase.BuildLifeTimelineUseCase
import com.lifeos.app.domain.usecase.BuildTimelineUseCase
import com.lifeos.app.domain.usecase.CaptureTransactionUseCase
import com.lifeos.app.domain.usecase.GetDiaryCalendarUseCase
import com.lifeos.app.domain.usecase.GetDiaryInsightsUseCase
import com.lifeos.app.domain.usecase.GetHomeSummaryUseCase
import com.lifeos.app.domain.usecase.GetOnThisDayMemoryUseCase
import com.lifeos.app.domain.usecase.SearchDiaryEntriesUseCase

/**
 * A single, simple, hand-written DI container. Deliberately not Hilt/Dagger —
 * for a scaffold of this size, manual DI is far less likely to break the
 * build (no KSP/annotation-processor version coupling) while still keeping
 * every dependency created in exactly one place. Swap for Hilt later if the
 * team prefers, without touching any ViewModel signatures.
 */
class ServiceLocator private constructor(context: Context) {

    /**
     * The application context, for the few collaborators that need one (the
     * diary recorder writes into app-private storage). Exposed rather than
     * private so a ViewModel factory can build them without the container
     * having to own short-lived, per-screen instances.
     */
    val appContext: Context = context.applicationContext

    /**
     * Lazily opened so constructing the container never touches the main
     * thread with SQLCipher's native-library load, the Keystore passphrase
     * read, or the Room builder. Whether the database is stuck is irrelevant:
     * the actual open runs on a background thread at startup (see
     * `LifeOSApplication`), and nothing touches [AppDatabase] until
     * `databaseReady` has emitted.
     *
     * `by lazy` is synchronized by default, so a concurrent first access from
     * two threads still initializes exactly once.
     */
    private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    /**
     * STARTUP: every member below MUST stay `by lazy`.
     *
     * `ServiceLocator.get()` is called on the main thread from
     * `LifeOSApplication.onCreate()`, before the first frame. These used to be
     * eager `val`s, and because each of them dereferences [database] (directly,
     * or via a repository that already holds a DAO) the very first assignment
     * forced `AppDatabase.getInstance()` on the main thread — SQLCipher native
     * library load, Keystore load + AES/GCM passphrase unwrap, SharedPreferences
     * read and the Room build, all before `setContent`. That was the dominant
     * cost of the multi-second splash.
     *
     * Lazy also means a feature nobody opens never pays for its repository:
     * nothing is created until a screen actually asks for it, and
     * `LifeOSApplication.launchDatabaseOpen` performs the single warm-up on a
     * background coroutine.
     */
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }

    /** Created before the task/habit repositories, which delegate their alarm wiring to it. */
    val reminderRepository: ReminderRepository by lazy { ReminderRepository(database.reminderDao(), appContext) }

    val taskRepository: TaskRepository by lazy { TaskRepository(database.taskDao(), reminderRepository) }
    val habitRepository: HabitRepository by lazy {
        HabitRepository(
            database.habitDao(),
            database.habitCompletionDao(),
            database.habitChecklistDao(),
            reminderRepository
        )
    }
    val expenseRepository: ExpenseRepository by lazy { ExpenseRepository(database.expenseDao()) }
    val diaryRepository: DiaryRepository by lazy { DiaryRepository(database.diaryDao()) }
    /**
     * Retained for DATA PRESERVATION ONLY.
     *
     * Notes was retired from the product (see UPDATE.md): every Notes screen,
     * route, tab and entry point is gone. The `notes` / `note_folders` tables and
     * this repository stay because the only remaining thing that touches them is
     * the backup format — dropping the tables would be a destructive migration
     * that silently destroyed rows a user may still have on disk, and would
     * break restoring a backup taken by an earlier build. Nothing in the app
     * exposes Notes; this exists so historical data survives and a restore is
     * still lossless.
     */
    val noteRepository: NoteRepository by lazy { NoteRepository(database.noteDao(), database.noteFolderDao()) }
    val captureRepository: CaptureRepository by lazy { CaptureRepository(database.captureDao()) }

    /**
     * The app's single audio transport for saved voice captures.
     *
     * Deliberately shared rather than per-screen: with one transport, pressing
     * play on the timeline stops whatever the player screen was playing, so two
     * recordings can never play over each other. The decoder is released the
     * moment playback ends, so an idle app holds no audio resources — the
     * object itself is a few references and a state flow.
     */
    val voiceAudioPlayer: VoiceAudioPlayer by lazy { VoiceAudioPlayer() }

    /**
     * Payment-notification capture. Resolved the same way as everything else —
     * lazily, on whichever thread asks — because a listener service can be bound
     * by the system long before the app's own UI has ever run.
     */
    val captureTransactionUseCase: CaptureTransactionUseCase by lazy {
        CaptureTransactionUseCase(expenseRepository)
    }

    /**
     * Real-time weather for Home and Diary entries backed by Open-Meteo's free,
     * zero-API-key public forecast endpoint with 15-minute coordinate caching.
     */
    val weatherRepository: WeatherRepository by lazy {
        WeatherRepositoryImpl(OpenMeteoWeatherSource())
    }

    /**
     * Real device location for diary entries, via platform `LocationManager`
     * and `Geocoder` only — no Play Services, so the offline-first and
     * privacy-first guarantees hold. Held by the container because it is
     * stateless apart from holding the system service handle.
     */
    val deviceLocationProvider: DeviceLocationProvider by lazy { DeviceLocationProvider(appContext) }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database, taskRepository, habitRepository, expenseRepository, diaryRepository,
            noteRepository, captureRepository, reminderRepository
        )
    }

    val buildTimelineUseCase: BuildTimelineUseCase by lazy {
        BuildTimelineUseCase(
            taskRepository, habitRepository, expenseRepository, diaryRepository, captureRepository
        )
    }

    /**
     * The Life tab's multi-day timeline. Same repositories as the day builder
     * above — the Life tab and Home read the identical rows through the same
     * mapping functions, so a record can never read differently depending on
     * which screen asked for it.
     */
    val buildLifeTimelineUseCase: BuildLifeTimelineUseCase by lazy {
        BuildLifeTimelineUseCase(
            taskRepository, habitRepository, expenseRepository, diaryRepository, captureRepository
        )
    }

    /** 30-day habit completion trend aggregation displayed on the Life timeline. */
    val buildHabitTrend30DaysUseCase: BuildHabitTrend30DaysUseCase by lazy {
        BuildHabitTrend30DaysUseCase(habitRepository)
    }
    val getHomeSummaryUseCase: GetHomeSummaryUseCase by lazy {
        GetHomeSummaryUseCase(taskRepository, habitRepository, expenseRepository, buildTimelineUseCase)
    }

    // ---- Diary search, calendar and local insights ----------------------
    //
    // Stateless objects over [diaryRepository], all `by lazy` like everything
    // else above: the Diary screens that use them are not the startup path, and
    // nothing should touch the database until a screen asks for it.

    val searchDiaryEntriesUseCase: SearchDiaryEntriesUseCase by lazy {
        SearchDiaryEntriesUseCase(diaryRepository)
    }

    val getDiaryCalendarUseCase: GetDiaryCalendarUseCase by lazy {
        GetDiaryCalendarUseCase(diaryRepository)
    }

    /**
     * Local insights. Reads only rows already in Room and computes on
     * `Dispatchers.Default`; there is no network collaborator to configure,
     * which is why this build declares no `INTERNET` permission and needs no
     * API key.
     */
    val getDiaryInsightsUseCase: GetDiaryInsightsUseCase by lazy {
        GetDiaryInsightsUseCase(diaryRepository)
    }

    /** Gemini audio transcription backed by Firebase AI Logic (`gemini-3.5-transcribe`). */
    val audioTranscriber: AudioTranscriber by lazy {
        FirebaseAudioTranscriptionService()
    }

    /** Hybrid Gemini AI (`gemini-3.8-flash`) + offline fallback companion & diary co-pilot. */
    val hybridAiCompanionService: HybridAiCompanionService by lazy {
        HybridAiCompanionService()
    }

    /** Private "On This Day" memory flashback selector over local diary entries. */
    val getOnThisDayMemoryUseCase: GetOnThisDayMemoryUseCase by lazy {
        GetOnThisDayMemoryUseCase(diaryRepository)
    }

    companion object {
        @Volatile private var INSTANCE: ServiceLocator? = null

        fun get(context: Context): ServiceLocator =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ServiceLocator(context).also { INSTANCE = it }
            }
    }
}
