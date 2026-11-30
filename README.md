# LifeOS — Android

LifeOS is a native **Kotlin + Jetpack Compose + Material 3** personal life-management
app built around an **offline-first, privacy-first, local-first** model. It is
designed as a private "second brain": tasks, habits, diary, expenses,
media captures and a cross-feature timeline all live in one encrypted,
on-device database.

- **Application ID / namespace**: `com.lifeos.app`
- **Version**: `0.2.0` (`versionCode` 2) — see `app/build.gradle.kts`
- **Module layout**: single Gradle module, `:app` (`settings.gradle.kts`)

---

## 1. Project Overview

**Purpose.** LifeOS brings the small, repeating parts of personal life
management — what you need to do, what you did, how you felt, where your money
went, and the moments you captured — into one connected experience.

**Product vision.** A private, local-first "second brain" that you own. Your personal records (tasks, habits, diary, manual expenses, and media captures) stay in an encrypted, on-device SQLCipher Room database with JSON export/restore. Two focused, opt-in network capabilities enhance the app without compromising privacy: **live key-free weather** via Open-Meteo (coordinates only, no API key) and **Gemini AI audio transcription** (`gemini-3.5-transcribe` via Firebase AI Logic & App Check) alongside Google AI voice input.

**Core principles**
- **Local-first data ownership** — personal records live in an encrypted on-device SQLCipher Room database and can be exported/restored as JSON.
- **Editorial Paper & Warm Ink craft** — cohesive archival cotton-paper light mode and warm charcoal folio dark mode across every screen.
- **Privacy-first** — no account system, no analytics/telemetry SDKs, no AI chat assistant, and no notification-listener automatic expense scraping.
- **Android-native architecture** — Kotlin, Jetpack Compose, Material 3, Room, WorkManager, AlarmManager (`USE_EXACT_ALARM`), and CameraX.

---

## 2. Technology Stack

Only technologies actually present in this repository
(`build.gradle.kts`, `app/build.gradle.kts`):

| Area | Technology |
|---|---|
| Language | Kotlin `2.0.21` |
| Android plugin | Android Gradle Plugin `8.6.1`, KSP `2.0.21-1.0.28` |
| UI | Jetpack Compose (`compose-bom:2024.11.00`), Material 3 |
| Navigation | Navigation Compose `2.8.4` |
| Persistence | Room `2.6.1` (SQLite) |
| DB encryption | SQLCipher (`net.zetetic:sqlcipher-android:4.6.1`) |
| Preferences | DataStore Preferences `1.1.1` |
| Scheduling | WorkManager `2.10.0` (`work-runtime-ktx`) |
| Camera | CameraX `1.4.1` (`camera-core/camera2/lifecycle/view/video`) |
| Audio | `android.media.MediaRecorder` / `MediaPlayer` |
| Image loading | Coil `2.7.0` (`coil-compose`) |
| Serialization | kotlinx.serialization JSON `1.7.3` |
| Async | kotlinx.coroutines `1.9.0` |
| Security | SQLCipher database encryption + PIN App Lock; `androidx.biometric` is declared but App Lock is PIN-based (see §10) |
| Testing | JUnit `4.13.2`, kotlinx-coroutines-test `1.9.0`, AndroidX Test JUnit `1.2.1`, Room testing `2.6.1`, Compose UI Test (instrumentation) |
| Build | Gradle `8.9`, JDK `17` |

**Android versions**: `compileSdk 35`, `minSdk 26`, `targetSdk 35`, JVM target 17.

> Dynamic color is intentionally **off** (`LifeOSTheme(dynamicColor = false)`), so
> the LifeOS brand palette is stable across devices.

---

## 3. Architecture

The app is one module with a layered, unidirectional flow:

```text
Compose UI
   ↓
ViewModel (StateFlow)
   ↓
Use cases / repositories
   ↓
Room DAOs / DataStore / local services
```

- **`ui/`** — Compose screens, `LifeOSNavHost`, reusable components.
- **`domain/`** — pure models and use cases (`TimelineItem`,
  `ExpenseCategories`, `BuildTimelineUseCase`, `GetHomeSummaryUseCase`).
  (`NoteBlock` / `NoteEntity` / `NoteFolderEntity` are retained in code for
  backup/restore data preservation only; the Notes module is retired from the
  product.)
- **`data/`** — Room `AppDatabase`, entities, DAOs, repositories.
- **`core/`** — cross-cutting infrastructure:
  - `core/di/` — `ServiceLocator` + Compose `LocalServiceLocator` +
    `LambdaViewModelFactory`.
  - `core/security/` — `DatabasePassphraseProvider`, `PinHasher`.
  - `core/reminders/` — WorkManager scheduling/worker.
  - `core/intelligence/` — deterministic, on-device analyzers.
  - `core/ai/` — `AiRepository`, a compatibility facade over the local engine.
  - `core/util/` — dates, settings, permissions, media, notifications.

