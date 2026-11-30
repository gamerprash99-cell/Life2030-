# 09 — Frontend

There is no separate "frontend" project — the Android app itself is the
entire user-facing layer. This document covers the Compose UI structure.

## Application structure

```
app/src/main/java/com/lifeos/app/
├── MainActivity.kt              ← app entry point, sets up theme + gates
├── LifeOSApplication.kt         ← Application subclass, builds ServiceLocator
└── ui/
    ├── theme/                   ← design system (colors, type, shapes)
    ├── components/              ← shared reusable composables
    ├── navigation/               ← Screen routes + NavHost
    ├── home/                    ← Home dashboard
    ├── tasks/                   ← Tasks list
    ├── habits/                  ← Habits dashboard + detail + editor/wizard + shared visuals
    ├── expenses/                ← Expenses list + add
    ├── diary/                   ← Diary list + AI draft flow
    ├── timeline/                ← Unified daily timeline
    ├── capture/                 ← Photo/Video/Audio/Thought capture
    ├── insights/                ← Weekly AI review
    ├── search/                  ← Global search
    ├── ai/                      ← AI Assistant chat
    ├── settings/                ← Settings screen
    └── onboarding/              ← First-launch intro
```

## Pages / Routes

Defined in `ui/navigation/Screen.kt` as a sealed class, wired into a single
`NavHost` in `ui/navigation/LifeOSNavHost.kt`:

| Route | Screen | Details |
|---|---|---|
| `home` | `HomeScreen` | Start destination: live Open-Meteo weather pill, Mic (Gemini AI audio transcription), top-bar App Lock, tasks/habits/spend/activity |
| `tasks` | `TasksScreen` | Tasks list with priority, repeat rules, and reliable exact alarms |
| `habits` | `HabitsScreen` | Permanent root tab: date strip, filters, score, cards, archive/restore |
| `habits/edit?habitId={habitId}&wizard={wizard}` | `HabitEditorScreen` | Guided 10-step first-habit wizard, or full normal form for add/edit |
| `habits/{habitId}` | `HabitDetailScreen` | Stats, clickable 12-week heatmap, day actions, reminder, share, archive/delete |
| `expenses` | `ExpensesScreen` | Permanent root tab (manual expenses): monthly spend, budget, transactions |
| `diary` | `DiaryHomeScreen2` | Editorial Paper & Warm Ink diary home: date strip + memory dots, live weather, mood filter, rich cards, favorites |
| `diary/{entryId}` | `DiaryDetailScreen` | Entry title, rich body, photos, inline voice memo playback, live weather |
| `diary/search`, `diary/calendar`, `diary/insights` | `DiarySearchScreen`, `DiaryCalendarScreen`, `DiaryInsightsScreen` | Search, month calendar (prev/next month navigation), local insights |
| `life` | `LifeTimelineScreen` | Permanent root tab: chronological memory timeline + top-bar App Lock button |
| `audio_transcribe` | `AudioTranscribeScreen` | Gemini AI audio transcription (`gemini-3.5-transcribe`) + Google AI voice (`LifeVoiceInputController`) |
| `audio_recorder`, `audio_player/{captureId}` | `AudioRecorderScreen`, `AudioPlayerScreen` | Real `MediaRecorder` / `MediaPlayer` voice capture & playback |
| `search` | `GlobalSearchScreen` | Global search across Tasks, Expenses, Diary, Captures |
| `profile`, `settings`, `settings/app_lock` | `ProfileScreen`, `SettingsScreen`, `AppLockSetupScreen` | Profile, App Lock status + instant lock, exact alarms & battery reliability, backup/restore |

