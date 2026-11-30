# 21 — File Structure

Only meaningful files/folders are documented. Generated/boilerplate files
are skipped where trivial.

---

### build.gradle.kts (root)
PURPOSE: Declares plugin versions shared across the project (AGP, Kotlin, Compose compiler, KSP)
DEPENDENCIES: None
WHAT BREAKS IF MODIFIED: Changing a plugin version here can break the entire build if incompatible with app/build.gradle.kts's dependencies

### settings.gradle.kts
PURPOSE: Declares this is a single-module project (include(":app"))
WHAT BREAKS IF MODIFIED: Removing the :app include breaks the build entirely

### app/build.gradle.kts
PURPOSE: All app-level configuration — SDK versions, every dependency, build types, Room/KSP config
WHAT BREAKS IF MODIFIED: Central file — most build issues trace back here. Removing a dependency will break every file that imports it.

### app/src/main/AndroidManifest.xml
PURPOSE: Declares permissions, the Application class, MainActivity, and the FileProvider
WHAT BREAKS IF MODIFIED: Removing a uses-permission breaks the corresponding feature (e.g. removing CAMERA breaks photo/video capture); removing allowBackup="false" re-enables OS auto-backup of the local database (see docs/08_SECURITY.md)

---

## app/src/main/java/com/lifeos/app/

### MainActivity.kt
PURPOSE: App entry point. Sets up the theme, provides ServiceLocator via CompositionLocalProvider, and wraps the app in OnboardingGate then AppLockGate then LifeOSNavHost
IMPORTANT FUNCTIONS: AppLockGate() — the biometric gating composable
DEPENDENCIES: LifeOSApplication, ServiceLocator, LifeOSNavHost
WHAT BREAKS IF MODIFIED: MainActivity owns the app entry point and existing Compose activity lifecycle.

### LifeOSApplication.kt
PURPOSE: Application subclass; builds the single ServiceLocator instance and ensures the notification channel exists on startup
WHAT BREAKS IF MODIFIED: If not registered in AndroidManifest.xml's android:name=".LifeOSApplication", ServiceLocator won't be available anywhere

---

## core/ — cross-cutting infrastructure

### core/di/ServiceLocator.kt
PURPOSE: The single composition root — constructs the database, repositories, local Intelligence engine and use cases, exactly once (singleton pattern)
DEPENDENCIES: Everything in data/ and the AI classes in core/ai/
WHAT BREAKS IF MODIFIED: Removing a repository here breaks every screen that depends on it via LocalServiceLocator

### core/di/LocalServiceLocator.kt
PURPOSE: Defines the Compose CompositionLocal (LocalServiceLocator) and a generic ViewModelProvider.Factory (LambdaViewModelFactory)
WHAT BREAKS IF MODIFIED: Removing this breaks every screen's LocalServiceLocator.current call

### core/ai/AiRepository.kt
PURPOSE: Compatibility facade over the local `LifeOSIntelligenceEngine` for existing UI call sites
DEPENDENCIES: `core/intelligence/`
WHAT BREAKS IF MODIFIED: Changes can affect note actions, diary drafting, reports and Assistant responses

### core/ai/AiModels.kt
PURPOSE: NoteAiAction enum (the 12 note actions), ExtractedTask, ChatMessage
WHAT BREAKS IF MODIFIED: NoteAiAction/NoteEditorScreen were retired with the
Notes module; the enum is retained for backup/restore compatibility only.


### core/reminders/ReminderScheduler.kt and ReminderWorker.kt
PURPOSE: Schedules/fires WorkManager jobs for Task/Habit reminders
WHAT BREAKS IF MODIFIED: Changing the unique work name pattern could cause duplicate reminders instead of replacing old ones

### core/util/SettingsStore.kt
PURPOSE: All persisted app settings (App Lock type, onboarding flag, dark theme, AI features toggle and other existing preferences) via DataStore Preferences
WHAT BREAKS IF MODIFIED: Renaming a Preferences.Key string silently loses previously saved values for existing users

### core/util/DateTimeUtils.kt, IdGenerator.kt, MediaStorage.kt, PermissionManager.kt, NotificationHelper.kt
PURPOSE: Small, focused utilities used throughout the app — date/time conversions, UUID generation, app-private file paths for captures, runtime permission helpers, and notification posting
WHAT BREAKS IF MODIFIED: IdGenerator changes would affect primary key generation for every new database row

---

## data/ — persistence layer

### data/db/AppDatabase.kt
PURPOSE: The Room database definition — lists all 11 entities, current schema version (7) and every explicit migration
WHAT BREAKS IF MODIFIED: See docs/05_DATABASE.md and docs/15_TROUBLESHOOTING.md — schema changes without a Migration crash the app for existing users