**Dependency injection** is manual (no Hilt/Dagger). `LifeOSApplication` builds a
single `ServiceLocator`; `MainActivity` provides it via
`CompositionLocalProvider`. Screens construct their ViewModel with
`LambdaViewModelFactory { XViewModel(locator.xRepository) }`.

**State management** is plain AndroidX (`ViewModel` + `StateFlow`/`Flow`); there
is no third-party MVI/Redux framework.

**UI code never touches Room directly** — it always goes through repositories
(or use cases).

---

## 4. Features

| Area | Current implementation |
|---|---|
| **Home** | Editorial Paper & Warm Ink command center: greeting/date, **Top-bar App Lock icon** (instant lock or PIN setup), **Gemini AI Audio Transcribe mic button**, **live key-free Open-Meteo weather pill**, Daily Momentum progress, quick actions, Today's Priorities, habits streak, Recent Activity, and Capture entry. `ui/home/HomeScreen.kt`, `HomeViewModel.kt`, `domain/usecase/GetHomeSummaryUseCase.kt` |
| **Tasks** | Priorities, due date/time, category, description, repeat rules, exact-alarm reminders (`USE_EXACT_ALARM`), overdue handling. `ui/tasks/TasksScreen.kt` |
| **Habits** | **Permanent root tab** (Home · Expenses · ＋ Capture · Habits · Life). Dashboard with animated date strip, All/Due/Completed filters, Habit Score, 28-day mini heatmap, 30-day completion trend chart on Timeline, guided 10-step wizard + full editor, Build/Quit semantics, Tick/Count/Checklist tracking, clickable 12-week heatmap, and day-scoped Undo. `ui/habits/` |
| **Diary** | **Redesigned Editorial Paper & Warm Ink Journal**: interactive snapping day strip with terracotta memory ink dots + Today quick-jump, **live key-free Open-Meteo weather pill**, mood filter chips, daily summary ribbon, rich paper entry cards (inline photo thumbnails, voice memo badge, place stamp, one-tap favorite toggle, edit/delete), full-screen composer with ruled/plain paper toggle, live word + character counter, theme/sticker/list sheets (zero stubbed controls), Photo Picker, voice notes, location + live weather, inline voice playback in Detail view, Search, Month Calendar (with working Previous/Next month navigation), and 100% on-device Diary Insights. `ui/diary/`, `domain/intelligence/` |
| **Expenses** | **Permanent root tab** for manual expense tracking: monthly spend, daily average, user-set monthly budget with progress, remaining/overshoot states, recent transactions, creation/edit/delete, categories, and payment method. Automatic notification-listener expense scraping has been removed. `ui/expenses/ExpensesScreen.kt` |
| **Timeline** | Chronological memory timeline (the Life tab) with **Top-bar App Lock icon**, 30-day Habit Completion Trends visualization, and diary/task/habit/expense/media rows grouped under the day they happened, newest first. `ui/life/LifeTimelineScreen.kt`, `ui/life/LifeTimelineViewModel.kt`, `domain/usecase/BuildLifeTimelineUseCase.kt` |
| **Capture & Voice AI** | Photo (CameraX), video (CameraX Recorder), audio (`MediaRecorder`), quick thought, **Gemini AI Audio Transcription** (`gemini-3.5-transcribe` via Firebase AI Logic + App Check), and Google AI voice input (`LifeVoiceInputController`). `ui/capture/`, `ui/audio/` |
| **Search** | Cross-feature `LIKE` search across local records. `ui/search/SearchScreen.kt` |
| **App Lock** | PIN-only gate (`NONE`/`PIN`), salted PBKDF2 hash, recovery + lockout, accessible from **Top-bar Lock icons** (Home & Timeline) and the upgraded Settings App Lock card ("Lock LifeOS now"). `ui/security/`, `core/security/` |
| **Settings** | Upgraded App Lock card (live status pill + one-tap lock), Reminders toggle, **Exact Alarms** (auto-granted `USE_EXACT_ALARM` on Android 13+), **Background Battery Reliability** (unrestricted battery guidance so alarms fire on time), Backup/Export/Restore. Automatic Expense Capture removed. `ui/settings/SettingsScreen.kt` |
| **Profile** | Local display name + profile photo (local content URI). `ui/profile/ProfileScreen.kt` |
| **Live Weather** | Real-time, **key-free Open-Meteo** weather (`api.open-meteo.com`) with 15-minute coordinate-bucketed caching, WMO code mapping, and honest offline/unavailable states on Home and Diary. `data/repository/WeatherRepository.kt`, `ui/components/LiveWeatherBanner.kt` |
| **Backup / Restore** | JSON export (app-private file) + restore via Android SAF. `data/repository/BackupRepository.kt` |
| **Reminders & Alarms** | `AlarmManager.setAlarmClock` + `USE_EXACT_ALARM` (auto-granted on Android 13+) + `SCHEDULE_EXACT_ALARM` fallback + WorkManager + boot rescheduling (`BootReceiver`) + battery optimization guidance. `core/reminders/` |
| **App Shortcuts** | Android launcher long-press shortcuts (`shortcuts.xml`) for **Add Habit**, **Open Camera**, and **Check Timeline**. |
| **Onboarding** | 4-page first launch with optional JSON restore. `ui/onboarding/OnboardingScreen.kt` |
| **Media** | App-private capture storage, Photo Picker (`PickVisualMedia`), Coil previews, local audio/video playback. `core/util/MediaStorage.kt`, `ui/capture/` |

