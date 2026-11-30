# 17 — Changelog

## Important note on how this document was produced

⚠️ **NOT VERIFIED FROM GIT HISTORY** — this repository, as delivered, has no
`.git` directory, so there is no commit log to reconstruct a chronological
history from. The entries below are organized by **development session**
(as the code was authored) rather than by git commits, since that's the
only history that actually exists to draw from. Per the instructions
governing this document, no history has been fabricated beyond what can be
directly inferred from the current state and structure of the code.

Once this repository is pushed to GitHub (`docs/12_GITHUB_WORKFLOW.md`),
all *future* entries in this file should be generated from real `git log`
output.

---

## [Unreleased] — Editorial Paper & Warm Ink Full-App & Diary Redesign, Top-Bar App Lock, Auto Exact Alarms & Key-Free Live Weather (2026-11-30)

### Added
- **Key-free real-time weather (`OpenMeteoWeatherSource`, `LiveWeatherBanner.kt`)**: live Open-Meteo current weather (no API key, 15-minute coordinate-rounded cache, WMO weather code mapping, honest `NETWORK_UNAVAILABLE` offline state) displayed on Home and Diary via `LiveWeatherPill` and `DiaryWeatherRow`.
- **Top-bar App Lock (`HomeScreen.kt`, `LifeTimelineScreen.kt`, `SettingsScreen.kt`)**: 48dp Lock/LockOpen action in Home and Life Timeline headers (locks immediately when PIN is active; opens `AppLockSetup` when off) plus Settings App Lock status card with instant "Lock LifeOS now".
- **Automatic exact alarm permission & battery reliability (`AndroidManifest.xml`, `PermissionManager.kt`, `SettingsScreen.kt`)**: declared `USE_EXACT_ALARM` alongside `SCHEDULE_EXACT_ALARM` for automatic on-time Android 13+ alarms and added a Background Battery Reliability row in Settings.
- **Unit tests**: `OpenMeteoWeatherTest.kt` covering JSON parsing, WMO code labels, 15-minute cache, offline fallback, and repository integration.

### Changed
- **Editorial Paper & Warm Ink design system**: unified light mode (archival cotton paper `#F7F2E8`, ivory cards `#FFFDF9`, espresso ink `#1C1917`, deep ink forest `#1B3B34`, burnt terracotta `#B84A2E`, antique ochre `#B8862D`) and warm charcoal folio dark mode (`#121110`, `#1C1A18`, `#F2ECE1`, `#74C9AE`, `#EA8B6D`, `#E3BA66`) across `Color.kt`, `Theme.kt`, `DiaryDesign2.kt`, `LiquidGlass.kt`, `LifeOSBottomBar.kt`, and `LifeOSKitExtras.kt`.
- **Diary full overhaul**: `DiaryHomeScreen2` (date strip with terracotta memory dots, Today jump, `LiveWeatherPill`, mood filter chips, daily stats ribbon, rich cards with Coil photo thumbnails, voice memo & place stamps, one-tap favorite toggle), `DiaryEditor` (ruled/plain paper toggle, live word + character counter, 100% functional 4-button toolbar with dead stubs removed), `DiaryDetailScreen` (title, inline `DetailVoiceMemoCard` playback, live weather), `DiaryInsightsScreen`.

### Fixed
- **Diary Calendar previous-month navigation (`DiaryCalendarScreen.kt`)**: fixed `onPreviousMonth` button being disabled on the current month.

### Removed
- **AI Assistant chat**: removed `Screen.AiAssistant`, `AiAssistantScreen` route, and Home `AiNudge`.
- **Automatic Expense Capture**: removed `AutoCaptureCard` from Settings and removed `TransactionCaptureService`, `BIND_NOTIFICATION_LISTENER_SERVICE`, and notification-listener `<queries>` from `AndroidManifest.xml`.

### Preserved
- **Gemini AI Audio Transcription** (`gemini-3.5-transcribe` via Firebase AI Logic + App Check), **Google AI Voice** (`LifeVoiceInputController`, Home Mic button, Capture Hub Transcribe Audio, `AudioRecorderScreen`, `AudioPlayerScreen`), **Manual Expenses** (`ExpensesScreen` root tab), and **Room schema v7** (no schema changes or migrations).

---

## [Unreleased] — Permanent redesign: Notes retired, Expenses in bottom nav, Life becomes Timeline, Audio is real (2026-11-01)

