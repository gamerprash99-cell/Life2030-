# LifeOS — Current Product & UI Contract

**Status:** authoritative, current as of 2026-11-30
**Supersedes (for the areas it covers):** the historical Aurora Noir / pastel token tables and older information-architecture notes in `UI_UX_FLOW_NAVIGATION.md` and `REDESIGN_PLAN.md`.

This document is the single source of truth for *what LifeOS is right now*. Where
an older document disagrees with this one, this one wins for implementation
decisions, and the older document is retained as history (it records a phase, not
the current contract). Compare against the code before trusting any spec,
including this one.

---

## 1. Product premise

LifeOS is one private, local-first personal memory system. Captures, diary
entries, tasks, habits, and manual spending records are facets of a single body
of personal data stored locally in an encrypted SQLCipher Room database,
connected by time, search, tags and clear routes between them.

Two product promises are non-negotiable:

1. **Local-first storage with narrowly scoped online helpers.** All personal data
   (diary, tasks, habits, manual expenses, captures) lives exclusively in the
   on-device SQLCipher database (`lifeos.db`) and app-private storage — there is
   no cloud database, no user account, no analytics/telemetry, and no automatic
   data upload. Network access is strictly limited to two explicit user-facing
   capabilities:
   - **Key-free live weather** via Open-Meteo (`https://api.open-meteo.com/v1/forecast`,
     15-minute coordinate-rounded cache, no API key) displayed on Home and Diary.
   - **Gemini AI audio transcription** (`gemini-3.5-transcribe` via Firebase AI
     Logic + App Check) alongside **Google AI voice input** (`LifeVoiceInputController`)
     when explicitly triggered by the user.
2. **Data honesty.** Every number shown to the user is derived from persisted
   local data, or the UI shows a truthful empty/unavailable state (including
   `NETWORK_UNAVAILABLE` when offline for weather). No fabricated statistics, no
   fake trends, no dead stub buttons.

---

## 2. Information architecture (the five destinations)

Primary navigation is exactly five slots: **Home · Expenses · (+ Capture) ·
Habits · Life**. Notes was retired from the product (see `UPDATE.md`
2026-11-01); Expenses took its slot as a stateful root tab.

| Slot | Kind | Route |
|---|---|---|
| Home | Stateful root tab | `home` |
| Expenses | Stateful root tab | `expenses` |
| Capture | **Action, not a tab** — a raised centre button opening a full-window flow | `capture` |
| Habits | Stateful root tab | `habits` |
| Life | Stateful root tab | `life` |

Only `home`, `expenses`, `habits` and `life` live inside the `root_tabs` graph
and are saved/restored per tab. Capture is intentionally *not* a stateful tab:
it opens the Capture hub overlay and is never a selected destination.

> Permanent Habits update (2026-10-30): the fourth slot changed from Insights
> to Habits. Insights is not a user-facing destination, and Profile left the
> bar (it remains reachable from the Home avatar and the Life hub, with
> Settings, App Lock and backup below it).

Every other screen is a **track module**: it stacks on top of the active tab and
system Back dismisses it one level at a time. Modules are **not** removed from the
product just because they are not in the bottom bar.

### 2.1 Module entry points

| Module | Route(s) | Reached from |
|---|---|---|
| Tasks | `tasks` | Home quick action · Home overdue banner · Timeline |
| Habits | `habits`, `habits/{habitId}`, `habits/edit?habitId=&wizard=` | Bottom-nav root tab · Home quick action · Home habits "See all" · Timeline |
| Expenses (manual) | `expenses` | Bottom-nav root tab · Home "Spent today" tile · Timeline |
| Diary | `diary`, `diary/{entryId}`, `diary/search`, `diary/calendar`, `diary/insights` | Home "Diary" quick action · global search · Timeline |
| Timeline | `life` | Bottom-nav root tab · Home "Recent activity" See all · after posting a Snap |
| Global search | `search` | Home header search · Life Timeline header |
| Audio & Gemini Transcription | `audio_transcribe`, `audio_recorder`, `audio_player/{captureId}` | Home Mic button · Capture hub (Audio / Transcribe Audio) · Timeline |
| Profile / Settings / App Lock | `profile`, `settings`, `settings/app_lock` | Home & Life Timeline top-bar Lock icon (instant lock or setup) · Home avatar → Profile → Settings |
| Snap / capture viewer | `snap`, `snap/view/{captureId}` | Capture hub (Photo/Video) · Home "Quick capture" · recent-activity item · search · Timeline |

> Retired features (2026-11-30): `Screen.AiAssistant` (AI Assistant chat) and
> Automatic Expense Capture (`AutoCaptureCard`, `TransactionCaptureService`
> notification listener) have been removed. Gemini AI audio transcription and
> Google AI voice input remain active.

### 2.2 Full-window routes (bottom bar hidden)

The primary bottom bar is hidden on: the Diary composer, `AppLockSetup`, `Snap`,
`Capture`, `GlobalSearch`, `HabitEditor`, `AudioCapture`, `AudioPlayer`, and
`AudioTranscribe`. Each of these owns the window and its own insets. See
`ui/navigation/BottomBarVisibility.kt` — the rule is one testable fact
(`shouldShowBottomBar`), not a scattered boolean.