---

## 5. Expenses

The Expenses screen (`ui/expenses/ExpensesScreen.kt`) is repository-backed and
shows:

- **This Month** card — total spend for the current month
  (`ExpenseRepository.observeTotalInRange`).
- **Daily avg** — `total / number of days in the current month`.
- **Budget** — a user-set monthly amount stored in `SettingsStore`
  (`monthlyBudget`). **No budget set is its own state**: the card offers to set
  one rather than drawing a bar against a number the user never chose.
- **Left / Over** — `max(budget - total, 0)`, with the overshoot reported
  separately as an error-coloured over-budget state.
- **Recent Transactions** — current-month expenses from
  `ExpenseRepository.observeInRange`, each with category emoji, title and amount.
  Expenses LifeOS filed itself carry an **Automatically detected** marker.
- **Empty state** — shown when no expenses exist this month.
- **Purple FAB (+)** — opens the existing Material 3 `ModalBottomSheet`
  "Add expense".

### 5.1 Manual-only expense logging (automatic notification capture removed)

Automatic payment-notification scraping (`AutoCaptureCard` in Settings and `TransactionCaptureService` / `BIND_NOTIFICATION_LISTENER_SERVICE` in `AndroidManifest.xml`) has been removed so LifeOS never requests notification-listener access. All expenses are entered intentionally by the user via the Expenses screen and persisted locally in Room.

**Adding an expense**
1. Enter `Amount (INR)` and an optional `Merchant or note`.
2. Pick one category from `ExpenseCategories.ALL`
   (`domain/model/Categories.kt`): Food, Cafe, Shopping, Travel, Entertainment,
   Education, Bills, Health, Subscriptions, Other.
3. `Save` calls `ExpensesViewModel.addExpense()`, which records the date, time,
   amount, category and merchant through `ExpenseRepository` → `ExpenseDao`.

**Category selection behavior (current).** A single `selectedCategory` state
exists inside `AddExpenseSheet`; the default is `Food`. Tapping a chip updates
that one state. The selected chip is rendered in the theme's
`colorScheme.primary` (purple/lavender) with `onPrimary` content color, so
exactly one category looks active at a time; all others keep the normal
glass-chip appearance. The existing "Selected: <name>" line is retained.

**Add-expense sheet presentation (current).** The sheet opens in the expanded
position by default (`rememberModalBottomSheetState(skipPartiallyExpanded = true)`)
so the whole form is visible without a manual drag. Its body scrolls when the
available height shrinks (keyboard, landscape, large font scales). Shape, drag
handle, background, fields, buttons, swipe-to-dismiss and Back-to-dismiss are
unchanged.

---

## 6. Database

See [`docs/05_DATABASE.md`](./docs/05_DATABASE.md) for the full schema.

- **Provider**: Room `2.6.1` on SQLite, defined in
  `data/db/AppDatabase.kt`. File name `lifeos.db` (`DatabasePassphraseProvider.DATABASE_NAME`).
- **Encryption**: SQLCipher (`SupportOpenHelperFactory`). The passphrase is a
  random per-install secret wrapped by an Android Keystore AES-GCM key
  (`core/security/DatabasePassphraseProvider.kt`); the raw passphrase is never
  stored in plaintext.
- **Schema version**: `1`, `exportSchema = true`; the exported schema is
  committed at `app/schemas/com.lifeos.app.data.db.AppDatabase/1.json`.
- **Entities**: `tasks`, `habits`, `habit_completions`, `habit_checklist_items`,
  `habit_checklist_checks`, `expenses`, `diary_entries`, `reminders`,
  `captures`. The `notes` / `note_folders` tables are retained in the schema
  for backup/restore data preservation only; Notes is retired from the product.
- **Migrations**: none yet. There is **no destructive fallback**, so a future
  schema change must add an explicit Room `Migration`.
- **Data preservation**: key-resolution failures throw
  `DatabaseKeyUnavailableException` and surface `DataKeyErrorScreen`
  (retry/exit) rather than ever rotating the key or deleting data.
- **Reads/writes** go through DAOs (`data/db/dao/`) wrapped by repositories
  (`data/repository/`). Reactive reads are exposed as `Flow`.

---

## 7. Navigation

Navigation Compose with a single `NavController` in
`ui/navigation/LifeOSNavHost.kt`:

- Five primary destinations (**Home, Expenses, Habits, Life**) live in one nested
  graph (`root_tabs`) with `saveState`/`restoreState`/`launchSingleTop`, so the
  bottom bar returns to a section's saved state. Expenses replaced Notes as the
  second destination; Capture remains the raised centre action at `capture`,
  not a stateful tab.
- Secondary screens (Tasks, Habit Detail, Habit Editor, Diary, Calendar,
  Insights, Search, Audio Transcribe, Audio Recorder/Player, Profile, Settings,
  App Lock Setup, Snap Viewer) are registered **outside** that graph and stack
  on top; system Back dismisses them one level at a time. The AI Assistant chat
  route (`Screen.AiAssistant`) has been removed.
- Profile left the bottom bar but remains a stacked destination reachable from
  the Home avatar and the Life hub; Settings, App Lock and backup live there.
  App Lock is also one tap away from the Top-Bar Lock icons on Home and Timeline.
- Routes are declared in `ui/navigation/Screen.kt`.

---

## 8. UI / UX design system

Centralized in `ui/theme/` and `ui/components/`, specified in
[`design.md`](./design.md).

- **Colors** (`ui/theme/Color.kt` & `DiaryDesign2.kt`): **Editorial Paper & Warm Ink**
  — Light archival cotton paper (`#F7F2E8`), cotton cards (`#FFFDF9`), warm
  espresso ink (`#1C1917`), deep ink forest primary (`#1B3B34`), burnt terracotta
  wax-seal secondary (`#B84A2E`), antique ochre tertiary (`#B8862D`); Dark warm
  charcoal folio (`#121110`), graphite cards (`#1C1A18`), warm linen ink
  (`#F2ECE1`), eucalyptus sage primary (`#74C9AE`), soft terracotta secondary
  (`#EA8B6D`), and warm gold tertiary (`#E3BA66`).
- **Theme** (`Theme.kt`): light/dark `ColorScheme`s + `LocalGlassColors`,
  `LocalAmbientGlowColors`, and `LocalLifeOSSemanticColors`. Dynamic color is
  off by default so the Editorial Paper & Warm Ink identity stays consistent.
- **Typography / Shape / Spacing**: Fraunces display/headings + Manrope UI/body
  + Kalam handwriting for diary prose + monospace numerals, refined stationery
  radii, and `LifeOSSpacing` tokens with 48dp minimum touch targets.
- **Reusable components**: `LiquidGlass` (crisp paper surfaces with 1dp warm
  hairline), `LiveWeatherPill`, `LifeOSCard`, `LifeOSPrimaryButton`,
  `LifeOSIconButton` (48dp), `LifeOSBottomBar` (floating editorial folio dock
  with burnt terracotta center Capture seal), `LifeOSTopBar`, `ProfileAvatar`.
- **Responsive / insets**: `enableEdgeToEdge()`, `Scaffold` + `WindowInsets`,
  and `adjustResize` so editors stay cleanly above the IME.

---

## 9. Security

See [`docs/08_SECURITY.md`](./docs/08_SECURITY.md).

- **App Lock**: `NONE` or `PIN`. PINs and recovery answers are hashed with
  PBKDF2-HMAC-SHA256 (120k iterations, per-secret salt, `v2$…` format); legacy
  v1 hashes still verify. Five failures escalate a lockout (30 s → 16 min).
- **Database**: SQLCipher-encrypted at rest; Keystore-wrapped passphrase.
- **No biometric mode**: the former `BIOMETRIC` option was removed; a legacy
  stored `BIOMETRIC` value resolves to `NONE`.
- **No cloud secrets**: there is no API key or remote credential in the app.
- `android:allowBackup="false"` plus backup/data-extraction rules keep the
  database out of OS auto-backup.

---

## 10. Permissions

Declared in `app/src/main/AndroidManifest.xml`; each is requested at runtime
only when its feature is used (`core/util/PermissionManager.kt`):

| Permission | Requested / Used when |
|---|---|
| `INTERNET` / `ACCESS_NETWORK_STATE` | Only for key-free Open-Meteo live weather and opt-in Gemini AI audio transcription (`gemini-3.5-transcribe` via Firebase AI Logic) |
| `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` | Auto-granted on Android 13+ (`USE_EXACT_ALARM`) so task and habit alarms fire exactly on time |
| `ACCESS_COARSE_LOCATION` | Requested on demand when attaching a place/weather to a Diary entry or refreshing live weather |
| `CAMERA` | Opening photo or video capture |
| `RECORD_AUDIO` | Starting a voice note or AI audio transcription recording (never at launch) |
| `POST_NOTIFICATIONS` | Enabling reminders (Android 13+) |

`BIND_NOTIFICATION_LISTENER_SERVICE` (automatic expense capture) has been removed. `android.hardware.camera` is declared `required="false"`.

---

## 11. Media / Capture