### Navigation / IA
- Bottom bar is now exactly **Home · Expenses · (+ Capture) · Habits · Life**.
  Expenses replaced Notes as the second root tab and opens the existing
  `ExpensesScreen` directly; tapping it switches tabs rather than pushing on
  top of Home.
- The retired `notes` / `note/{noteId}` routes and every Notes screen,
  ViewModel and repository entry point were removed; no obsolete Notes
  navigation route remains accessible.
- `Screen.kt` removed `Screen.Notes` and `Screen.NoteEditor`; added
  `Screen.AudioCapture` and `Screen.AudioPlayer`; `routeForTimelineItem`
  routes photo/video/audio captures to the viewer/player and track-module
  items to their tabs.
- `LifeOSNavHost.kt`: `Screen.Expenses` is now a primary tab; `Screen.Life`
  opens `LifeTimelineScreen`; added `AudioCapture`/`AudioPlayer` destinations;
  `LifeOSNavHost.switchTab` used for tab links.

### Life tab → chronological Timeline
- `ui/life/LifeScreen.kt` (module dashboard) deleted; replaced by
  `LifeTimelineScreen.kt` + `LifeTimelineViewModel.kt`.
- Timeline groups diary entries, completed tasks, habit check-ins, expenses,
  photos, videos and voice captures under the day they happened, newest first.
- Read-only aggregation through `BuildLifeTimelineUseCase.kt` +
  `TimelineMapping.kt` + `TimelineDayGrouping.kt`; no duplicate storage, no
  demo data.

### Audio — real working offline feature
- `VoiceRecording.kt` (`LifeOSAudioRecorder`): `MediaRecorder` microphone
  recording with RECORD_AUDIO requested on tap (never at launch),
  pause/resume/stop/cancel, measured amplitude waveform, real duration/size,
  takes under 700 ms discarded, every failure path releases the mic and
  deletes the partial file.
- `VoiceAudioPlayer.kt`: single shared `MediaPlayer` transport —
  play/pause/resume/seek/progress/completion/error handling; only one clip
  plays at a time; missing file resolves honestly.
- `AudioRecorderScreen.kt` + `AudioPlayerScreen.kt`: full-window recorder and
  player flows; Capture hub's Audio tile opens the recorder.

### Design system
- New palette: background `#FDF8FF`, soft lavender `#F3EDF7`, deep purple
  `#21005D`, warm terracotta/gold/sage accents; identity gradient is deep
  purple → plum → clay.
- Shared components: `LifeOSTimelineItem`, `LifeOSDateHeader`,
  `LifeOSRecordingControls`, `LifeOSWaveformSeek`, `LifeOSAudioPlayer`,
  `LifeOSTextField`, `LifeOSLoadingState`.