### data/db/entities/*.kt
PURPOSE: One file per database table's row shape (NoteEntity, TaskEntity, HabitEntity+HabitCompletionEntity+HabitChecklistItemEntity+HabitChecklistCheckEntity, ExpenseEntity, DiaryEntity, CaptureEntity)
WHAT BREAKS IF MODIFIED: Any field change requires a matching Room migration

### data/db/dao/*.kt
PURPOSE: One interface per entity defining every SQL query used by the app
WHAT BREAKS IF MODIFIED: Query changes directly affect what data repositories/screens see

### data/repository/*.kt
PURPOSE: The "business logic" layer — one repository per feature, plus BackupRepository. Validation, ID generation, and orchestration (e.g. habit streak math) lives here.
WHAT BREAKS IF MODIFIED: Screens never talk to DAOs directly — changing a repository method's signature requires updating every ViewModel that calls it

---

## domain/ — pure business logic (no Android framework dependencies)

### domain/model/*.kt
PURPOSE: NoteBlock (rich-text block types — retained for backup/restore data
preservation only; the Notes module is retired), TimelineItem,
Categories.kt (expense categories + HabitAnalytics/HeatmapCell models)
WHAT BREAKS IF MODIFIED: NoteBlock changes require care since it's serialized
to JSON and stored in the database (NoteEntity.contentJson) — old notes must
still deserialize correctly.

### domain/usecase/BuildTimelineUseCase.kt
PURPOSE: Aggregates Tasks/Habits/Expenses/Diary/Captures into the unified
Timeline for a given day (Notes was retired; its rows are no longer aggregated).
WHAT BREAKS IF MODIFIED: This is the concrete implementation of the app's "everything is connected" principle

### domain/usecase/GetHomeSummaryUseCase.kt
PURPOSE: Combines live task/habit/expense data into the Home dashboard's summary
WHAT BREAKS IF MODIFIED: Directly drives what HomeScreen.kt displays

---

## ui/ — screens and ViewModels

Each subfolder (home/, tasks/, habits/, expenses/, diary/,
timeline/, capture/, insights/, search/, ai/, settings/, onboarding/)
contains one or more *Screen.kt Composable files and their paired
ViewModel classes (sometimes in the same file, e.g. TasksScreen.kt
contains TasksViewModel).

The habits package is the largest single feature after the permanent
redesign:

- `HabitsScreen.kt` — dashboard: date strip, filters, score hero, cards,
  archived sheet, delete confirm, celebration overlay.
- `HabitsViewModel.kt` — combined dashboard state, per-card analytics and
  mini heatmaps, logging actions, archive/restore/delete, celebration flow.
- `HabitDetailScreen.kt` — detail ViewModel + stats, day actions, clickable
  12-week heatmap, reminder controls, share/archive/delete.
- `HabitEditorScreen.kt` — editor ViewModel + 10-step wizard and normal form,
  icon/colour pickers, all schedule/tracking config, reminder, review.
- `HabitVisuals.kt` — scoped iris accent, score ring, mini heatmap,
  celebration/confetti, share helpers, reduced-motion detection.

### ui/navigation/Screen.kt and LifeOSNavHost.kt
PURPOSE: Route definitions and the single NavHost wiring every screen together
WHAT BREAKS IF MODIFIED: Adding a new screen requires a matching entry in both files, or it will be unreachable

### ui/theme/*.kt
PURPOSE: The design system — colors, typography, shapes, the LifeOSTheme() composable
WHAT BREAKS IF MODIFIED: Affects the visual appearance of the entire app

### ui/components/GlassCard.kt, LifeOSBottomBar.kt, LifeOSKit.kt, ReminderTimePickerDialog.kt
PURPOSE: Shared, reusable UI pieces used across multiple screens, including the 2026 LifeOS design primitives
WHAT BREAKS IF MODIFIED: Changes ripple across every screen that uses these components

---

## .github/workflows/