- Photo: CameraX `ImageCapture` and zero-permission Android Photo Picker (`PickVisualMedia`); Video: CameraX `VideoCapture`/`Recorder`; Audio: `MediaRecorder`.
- Files are written to **app-private storage** (`core/util/MediaStorage.kt`, `filesDir/captures/`) — never to public storage or MediaStore.
- `CaptureHubScreen` provides Photo, Video, Audio, **Transcribe Audio (Gemini AI)**, and Quick Thought entries.
- `FileProvider` (`res/xml/file_paths.xml`) shares exported backups or user-initiated entry shares.

---

## 12. Voice AI Transcription & Local Intelligence

- **Kept — Gemini AI Audio Transcription & Google AI Voice**: `Screen.AudioTranscribe` (reachable from the Home Mic button and Capture Hub) transcribes audio using Firebase AI Logic (`gemini-3.5-transcribe`) protected by Firebase App Check (no API key stored in client code). `core/ai/runtime/LifeVoiceInputController.kt` provides Google AI / Android speech-to-text voice input.
- **Removed — AI Assistant Chat**: `Screen.AiAssistant`, the Home `AiNudge` card, and general AI chat routes have been removed.
- **Local Diary Insights**: `domain/intelligence/` computes Diary streaks, mood mixes, recurring words, and reflection prompts 100% locally on-device with zero diary upload.

---

## 13. Build & Development

**Requirements**: JDK 17, Android SDK with `platforms;android-35` and
`build-tools;35.0.0`, Gradle 8.9.

The Gradle wrapper is committed (`gradlew`, `gradlew.bat`,
`gradle/wrapper/gradle-wrapper.jar`, pinned to Gradle 8.9). In containers
where the checked-out `gradlew` is not marked executable, invoke it as
`sh ./gradlew …`.

```text
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleDebugAndroidTest
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest   # requires a device/emulator
```

- **Debug build**: `./gradlew :app:assembleDebug`.
- **Release**: minified (`isMinifyEnabled = true`); signs with
  `keystore.properties` when present (copy `keystore.properties.example`),
  otherwise falls back to debug signing so `assembleRelease` still compiles.
- **CI**: `.github/workflows/android-build.yml` installs JDK 17 + Android SDK 35,
  sets up Gradle 8.9, and runs `gradle test assembleDebug assembleRelease`,
  uploading both APKs as artifacts.

---

## 14. Testing

See [`docs/14_TESTING.md`](./docs/14_TESTING.md).

JVM unit tests live under `app/src/test/` and cover PIN hashing, DB-key
decision logic, habit stats (every schedule mode, quota periods, outcome and
target snapshots), repeat rules, date utils, offline intelligence, backup
serialization, the Room v7 schema, navigation policy and Home activity routing.

Instrumentation tests live under `app/src/androidTest/`:
`AppDatabaseMigrationTest` (including the populated v6→v7 case) and
`ExpenseCaptureQueriesTest`. They compile into
`app-debug-androidTest.apk`; running them requires a device or emulator
(`./gradlew :app:connectedDebugAndroidTest`) and no pass is claimed without one.

---

## 15. Repository Structure

```text
LifeOS/
├── app/
│   ├── build.gradle.kts
│   ├── schemas/com.lifeos.app.data.db.AppDatabase/6.json
│   ├── schemas/com.lifeos.app.data.db.AppDatabase/7.json
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/lifeos/app/
│       │   │   ├── MainActivity.kt, LifeOSApplication.kt
│       │   │   ├── core/     (ai, di, intelligence, life, reminders, security, util)
│       │   │   ├── data/     (db/entities, db/dao, repository)
│       │   │   ├── domain/   (model, usecase)
│       │   │   └── ui/       (theme, components, navigation, <feature> screens)
│       │   └── res/          (values, xml, drawable, mipmap)
│       ├── test/java/com/lifeos/app/…        (JVM unit tests)
│       └── androidTest/java/com/lifeos/app/… (instrumentation/migration tests)
├── docs/                     (detailed documentation set)
├── .github/workflows/android-build.yml
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── README.md, UPDATE.md, FINAL_RELEASE_CHECKLIST.md
└── keystore.properties.example
```

See [`docs/21_FILE_STRUCTURE.md`](./docs/21_FILE_STRUCTURE.md) for per-file notes.

---

## 16. Privacy

- All user data is stored in the encrypted SQLCipher Room database and DataStore in **app-private internal storage**.
- Captures and diary photos/voice memos are app-private files.
- Exported backups are written to app-private storage and only leave the app when the user explicitly shares them.
- Network calls are strictly limited to (1) **key-free Open-Meteo live weather** (sending rounded coordinates only) and (2) **user-initiated Gemini AI audio transcription** via Firebase AI Logic + App Check. No analytics, no telemetry, no automatic expense scraping, and no diary text upload.

---

## 17. Current UI/UX behavior (highlights)