- Splash icon background deep purple (#21005D); `values/colors.xml` added.

### Data safety
- Room schema unchanged (v7). The `notes`/`note_folders` tables and
  `NoteRepository` are retained solely so backups taken by earlier builds
  still decode/restore losslessly; nothing in the app exposes Notes, and no
  destructive migration was introduced.
- No `INTERNET` permission; no Firebase/cloud/external AI/telemetry; all
  data stays on-device.

### Verification (executed)
```text
sh ./gradlew :app:testDebugUnitTest    → BUILD SUCCESSFUL, 506 tests, 0 failures
sh ./gradlew :app:assembleDebug        → BUILD SUCCESSFUL
```
- `connectedDebugAndroidTest` — not executed (no adb/emulator/device in this environment).
- `:app:lintDebug` — could not complete (environment resource constraints); no `@Suppress`/disabled tests/commented-out code used anywhere.

---

## [Unreleased] — Habits undo, wizard chrome and audit fixes (2026-10-31)

### Reported fixes
- **Habit wizard step 1**: the primary tab bar no longer renders under the
  wizard, and the editor owns its bottom inset once, removing the oversized
  blank blocker around Continue. Scrollability, all 10 steps and the
  unsaved-changes guard are unchanged.
- **Habit check-in undo**: `HabitsViewModel` gained day-scoped
  `setTickForDay`/`undoCheckIn` and a repeated-tap guard; the dashboard raises
  an **Undo** snackbar after a check-in, Done says "tap to undo" for screen
  readers, and a Count habit can still be decremented after reaching its
  target. Room rows stay keyed by `(habitId, dateEpochDay)`, so no duplicates
  are possible and history is preserved.
- **Back consistency**: the editor's header arrow and system Back now share one
  step-aware handler.

### Other verified fixes
- Home recent activity routes each timeline type to its real destination
  (previously every row opened the Snap viewer).
- One inset per destination: Habit editor, Note editor, AI assistant and
  Capture hub own their insets; Snap camera overlays and the nested
  Timeline/Settings/Expenses Scaffolds no longer repeat the host's insets.
- Declining the notification or exact-alarm prompt no longer cancels habit or
  task creation; the entity is saved and the reminder degrades to the
  permission-free scheduler path.

### Tests
- New: `TimelineNavigationTest` (5 cases) and new inset-ownership/
  bottom-bar-visibility cases in `BottomBarVisibilityTest`.
- Full results are recorded in `docs/14_TESTING.md` and `UPDATE.md`.

---

## [Unreleased] — Permanent Habits experience (2026-10-30)

### Navigation / IA
- Bottom bar is now exactly **Home · Notes · ＋ Capture · Habits · Life**
  (`bottomNavItems`). Habits was promoted from a stacked module to a permanent
  root tab inside `root_tabs`; its selected date and scroll state survive tab
  switches.
- Profile left the bottom bar but remains a first-class stacked destination
  reachable from the Home avatar and the Life hub; Settings, App Lock and
  backup are unchanged underneath it. There is no user-facing Insights route.
- Added the `habits/edit?habitId={id}&wizard={bool}` route (declared before
  `habits/{habitId}`) and wired the detail screen's edit action.

### Habits feature
- Dashboard: animated week date strip (past days only, "Today" shortcut),
  All/Due/Completed filters with counts, live Habit Score with a neutral rest
  state, habit cards with streak, schedule, tracking control, 28-day mini
  heatmap, overflow actions, archived sheet with restore, delete confirmation,
  and a calm celebration with confetti, milestone copy and local share.
- First-habit guided wizard (10 steps) and the full add/edit form, both in
  `HabitEditorScreen.kt`: Build/Quit, Tick/Count/Checklist, every schedule,
  icon and colour pickers, reminder time + repeat, category, Timeline toggle,
  review, per-step validation and an unsaved-changes guard.
- Detail: hero + streak, 2×2 stats, day action card (tick, count, checklist,
  Quit "stayed on track" / "I slipped"), clickable 12-week heatmap with day
  backfill, schedule/reminder card, archive/delete/share.
- Build/Quit semantics and explicit outcomes: a blank day is never auto-marked
  as a success or a miss; unscheduled days never break a streak.
- Home now lists only habits actually due today (met N-per-week targets drop
  out), uses the same completion rule as Habits, and routes checklist habits
  to the Habits tab instead of faking a tick. Timeline milestones carry
  honest subtitles and respect the per-habit Timeline toggle.

### Database
- Room **v6 → v7** (`MIGRATION_6_7`), purely additive over populated data:
  `habits.description/colorArgb/habitType/trackingMode/scheduleType/
  daysOfWeekCsv/daysOfMonthCsv/timesPerPeriod/showOnTimeline`,
  `habit_completions.outcome/targetCount`, and the new
  `habit_checklist_items` / `habit_checklist_checks` tables + indexes.
- Existing DAILY/WEEKLY/CUSTOM habits keep their exact pre-v7 meaning via
  `HabitScheduleType.LEGACY`; v6 completions read back as DONE with a
  "use current goal" target snapshot.
- Backup format **v2** adds the checklist tables; v1 files still restore with
  empty defaults. Deleting a habit now also removes its checklist rows and
  reminder.
- Fixed reminder reconciliation so an explicit repeat change (e.g. daily →
  weekdays) now updates an existing reminder instead of being ignored.

### Verification (executed)
```text
sh ./gradlew :app:compileDebugKotlin   → BUILD SUCCESSFUL
sh ./gradlew :app:testDebugUnitTest    → BUILD SUCCESSFUL, 486 tests, 0 failures
sh ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
                                       → BUILD SUCCESSFUL, lint 0 errors / 32 pre-existing warnings
```
- New/updated tests: `HabitStatsCalculatorTest` (all schedule modes, quota
  periods, outcome/target snapshots), `AppDatabaseSchemaTest` (v7, 11 tables),
  `AppDatabaseMigrationTest.migrate6To7_*` (populated data, compiled only —
  no emulator), `BackupSerializationTest` (v2 checklist round-trip),
  `BottomNavItemsTest`.
- Not executed: `:app:connectedDebugAndroidTest` (no device/emulator in the
  build environment).

### Privacy
- No internet permission, account, cloud, telemetry or new third-party
  network dependency was added. All habit data stays in the SQLCipher-backed
  local database.

## [0.2.0] — Hardening pass

### Security
- PIN/recovery hashing upgraded from a single SHA-256 to PBKDF2-HMAC-SHA256
  (120,000 iterations, random 16-byte salt); legacy v1 hashes still verify
- Brute-force lockout added to `SettingsStore` (5 attempts, escalating to 16 min)
- Room database encrypted at rest with SQLCipher; passphrase wrapped by an
  Android Keystore AES-GCM key (`DatabasePassphraseProvider`)
- Removed dead biometric code (`AppLockManager`, `androidx.biometric`,
  `USE_BIOMETRIC` permission); App Lock is PIN-only

### Added
- Recurring tasks now roll over on completion (`RepeatRuleCalculator`)
- Full Add Task dialog: description, category, priority and repeat rule
- JVM unit test suite (PIN hashing, habit stats, repeat rules, date math,
  offline intelligence, backup serialization)
- Optional release signing via `keystore.properties` (`keystore.properties.example`)

### Fixed
- Backup restore now runs in a single database transaction
- Deleting a habit removes its `habit_completions` rows
- Version bumped to `0.2.0` (`versionCode` 2)

### Changed
- CI now runs `gradle test assembleDebug assembleRelease`

---

## [0.1.0-phase1-6] — Current state (`app/build.gradle.kts` `versionName`)

### Added — Core data & architecture
- Room database with 7 tables: `notes`, `tasks`, `habits`, `habit_completions`,
  `expenses`, `diary_entries`, `captures` (`data/db/`)
- Repository layer for each feature (`data/repository/`)
- Manual dependency-injection container, `ServiceLocator` (`core/di/`)
- Glassmorphism design system (`ui/theme/`, `ui/components/GlassCard.kt`)

### Added — Features
- Notes with rich-text blocks (paragraph, heading, bullet, numbered, checklist)
- Tasks with priority, due dates, overdue tracking, "keep for tomorrow"
- Habits with real streak calculation and a 12-week GitHub-style heatmap
- Expenses with categories and monthly totals
- Diary with mood tagging
- Unified Timeline aggregating all of the above by date/time (computed live, not stored)
- Global search across Notes/Tasks/Expenses/Diary (plain SQL `LIKE`)
- Home dashboard combining live task/habit/expense data

### Added — AI layer
- Real Anthropic API integration (`core/ai/AiClient.kt`)
- Note AI actions (summarize, rewrite, extract tasks, etc.)
- AI diary drafting with mandatory human-review flow
- AI weekly review summaries
- AI Assistant chat screen

### Added — Capture
- Photo capture via CameraX (`ui/capture/CameraCaptureScreen.kt`)
- Video capture via CameraX `VideoCapture`/`Recorder` (`ui/capture/VideoCaptureScreen.kt`)
- Audio capture via `MediaRecorder` (`ui/capture/AudioCaptureScreen.kt`)
- Text "thought" capture

### Added — Security / access control
- App Lock via biometric/PIN (`core/security/AppLockManager.kt`)
- `android:allowBackup="false"` + backup/data-extraction exclusion rules

### Added — Reminders
- Per-item WorkManager reminder scheduling (`core/reminders/`)
- Notification permission requested only when the user enables Reminders in Settings

### Added — Backup
- Full JSON export of all tables (`data/repository/BackupRepository.kt`)
- Share exported backup via Android's system share sheet (`FileProvider`)

### Added — Onboarding
- 4-page first-launch introduction (`ui/onboarding/OnboardingScreen.kt`)

### Added — Documentation
- Full `/docs` knowledge base (this file and its 24 siblings), created in
  this same working session, grounded in a direct audit of the code above

### Known limitations at this version
See `docs/16_KNOWN_ISSUES.md` for the complete, current list. Headlines:
missing Gradle wrapper scripts, no release signing config, backup restore
has no UI, task recurrence is inert, no automated tests, database/API key
not encrypted at rest.

### Breaking changes
Not applicable — this is the first tracked version.

### Security
See `docs/08_SECURITY.md` for the full classified findings list from this version.

---

## Future entries

Every subsequent version should follow this format:

```
## [x.y.z] — YYYY-MM-DD

### Added
### Changed
### Fixed
### Removed
### Security
### Breaking Changes
```

...and should be generated from real `git log`/PR history, not reconstructed
from reading code after the fact.

## 2026-09-16 — Figma-led UI/UX polish pass

- Created a new Figma design reference file for the LifeOS 2026 visual system: premium lavender/violet surfaces, rounded cards, grouped settings, onboarding, app-lock UX, and motion timings.
- Added shared Compose UI primitives for LifeOS cards, gradient CTAs, badges, section headers, Intelligence cards, and animated press feedback.
- Refined LifeOS theme colors, typography, spacing and shape tokens around the existing purple/lavender direction while preserving dark mode.
- Refined Home with stronger hierarchy, animated task progress, responsive sections and local Intelligence presentation using existing ViewModel data.
- Redesigned onboarding presentation with animated page transitions and Android JSON backup restore entry point.
- Added JSON restore through Android Storage Access Framework to onboarding and Settings, routed through the existing BackupRepository.
- Refined Settings into grouped sections and retained existing App Lock, reminder, Intelligence and backup behavior.
- Refined the existing Navigation Compose bottom bar with animated selected-state pills while keeping the existing NavController/navigation architecture.
- Refined App Lock setup option cards and CTA styling without changing the existing biometric/PIN security model.
- No Room schema changes, cloud services, external AI APIs, analytics, telemetry or INTERNET permission were introduced.

Verification: archive integrity checked after the source update. Full Android Gradle build/test execution remains dependent on a Gradle/Android SDK environment being available.

## 2026-09-16 — Documentation and Figma design-system correction

- Added `docs/DESIGN.md` as the current visual/UI/UX and motion specification.
- Updated the root README to describe the current local Intelligence Engine and current UI architecture accurately.
- Corrected stale documentation that still described the removed Anthropic/cloud AI implementation.
- Corrected stale documentation that still described backup restore as UI-unreachable after the current restore entry points were added.
- Kept historical changelog entries intact rather than rewriting project history.
- Documented the limitation that Android build/test verification is still unavailable in the supplied environment because the project snapshot has no Gradle wrapper and no usable local Android Gradle environment.

## Current implementation snapshot — 2026-09-16

2026-09-16: Integrated the Stitch LifeOS visual direction into native Compose screens, redesigned Life Capture as a full-screen studio, refreshed primary navigation, and added predictable Back handling.


## 2026-09-16 — Stitch Home dashboard and PIN-only App Lock

### Changed
- Reworked the native Compose Home screen to match the supplied Stitch Today dashboard direction while preserving existing Home ViewModel/repository data and actions.
- Added top-right Search, Settings and Profile actions. Settings was removed from the bottom navigation; Profile is a local navigation destination.
- Preserved the existing bottom navigation architecture and feature destinations.

### Fixed
- Hardened system Back handling at the NavController level so secondary routes pop through the same stack used by visible Back actions.

### Security
- Removed the biometric App Lock option and biometric runtime implementation. App Lock is now `NONE` or `PIN` only.
- Removed the AndroidX Biometric dependency and unused `AppLockManager`.
- Legacy stored `BIOMETRIC` values resolve to `NONE` because there is no safe PIN secret to infer from an old biometric-only configuration.

### Verification
- Source archive was inspected and modified locally. Full Android Gradle compilation/tests could not be executed because the supplied snapshot has no Gradle wrapper and this environment has no installed Gradle/Android SDK.

## 2026-09-17 — LIFE Phase 18 Consolidation
- Consolidated LIFE controller, bounded session/context model, local voice bridge, and allow-listed navigation into the supplied latest LifeOS source tree.
- Preserved existing Room/repository/navigation architecture.
- Added final release checklist and Phase 18 documentation.
- Android build verification remains pending because the supplied project has no Gradle wrapper and the verification environment has no system Gradle.

## 2026-09-18
### UI / interaction
- Added local profile-photo selection and persistence.
- Removed the Home Settings action in favor of Profile → Settings.
- Updated Profile, Expenses, Add Expense, and App Lock Compose UI from the supplied Stitch direction.
- Added navigation Back handling and fixed onboarding completion startup gating.
- Hardened audio recording and playback lifecycle.


## 2026-10-31 — Permanent Habits redesign specification (documentation only)

### Added
- `docs/HABITS_PERMANENT_REDESIGN_SPEC.md`: implementation specification based on the user's Home screenshot and habit-tracker video.
- `NEXT_SESSION.md`: handoff for the next Claude Code implementation session.

### Updated
- `README.md`: links to the planned Habits specification and handoff.
- `UPDATE.md`: records repository audit and documentation-only scope.

### Not changed
- No Kotlin source, Compose screen, navigation, Room entity/DAO/schema/migration, reminder logic, backup format, tests or runtime behaviour.
- No build, lint, emulator or instrumentation test was run for this planning pass.