### 2.3 Navigation rules

- Literal routes are declared **before** parameterised routes
  (`diary/search` before `diary/{entryId}`) so a literal is never swallowed.
- Root-tab taps use `popUpTo(startDestination) { saveState = true }` +
  `launchSingleTop` + `restoreState`, so a tab's stack is preserved.
- Detail screens stack above their originating context; Back returns to it.
- A screen that is reachable from several places must return to where it was
  opened, not to a fixed tab.
- `enableOnBackInvokedCallback` is honoured; no Back press is silently swallowed.

---

## 3. Design language — "Editorial Paper & Warm Ink" (2026-11-30)

LifeOS uses a unified **Editorial Paper & Warm Ink** visual system across every
screen and shared component (`ui/theme/Color.kt`, `Theme.kt`, `DiaryDesign2.kt`,
`LiquidGlass.kt`, `LifeOSBottomBar.kt`, `LifeOSKitExtras.kt`), superseding the
historical Aurora Noir, Lumen, and pastel-pink experiments.

| Role | Light (Archival Cotton Paper) | Dark (Warm Charcoal Folio) | Token |
|---|---|---|---|
| Canvas | `#F7F2E8` | `#121110` | `LifeOSBackgroundLight/Dark` |
| Surface (card) | `#FFFDF9` | `#1C1A18` | `LifeOSSurfaceLight/Dark` |
| Surface variant (recessed) | `#EFE9DC` | `#262320` | `LifeOSSurfaceVariantLight/Dark` |
| Primary ink / text | `#1C1917` | `#F2ECE1` | `LifeOSTextPrimary*` |
| Secondary ink / text | `#5E564E` | `#B5ABA0` | `LifeOSTextSecondary*` |
| Primary (Deep Ink Forest / Eucalyptus Sage) | `#1B3B34` | `#74C9AE` | `LifeOSPrimary` / scheme `primary` |
| Secondary (Burnt Terracotta Wax Seal) | `#B84A2E` | `#EA8B6D` | `LifeOSSecondary` |
| Tertiary (Antique Ochre / Warm Gold) | `#B8862D` | `#E3BA66` | `LifeOSTertiary` / semantic `gold` |
| Success | `#2D6A4F` | `#74C9AE` | semantic `success` |
| Warning | `#B4691E` | `#E3BA66` | semantic `warning` |
| Danger | `#B3261E` | `#F28B82` | scheme `error` |
| Hairline outline | `#DCD4C6` | `#3A3530` | `LifeOSOutline*` |

Non-color tokens: `LifeOSSpacing` (4/8/12/16/24/32/48/64 plus named
`screenPadding 24`, `sectionSpacing 20`, `minTouchTarget 48`,
`fabContentClearance 96`), `LifeOSRadius`, `LifeOSTypography`, `LifeOSShapes`,
and `Motion.kt` (one spring family + documented timings).

### 3.1 Design principles (the rules behind the tokens)

1. **Content leads.** User content outranks decoration on every screen.
2. **One dominant action per screen.** The next step is obvious.
3. **Progressive disclosure.** Secondary actions live in menus/sheets.
4. **One spacing rhythm and one type hierarchy.** Use tokens, not per-screen dp.
5. **One surface hierarchy** (canvas → content → raised/modal → selected/accent).
6. **Color carries meaning:** iris = action/selection, mint = success,
   gold = earned, red = destructive/error. Not every category is a loud accent.
7. **Motion explains state changes**, never decorates every recomposition.
8. **Touch targets ≥ 48dp**, including icon-only actions.
9. **Empty states teach the next action** and offer exactly one primary action.
10. **Errors explain recovery** (database key, backup, media, permission,
    reminder).
11. **Privacy is visible and honest** — local AI is described as local;
    unavailable features say so rather than pretending.

### 3.2 Glass and the ambient background

Glass is reserved for *chrome and a few hero surfaces*: the bottom bar, the raised
Capture action, selected top bars, and the occasional hero panel. Dense content —
lists, notes, forms, charts, expense rows, long-form reading — uses solid or
near-opaque surfaces. Never layer glass on glass more than one level. Do not use
glow as the default focus indicator. Test contrast against the *composited*
background, not the source colour. See `ui/components/LiquidGlass.kt` and
`LifeOSAmbientBackground`.

### 3.3 Unified Paper Aesthetic (Diary & App)

With the 2026-11-30 redesign, Diary and the rest of LifeOS share the same
**Editorial Paper & Warm Ink** language (`DiaryDesign2.kt` aligned to `Color.kt`).
Diary adds ruled/plain writing paper, terracotta memory ink dots on the date
strip, mood chips, and tactile journal cards while keeping shared typography,
48dp targets, insets, Back semantics, and data honesty rules.

---

## 4. Screen responsibilities (summary)