- **Editorial Paper & Warm Ink** design system across every screen (archival cotton paper light mode + warm charcoal folio dark mode) with 48dp touch targets and crisp 1dp warm hairlines.
- Five-slot floating folio bottom bar (Home, Expenses, + Capture wax seal, Habits, Life) with saved-state restoration.
- **Top-bar App Lock** button on Home & Timeline (instant lock when PIN enabled, PIN setup when off) plus upgraded Settings App Lock card.
- **Redesigned Diary**: snapping day strip with terracotta memory dots, Today quick-jump, live key-free Open-Meteo weather pill, mood filter strip, rich entry cards (photo thumbnails, voice memo badge, place stamp, favorite toggle), ruled/plain paper editor with word + character counter and zero dead-end buttons, inline voice playback in Detail view, fixed Calendar month navigation, and local Diary Insights.
- **Manual Expenses**: monthly card + budget + recent transactions + FAB → expanded add-expense sheet (automatic notification scraping removed).
- **Reliable Exact Alarms**: `USE_EXACT_ALARM` (auto-granted Android 13+) + `setAlarmClock` + Background Battery Reliability row in Settings.
- **Voice AI**: Gemini AI Audio Transcription (`gemini-3.5-transcribe`) and Google AI Voice retained on Home and Capture Hub.

---

## 18. Recent Changes

**2026-11-30 — Editorial Paper & Warm Ink Full-App Redesign, Diary Overhaul, Top-Bar App Lock, Auto Exact Alarms & Key-Free Live Weather**
- **Full-app Editorial Paper & Warm Ink redesign**: unified `Color.kt`, `Theme.kt`, `DiaryDesign2.kt`, `LiquidGlass.kt`, `LifeOSBottomBar.kt`, and `LifeOSKitExtras.kt` around archival cotton paper light mode (`#F7F2E8`, `#1B3B34`, `#B84A2E`, `#B8862D`) and warm charcoal folio dark mode (`#121110`, `#74C9AE`, `#EA8B6D`, `#E3BA66`).
- **Full Diary UI & features overhaul**: mounted interactive `DiaryDateStrip` + Today jump, key-free `LiveWeatherPill`, mood filter chips, rich `Diary2EntryCard` (photo thumbnails, voice memo duration, place chip, one-tap favorite toggle), ruled/plain paper toggle & word+character counter in `DiaryEditor` (removing dead stubbed buttons), inline voice playback + title + live weather in `DiaryDetailScreen`, fixed `DiaryCalendarScreen` previous-month navigation, and updated `DiaryInsightsScreen`.
- **Top-bar App Lock + Settings App Lock**: added 48dp Lock/LockOpen action in Home and Timeline headers (instant lock when enabled, PIN setup when off) plus upgraded Settings App Lock card with live status pill and "Lock LifeOS now".
- **AI & Expenses streamlining**: removed AI Assistant chat (`Screen.AiAssistant`, Home `AiNudge`) and Automatic Expense Capture (`AutoCaptureCard`, `TransactionCaptureService` manifest service & `BIND_NOTIFICATION_LISTENER_SERVICE`). Retained **Gemini AI Audio Transcription** (`gemini-3.5-transcribe`), **Google AI Voice**, and manual Expenses tracking.
- **Auto Exact Alarms & Battery Reliability**: declared `USE_EXACT_ALARM` (Android 13+ auto-granted) alongside `SCHEDULE_EXACT_ALARM` + `setAlarmClock`, and added Background Battery Reliability guidance in Settings.
- **Real-time key-free Open-Meteo Weather**: implemented `OpenMeteoWeatherSource` (15-min coordinate-bucketed cache, WMO code mapping, honest offline fallback) and reusable `LiveWeatherPill` on Home & Diary.

**2026-10-31 — Habit undo, wizard chrome and minor bug audit**
- The first wizard step no longer stacks the primary tab bar, its own Continue
  bar and a duplicated navigation-bar inset; the Habit editor owns its inset
  once, like the Diary composer.
- Check-in undo is explicit: a successful check-in raises an **Undo** snackbar,
  Done announces "tap to undo", a Count habit can be decremented after reaching
  its target, and undo reverses exactly the day that was marked.
- Declining the notification/exact-alarm prompt no longer cancels habit or task
  creation.
- Home recent activity routes each item to its real screen, and duplicated
  window insets were removed from Timeline, Settings, Expenses, the Note
  editor, the AI assistant, Capture and Snap.
- Verified: `testDebugUnitTest` 497 tests / 0 failures, `assembleDebug`,
  `assembleDebugAndroidTest`, `lintDebug` 0 errors. See `UPDATE.md` and
  `docs/14_TESTING.md`.

**2026-09-24 — Timeline & Diary visual pass from Stitch design system**
- Timeline (`ui/timeline/TimelineScreen.kt`) redrawn to the Stitch reference:
  a centered dated header with back navigation and day-navigation chevrons, a
  2px hairline spine on a fixed 24dp+ left track anchored by paper node
  badges (30dp circles, hairline border), 24dp-radius time-stamped entry
  cards, and a themed empty state. Data flow untouched — still the read-only
  aggregation over Tasks, Habits, Expenses and Diary via `BuildTimelineUseCase`.