### .github/workflows/android-build.yml
PURPOSE: GitHub Actions CI — builds a debug APK on every push/PR to main. Works around the missing gradlew wrapper (see docs/16_KNOWN_ISSUES.md Issue #1) by installing Gradle 8.9 directly and running `gradle assembleDebug` instead of `./gradlew assembleDebug`.
WHAT BREAKS IF MODIFIED: If gradlew is ever committed, this file should be updated to use `./gradlew` instead of `gradle` (noted in a comment inside the file itself). Changing the pinned Gradle version here without also updating gradle/wrapper/gradle-wrapper.properties can cause CI and local builds to use different Gradle versions.

---

## docs/

PURPOSE: This documentation set. See docs/19_DEVELOPER_HANDOVER.md's
"Documentation maintenance rule" — keep these in sync with the code.

## README.md (project root)

PURPOSE: Quick-start build/run instructions and a feature status table, written earlier in this project's development
NOTE: /docs is now the authoritative, detailed documentation set; README.md should be treated as a short pointer to it going forward.

## Current-state addendum — 2026-09-16

This document remains part of the LifeOS documentation set. Current UI/UX, motion, responsive and accessibility rules are centralized in [`DESIGN.md`](./DESIGN.md). The current Intelligence implementation is local/offline and requires no external AI provider or API key. Build/test statements are only considered verified when the exact command has been executed in a real Android/Gradle environment.

## Current implementation snapshot — 2026-09-16

New shared presentation code includes ui/components/LifeOSTopBar.kt; the updated primary screen and capture implementations remain in their existing feature packages.


## Current UI additions — 2026-09-16

- `ui/home/HomeScreen.kt` — Stitch-inspired Today dashboard and top-right actions.
- `ui/profile/ProfileScreen.kt` — local Profile destination opened from Home.
- `ui/security/AppLockScreen.kt` and `AppLockSetupScreen.kt` — PIN-only lock/recovery flow.
- Removed `core/security/AppLockManager.kt` after biometric support was retired.

## 2026-09-18 affected areas
- `ui/profile/ProfileScreen.kt` — profile photo and profile actions.
- `ui/expenses/ExpensesScreen.kt` — expenses dashboard and add-expense sheet.
- `ui/security/AppLockScreen.kt` — keypad-oriented lock UI.
- `ui/navigation/LifeOSNavHost.kt` — navigation Back handling.
- `MainActivity.kt` — onboarding startup gating.
- `core/util/SettingsStore.kt` — local profile-photo URI preference.
- `ui/capture/AudioCaptureScreen.kt` and `CaptureMediaPreview.kt` — audio lifecycle fixes.

## 2026-11-30 additions & updates (Editorial Paper & Warm Ink Redesign)
- `ui/theme/Color.kt`, `Theme.kt`, `DiaryDesign2.kt` — Editorial Paper & Warm Ink light/dark design tokens across the full app and Diary.
- `ui/components/LiquidGlass.kt`, `LifeOSBottomBar.kt`, `LifeOSKitExtras.kt` — paper-and-ink elevation cards, hairline rules, subtle paper-grain ambient background, terracotta active-tab indicator.
- `ui/components/LiveWeatherBanner.kt` — shared `LiveWeatherPill` + dynamic weather condition icons used on Home and Diary.
- `data/repository/WeatherRepository.kt` & `domain/model/DiaryWeather.kt` — key-free `OpenMeteoWeatherSource` (15-min coordinate-rounded cache, WMO code mapping, `NETWORK_UNAVAILABLE` offline state).
- `ui/diary/DiaryHomeScreen2.kt`, `DiaryDateStrip.kt`, `DiaryEditor.kt`, `DiaryDetailScreen.kt`, `DiaryCalendarScreen.kt`, `DiaryInsightsScreen.kt`, `DiaryViewModel.kt`, `DiaryComponents.kt` — full Diary UI & feature overhaul (memory ink dots, Today jump, mood filters, inline Coil photo thumbnails, one-tap favorites, ruled/plain paper toggle, word+char counter, zero dead stubs, inline Detail voice memo player, Calendar prev-month fix).
- `ui/home/HomeScreen.kt`, `ui/life/LifeTimelineScreen.kt`, `ui/settings/SettingsScreen.kt`, `MainActivity.kt` — Top-bar App Lock button, upgraded Settings App Lock status + instant lock, Background Battery Reliability row, removed Home `AiNudge` and Settings `AutoCaptureCard`.
- `app/src/main/AndroidManifest.xml` & `core/util/PermissionManager.kt` — added `USE_EXACT_ALARM` alongside `SCHEDULE_EXACT_ALARM`, battery-optimization helpers, and removed `TransactionCaptureService` + `BIND_NOTIFICATION_LISTENER_SERVICE`.
- `ui/navigation/Screen.kt`, `LifeOSNavHost.kt`, `BottomBarVisibility.kt` — removed `Screen.AiAssistant`; retained `Screen.AudioTranscribe`, `Screen.AudioCapture`, `Screen.AudioPlayer`, and `Screen.Expenses`.
- `app/src/test/java/com/lifeos/app/data/repository/OpenMeteoWeatherTest.kt` — unit tests for Open-Meteo parser, cache, WMO codes, and offline fallback.