- **Home** — today's command centre: header (with Mic for Gemini AI audio
  transcription, top-bar Lock/LockOpen button, Search, and Profile avatar),
  `LiveWeatherPill`, today's progress, tasks, habits, weekly rhythm, spending/
  capture, and recent activity (no AI Assistant nudge).
- **Expenses** — manual monthly spend, daily average, monthly budget with
  progress, creation/edit/delete, categories, and payment method (Automatic
  notification-based expense capture removed).
- **Capture** — Photo, Video, Audio, Gemini Audio Transcription, and quick
  thought; permissions requested only for the selected capability.
- **Habits** — permanent root tab: week date strip (past only), All/Due/
  Completed filters, live Habit Score, habit cards (streak, tracking, mini
  heatmap), guided wizard + full add/edit form, detail with stats and clickable
  12-week heatmap, Quit slips, celebration, and share.
- **Diary** — `DiaryHomeScreen2` with `DiaryDateStrip` + terracotta memory dots
  + Today quick jump, `LiveWeatherPill`, mood filter chips, daily stats ribbon,
  rich cards with inline Coil photo thumbnails, voice memo & place stamps,
  one-tap favorite toggle; `DiaryEditor` with ruled/plain toggle, live word +
  character counter, and zero dead stubs; `DiaryDetailScreen` with entry title,
  inline voice memo player, and live weather; `DiaryCalendarScreen` (previous
  and next month navigation) and `DiaryInsightsScreen`.
- **Life** — chronological memory timeline (`LifeTimelineScreen`) with top-bar
  App Lock button, date jump, and filter search.
- **Settings** — App Lock status card with instant "Lock LifeOS now", Reminders
  & automatic exact alarms (`USE_EXACT_ALARM`), Background Battery Reliability
  row, Theme, and Backup/Restore (no Automatic Expense Capture card).
- **Insights** is not a user-facing destination.

---

## 5. Data, permissions and privacy contract

- **Local-first storage; narrowly scoped network helpers.** Personal Room data
  is never uploaded to any cloud database or analytics server. `INTERNET` is
  used solely for (1) key-free Open-Meteo live weather (`OpenMeteoWeatherSource`,
  coordinate-rounded 15-min cache) and (2) user-triggered Gemini AI audio
  transcription via Firebase AI Logic + App Check.
- **No notification listener.** `BIND_NOTIFICATION_LISTENER_SERVICE` and
  `TransactionCaptureService` have been removed from `AndroidManifest.xml`.
- **Automatic exact alarms.** `USE_EXACT_ALARM` (Android 13+ auto-granted) is
  declared alongside `SCHEDULE_EXACT_ALARM` so reminders and `setAlarmClock`
  alarms trigger on time without manual permission friction, complemented by
  Settings' Background Battery Reliability row.
- **Permissions are requested at the moment of use**, never at launch: camera,
  microphone, location, and `POST_NOTIFICATIONS`. A denied permission leaves
  unrelated features usable.
- **Encrypted at rest.** Room (schema v7) runs over SQLCipher with an Android
  Keystore-wrapped passphrase (`DataKeyErrorScreen` is non-destructive).
- **App Lock** uses salted PBKDF2 PIN hashing + recovery question + escalating
  lockout, accessible immediately from the top-bar Lock button on Home and Life
  Timeline as well as Settings.

---

## 6. Accessibility & responsiveness baseline

- WCAG 2.2 AA: body ≥ 4.5:1, large ≥ 3:1, measured on the composited surface in
  **both** themes.
- Touch targets ≥ 48dp (`LifeOSSpacing.minTouchTarget`).
- Every icon-only action has a meaningful content description; tabs/chips expose
  `Role.Tab`/`selected` semantics; toggles expose state.
- Colour is never the only signal (mood, category, completion, warning).
- Text scales to 200% without clipping or overlapping numeric charts.
- Edge-to-edge content clears system bars, gesture insets and the keyboard.

---

## 7. Definition of done for a screen change

A screen is done when: its primary task is obvious; existing features and data
paths are preserved; empty/loading/populated/error states are designed;
keyboard/insets/Back are correct; text scales; contrast and semantics are checked;
local data updates flow through; it works offline; no new permission or network
path was added; relevant tests pass; it has been compared in light and dark mode;
it reuses shared tokens/components; and the change is recorded in `UPDATE.md`.

---

## 8. Relationship to the other documents

| Document | Role now |
|---|---|
| **This file** | Authoritative current product/UI contract |
| `REDESIGN_PLAN.md` | Phase log for the Aurora Noir build; §6 dead-code sweep still pending |
| `UI_UX_FLOW_NAVIGATION.md` | Detailed flow/IA reference — **read with the corrections in §2.1 and §3**; its palette table and some module details are historical |
| `PRD.md` / `TRD.md` | Product & technical requirements |
| `docs/*` | Per-area documentation; `docs/DESIGN.md` referenced by `DOCUMENTATION_AUDIT.md` does not exist yet |
| `UPDATE.md` | Running change log; keep history, append only |

History is preserved. When an older document is contradicted, correct the *active*
document and link the older material as historical rather than deleting it.