- Timeline entries are now tappable: diary entries open the existing Diary
  detail screen; task/habit/expense entries open their existing sections
  (Back returns to the Timeline). Made via a new `onOpenItem` callback on
  `TimelineScreen` (default no-op) — navigation architecture unchanged.
- Diary polish to the Stitch mood palette: pastel mood-pill backgrounds
  (`DiaryMoods.backgroundOf` + new `*Pastel` tokens; Happy/Sad/Stressed use the
  exact Stitch hexes, Calm/Excited harmonized to LifeOS accents), the editor's
  selected mood chips now fill with their pastel, and the Save button is a
  flat lavender pill with ink-violet label (disabled `#F4ECFF`). Day strip
  chips moved to 16dp capsules with `#E8E1EA` hairline borders. No data,
  schema, repositories or ViewModels changed.
- Verified in this environment: `:app:testDebugUnitTest` (108 tests, 0
  failures), `:app:assembleDebug` and `:app:lintDebug` (0 errors, pre-existing
  warnings only) all pass.

**2026-09-20 — Home startup, Home empty states, bottom-nav labels & predictive back**
- Cold-start freeze: `AppDatabase.warmUpOpen()` opens the SQLCipher DB on a
  background thread from app startup, so the one-time key derivation no longer
  lands on Home's first Room query; `GetHomeSummaryUseCase` computes habit
  analytics from a single completions read (`computeAnalyticsBatch`) and runs
  off the main thread (`flowOn(Dispatchers.Default)`); `BuildTimelineUseCase`
  fires its source queries concurrently. No schema/architecture change.