*(Retired routes: `notes`, `note/{noteId}`, `insights`, `ai_assistant`, and Settings' `AutoCaptureCard` have been removed.)*

Bottom navigation bar (`ui/components/LifeOSBottomBar.kt`) renders the
permanent information architecture **Home · Expenses · (+ Capture) · Habits ·
Life**. The four tabs live in the `root_tabs` graph with
`savedState`/`restoreState`; Capture is a raised centre *action* that opens
the full-window Capture hub and is never a selected tab. Profile left the bar
but stays reachable from the Home avatar and the Life hub, with Settings, App
Lock and backup underneath it. There is no user-facing Insights destination.
Tasks, Expenses, Diary, Timeline, Search and Snap stack above the tabs as
track modules.

## State management

- **Pattern**: One `ViewModel` per screen, exposing `StateFlow`s.
- **No external state library** (no Redux/MVI framework) — this is plain
  Android Architecture Components (`androidx.lifecycle.ViewModel` +
  Kotlin `StateFlow`/`Flow`).
- **ViewModel construction**: via `core/di/LambdaViewModelFactory` (in
  `core/di/LocalServiceLocator.kt`) — a tiny generic factory that lets each
  ViewModel take constructor parameters (repositories) without Hilt.
  Example from `ui/tasks/TasksScreen.kt`:
  ```kotlin
  val viewModel: TasksViewModel = viewModel(
      factory = LambdaViewModelFactory { TasksViewModel(locator.taskRepository) }
  )
  ```

## Dependency access pattern

`core/di/LocalServiceLocator.kt` defines a `CompositionLocal`:
```kotlin
val LocalServiceLocator = staticCompositionLocalOf<ServiceLocator> { error(...) }
```
Provided once in `MainActivity.kt`:
```kotlin
CompositionLocalProvider(LocalServiceLocator provides serviceLocator) { ... }
```
Every screen then does `val locator = LocalServiceLocator.current` to reach
repositories, the AI layer, and settings.

## Forms

Forms are per-screen Compose layouts — mostly `OutlinedTextField`s inside
sections, sheets or dialogs (Tasks, Expenses, Diary). The permanent
Habits flow is the largest: `HabitEditorScreen.kt` hosts both a 10-step
guided wizard (name → icon → colour → Build/Quit → frequency → tracking →
reminder → category/Timeline → review → create) and the full normal form used
for later edits, with per-step validation, an unsaved-changes guard and an
explicit error state at save time. There is still no shared form framework.

## UI system / Design system (Editorial Paper & Warm Ink — 2026-11-30)

`ui/theme/`:
- `Color.kt` — Editorial Paper & Warm Ink palette (light: archival cotton paper `#F7F2E8`, ivory cards `#FFFDF9`, espresso ink `#1C1917`, deep ink forest `#1B3B34`, burnt terracotta `#B84A2E`, antique ochre `#B8862D`; dark: warm charcoal folio `#121110`, graphite cards `#1C1A18`, warm linen `#F2ECE1`, eucalyptus sage `#74C9AE`)
- `DiaryDesign2.kt` — Editorial Paper & Warm Ink tokens tailored for Diary surfaces, ruled paper lines, memory dots, and mood chips
- `Type.kt` — Material 3 `Typography` scale
- `Shape.kt` — rounded corner tokens
- `Theme.kt` — `LifeOSTheme()` composable wiring light/dark `ColorScheme`s + `LocalGlassColors`

`ui/components/`:
- `LiquidGlass.kt` / `GlassCard.kt` — paper-and-ink card surfaces, hairline borders, and subtle paper-grain `LifeOSAmbientBackground`
- `LifeOSBottomBar.kt` — 5-slot bottom navigation bar (`Home · Expenses · + Capture · Habits · Life`) with terracotta active-tab indicator
- `LiveWeatherBanner.kt` — shared `LiveWeatherPill` + dynamic weather icons powered by key-free Open-Meteo data
- `ReminderTimePickerDialog.kt` — shared Material 3 `TimePicker` dialog for Tasks and Habits

## Error handling / Loading states

Each ViewModel handles its own errors locally and exposes them via `StateFlow`s rendered honestly in UI states (e.g., `DiaryWeather.Unavailable(UnavailableReason.NETWORK_UNAVAILABLE)` when offline, `DiaryEditorState.errorMessage`, `SettingsViewModel.exportStatus`).

## API communication

All personal data stays strictly on-device in Room + SQLCipher. Network calls are limited to two explicit user-facing features:
1. **Key-free Open-Meteo Live Weather** (`OpenMeteoWeatherSource` in `data/repository/WeatherRepository.kt`): fetches current temperature and WMO weather code with a 15-minute coordinate-rounded cache; degrades honestly when offline.
2. **Gemini AI Audio Transcription** (`gemini-3.5-transcribe` via Firebase AI Logic + App Check) alongside **Google AI Voice** (`LifeVoiceInputController`) when explicitly invoked from Home Mic or Capture Hub.

## Reusable components

- `GlassCard` / `GlassChip` (`ui/components/GlassCard.kt`)
- `LifeOSBottomBar` (`ui/components/LifeOSBottomBar.kt`) — Home, Expenses,
  ＋ Capture, Habits, Life with animated selected pills and a raised centre action
- `ui/habits/HabitVisuals.kt` — the Habits-only iris accent, score ring,
  mini heatmap, celebration/confetti overlay, share helpers and reduced-motion
  detection
- `ReminderTimePickerDialog` (`ui/components/ReminderTimePickerDialog.kt`)

There is currently no dedicated shared component for buttons, text fields,
or list rows — each screen builds its own `AlertDialog`/`OutlinedTextField`
combinations inline. This is a documented opportunity for future
consolidation (see `docs/18_ROADMAP.md`).

## Shared presentation components

- `LifeOSTopBar` (`ui/components/LifeOSTopBar.kt`) — consistent primary/secondary screen header
- `LifeOSBottomBar` — persistent Home/Notes/Capture/Habits/Life navigation
- `LifeOSCard` / `LifeOSGradientButton` / `LifeOSBadge` — shared tactile surfaces and actions

## Current-state addendum — 2026-09-16

This document remains part of the LifeOS documentation set. Current UI/UX, motion, responsive and accessibility rules are centralized in [`DESIGN.md`](./DESIGN.md). The current Intelligence implementation is local/offline and requires no external AI provider or API key. Build/test statements are only considered verified when the exact command has been executed in a real Android/Gradle environment.

## Current implementation snapshot — 2026-09-16

The 2026-09-16 frontend pass maps the Stitch HTML reference into native Compose components: shared header, floating selected navigation, rounded cards, quick actions, animated progress, and full-screen capture studio.

## 2026-09-18 UI integration notes
The supplied Stitch screens are implemented as native Jetpack Compose rather than embedded HTML. Profile, Expenses, Add Expense, and App Lock preserve real application state and callbacks. Profile photo selection uses Android's document picker and stores only the selected local content URI in DataStore.