- Home empty-state text overlap ("No routines yet", "No activity recorded
  today") fixed by wrapping the card texts in a `Column` — the `LifeOSCard`
  Box container is unchanged.
- Bottom-nav labels are stacked (icon above text) so "Insights"/"Home"/etc. no
  longer clip on ~360dp screens; ellipsis fallback on very narrow displays.
- `android:enableOnBackInvokedCallback="true"` enables the predictive-back
  contract (targetSdk 35); every Back path was audited — none consume presses.
- Audio/capture pipeline re-audited; no fabrication where no defect exists.
- Verified in this environment: `gradle :app:compileDebugKotlin`,
  `:app:testDebugUnitTest` (88 tests, 0 failures) and `:app:lintDebug`
  (0 errors, pre-existing warnings only).

**2026-09-19 — Expenses micro UX fix**
- The existing "Add expense" `ModalBottomSheet` now opens expanded by default
  (`skipPartiallyExpanded = true`) and its body scrolls, so the whole form is
  reachable immediately across screen sizes, aspect ratios, insets and font
  scales. Design, fields, buttons, drag handle, swipe/Back dismissal unchanged.
- The selected expense category chip is now rendered in the theme's
  `colorScheme.primary` with `onPrimary` content color; exactly one category is
  highlighted and the highlight follows the existing `selectedCategory` state.
  `GlassChip` gained an optional `selected` parameter (reused, not duplicated).
- Documentation audited and updated (README, UPDATE, changelog, features,
  frontend, database, testing, known issues, file structure, release checklist).
- Verified in this environment: `gradle :app:compileDebugKotlin`,
  `:app:assembleDebug`, `:app:testDebugUnitTest` (81 tests, 0 failures) and
  `:app:lintDebug` (0 errors, 4 pre-existing warnings).

**2026-09-18 — Profile / Expenses / App Lock UI pass**
- Local profile-photo picker with persisted URI; Settings moved to Profile.
- Stitch visual treatment for Profile, Expenses, Add Expense and App Lock while
  keeping repositories/use cases and local data flows.
- Navigation Back handling and onboarding startup-gating hardened; audio
  recording/playback lifecycle hardened.

Earlier 2026-09-16/17 UI, navigation, security and LIFE Phase 18 work is
recorded in [`UPDATE.md`](./UPDATE.md) and [`docs/17_CHANGELOG.md`](./docs/17_CHANGELOG.md).

---

## 19. Known Limitations / Remaining Issues

Real, verified limitations (full list in
[`docs/16_KNOWN_ISSUES.md`](./docs/16_KNOWN_ISSUES.md)):

- **No release keystore** in the repo; a real keystore must be supplied via
  `keystore.properties` before Play submission.
- **Backup restore verification** still needs execution against representative
  valid/invalid backups on a device.
- **AI Assistant chat** does not inject real app data as context
  (`contextBlock = null`).
- **Instrumentation tests are not executed in CI or in the audit container**
  (no `adb`/emulator). The v6→v7 migration test and the expense-capture query
  test compile but must run on a real device/emulator before release.
- **No manual on-device pass** has been performed for the Habits wizard,
  check-in undo, the permission-decline paths or the inset changes; see
  `docs/14_TESTING.md` for the manual checklist.
- Lint reports **0 errors** and only pre-existing warnings (GradleDependency
  version hints, launcher resources, one `PluralsCandidate`, legacy
  `ModifierParameter`/`ObsoleteSdkInt` hints); none are errors and none are new.
- Database upgrades are explicit Room migrations; the schema is currently v7
  with committed `6.json`/`7.json` exports.

---

## 20. Development Guidelines

To keep LifeOS production-safe:

- **Architecture**: keep UI → ViewModel → use case/repository → DAO. Never let
  a screen import a DAO or open Room directly.
- **Offline-first**: do not add `INTERNET`, HTTP clients, Firebase, analytics,
  telemetry, or cloud AI. New intelligence must stay on-device.
- **Database safety**: never add a destructive fallback or rotate/delete the DB
  key; add explicit `Migration`s and bump the schema version when entities
  change. Keep `app/schemas/…/1.json` committed.
- **Navigation**: keep the nested `root_tabs` graph + outside-stacked secondary
  routes; register new screens in both `Screen.kt` and `LifeOSNavHost.kt`.
- **UI consistency**: reuse `ui/theme/` tokens and `ui/components/` rather than
  hardcoding colors/sizes; follow `docs/DESIGN.md`.
- **Security/privacy**: request permissions only when a feature needs them; keep
  PIN hashing and lockout intact; never log or upload user data.
- **Docs**: preserve historical notes and update the affected current-state
  documents (and changelog) with every change.

---

## Build status

Verified in the audit environment with the committed Gradle 8.9 wrapper +
Android Gradle Plugin 8.6.1 (AAPT2 supplied via
`-Pandroid.aapt2FromMavenOverride=/opt/aapt2-wrapper/aapt2`, wrapper invoked as
`sh ./gradlew` because the checkout is not executable there):

- `:app:compileDebugKotlin` — **PASS**
- `:app:testDebugUnitTest` — **PASS** (497 tests, 0 failures, 0 errors, 0 skipped)
- `:app:assembleDebug` — **PASS** (`app/build/outputs/apk/debug/app-debug.apk`)
- `:app:assembleDebugAndroidTest` — **PASS**
- `:app:lintDebug` — **PASS** (0 errors, 32 pre-existing warnings, 7 informational)

Instrumentation tests were not executed (no `adb`, emulator or physical device
in the audit environment). When a full Android environment is available, run:

```text
./gradlew test
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
```

and confirm the v6→v7 migration test passes before release.

## Documentation

Detailed documentation remains in [`docs/`](./docs); historical notes are
preserved and current-state corrections are recorded in the affected files.

Start with:

1. [`docs/00_PROJECT_OVERVIEW.md`](./docs/00_PROJECT_OVERVIEW.md)
2. [`docs/02_ARCHITECTURE.md`](./docs/02_ARCHITECTURE.md)
3. [`docs/DESIGN.md`](./docs/DESIGN.md)
4. [`docs/19_DEVELOPER_HANDOVER.md`](./docs/19_DEVELOPER_HANDOVER.md)
5. [`docs/16_KNOWN_ISSUES.md`](./docs/16_KNOWN_ISSUES.md)

## LIFE Phase 18 Consolidation

LIFE is integrated into the LifeOS source as a local, allow-listed controller
with repository-only data access and optional Android on-device voice input. No
cloud AI or network fallback is part of the LIFE execution path. Production
neural inference remains gated on a real validated LIFE checkpoint. See
`FINAL_RELEASE_CHECKLIST.md` and `docs/33_LIFE_INTEGRATION_PHASE18.md`.


## Permanent Habits experience

The permanent Habits navigation and tracker redesign specified in [`docs/HABITS_PERMANENT_REDESIGN_SPEC.md`](./docs/HABITS_PERMANENT_REDESIGN_SPEC.md) is implemented in this revision:

- Bottom bar is exactly **Home · Expenses · (+ Capture) · Habits · Life**; Habits is a root tab and Profile is reachable without being one.
- Room moved **v6 → v7** through an additive, populated-data migration (`MIGRATION_6_7`): new habit fields, an explicit completion outcome + target snapshot, and the `habit_checklist_items` / `habit_checklist_checks` tables. Existing DAILY/WEEKLY/CUSTOM habits keep their exact pre-v7 meaning.
- Backup format is **v2**; v1 files still restore with empty checklist defaults.
- Tick / Count / Checklist tracking, Build / Quit semantics, all frequency modes, streak math with per-habit period targets, the 12-week heatmap, celebration and share are implemented and unit-tested.
- No internet permission, account, cloud or telemetry was added; everything stays on device.

See [`UPDATE.md`](./UPDATE.md), [`docs/17_CHANGELOG.md`](./docs/17_CHANGELOG.md) and [`docs/05_DATABASE.md`](./docs/05_DATABASE.md) for the verified build/test record of this revision.
