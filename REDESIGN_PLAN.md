# LifeOS Redesign — Working Plan

## v6 — Editorial Paper & Warm Ink Redesign (2026-11-30, Current)

LifeOS has moved from the historical v3 Aurora Noir / pastel experiments to a unified **Editorial Paper & Warm Ink** design system across every screen and shared component:

| Role | Light (Archival Cotton Paper) | Dark (Warm Charcoal Folio) |
|------|-------------------------------|----------------------------|
| Canvas / Background | `#F7F2E8` | `#121110` |
| Elevated Card Surface | `#FFFDF9` | `#1C1A18` |
| Primary Ink / Text | `#1C1917` | `#F2ECE1` |
| Primary Accent (Deep Ink Forest / Eucalyptus Sage) | `#1B3B34` | `#74C9AE` |
| Secondary Accent (Burnt Terracotta Wax Seal) | `#B84A2E` | `#EA8B6D` |
| Tertiary Accent (Antique Ochre / Warm Gold) | `#B8862D` | `#E3BA66` |

### Completed in v6 (2026-11-30)
- [x] Unified Editorial Paper & Warm Ink tokens in `Color.kt`, `Theme.kt`, `DiaryDesign2.kt`, `LiquidGlass.kt`, `LifeOSBottomBar.kt`, and `LifeOSKitExtras.kt`.
- [x] Full Diary overhaul (`DiaryHomeScreen2`, `DiaryDateStrip`, `DiaryEditor` ruled/plain paper toggle & word+char counter with all dead stubs removed, `DiaryDetailScreen` inline voice memo player + title + live weather, `DiaryCalendarScreen` previous-month fix, `DiaryInsightsScreen`).
- [x] Top-bar App Lock action on Home & Life Timeline + Settings App Lock card with instant lock.
- [x] Key-free real-time Open-Meteo weather (`OpenMeteoWeatherSource`, 15-min cache) on Home and Diary via `LiveWeatherPill` and `DiaryWeatherRow`.
- [x] Automatic exact alarm reliability (`USE_EXACT_ALARM` + `SCHEDULE_EXACT_ALARM` + Settings Battery Optimization status row).
- [x] Removed AI Assistant chat (`Screen.AiAssistant`, Home `AiNudge`) and Automatic Expense Capture (`AutoCaptureCard`, `TransactionCaptureService` manifest service).
- [x] Preserved Gemini AI Audio Transcription (`gemini-3.5-transcribe`), Google AI voice input (`LifeVoiceInputController`), manual Expenses tab, and Room schema v7.

---

## Historical Plan — v3 "Aurora Noir" (Superseded by v6)

Direction chosen in v3: **a new premium visual language**, built on top of
the working tree (nothing discarded), adding AI/insights, a Notes +
Capture hub, and global search/widgets, while removing dead code.

## The new design language — "Aurora Noir"

A cinematic, jewel-toned system that replaces the neon violet→magenta "Gen-Z"
gradient with a calmer, more premium palette:

| Role            | Light            | Dark             | Notes |
|-----------------|------------------|------------------|-------|
| Canvas          | porcelain        | obsidian         | calm, slightly tinted |
| Brand Iris      | `#5A4BE8`        | `#A99CFF`        | primary, the "press me" colour |
| Orchid          | `#8B3DDB`        | `#D8A8FF`        | gradient partner (calm, not hot pink) |
| Aurora Mint     | `#0F9E8E`        | `#5EEAD4`        | success / secondary accent |
| Champagne Gold  | `#B8860B`/`#E8B44A` | `#F0C868`     | premium highlight: streaks, achievements |
| Rose            | `#C81E3A`        | `#FF8098`        | danger only |

Depth is **neutral and soft** (not brand-coloured), glass is **quieter** (a
finer rim, a softer sheen) so content leads, and motion uses one spring family.

## Execution phases (each ends with a green build)

1. **Design tokens v3** — `Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`,
   `Motion.kt`, `Theme.kt`. All public token names kept (source-compatible).
2. **Glass engine v3** — `LiquidGlass.kt` (depth, rim, sheen, ambient background).
3. **Component kit v3** — `LifeOSKit.kt`, `LifeOSBottomBar.kt`, `LifeOSTopBar.kt`,
   `GlassCard.kt`, `LifeOSDesignComponents.kt`, plus new shared pieces.
4. **Navigation + features** — Notes, Capture hub, Insights, AI assistant,
   Global search, widgets.
5. **Screens, one by one** — Home, Capture, Notes, Insights, AI, Tasks, Habits,
   Expenses, Diary, Timeline, Search, Profile, Settings, App Lock, Snap, Onboarding.
6. **Dead code sweep** — remove unused tokens/components/functions.

## Progress log

- [x] Baseline build green (`:app:compileDebugKotlin`).
- [x] Phase 1 — tokens v3 (`Color.kt` Aurora Noir palette, `Theme.kt` schemes +
      gold/goldSoft/shadow semantics, `Type.kt`, `Shape.kt` sheet 34dp, `Motion.kt`
      `Exit`/`gentle`/`enter`/`exit`/`staggerDelay`/`LifeOSElevation.hero`).
- [x] Phase 2 — glass engine v3 (`LiquidGlass.kt` neutral soft shadow, finer sheen,
      1dp/1.2dp rim, softened FAB shadow).
- [x] Phase 3 — kit v3 (`LifeOSKitExtras.kt`: LifeOSSearchBar, LifeOSFilterChips,
      LifeOSStatTile, LifeOSSkeleton(+List), LifeOSIconButton, LifeOSHeroCard,
      LifeOSEyebrow, LifeOSBanner).
- [x] Phase 4 — navigation + features:
      - New 5-slot bottom bar **Home · Notes · ＋Capture · Insights · Life**
        (`LifeOSBottomBar.kt`); Capture is a raised centre action.
      - New routes in `Screen.kt` (Notes, NoteEditor, Insights, Life, Capture,
        GlobalSearch, AiAssistant) registered in `LifeOSNavHost.kt`.
      - `BottomBarVisibility.kt` full-window set extended to Capture, NoteEditor,
        GlobalSearch, AiAssistant; covered by `BottomBarVisibilityTest`.
      - New screens: Capture hub, Notes (+ editor), Insights, Life hub,
        Global search, and the on-device **LifeOS AI** assistant.
      - Home redesigned from scratch as the command centre (daily-update hero,
        quick-action rail, AI nudge, today's tasks/habits, weekly rhythm, spend,
        recent activity).
      - **Widgets**: a "Today" home-screen widget (`widget/TodayWidgetProvider`,
        classic `RemoteViews` — Glance isn't in the offline cache), reading the
        same local DB: tasks left today, habit check-ins, spend today.
- [x] Phase 5 — screens. Home redesigned from scratch; Habits and Expenses moved
      onto the shared empty-state/eyebrow vocabulary; **Tasks** gained an animated
      progress hero and a pill count header; **Profile** gained a section eyebrow;
      **HabitDetail** replaced its stray Material `TopAppBar` with `LifeOSTopBar`
      to match every other screen. **Settings, App Lock, Snap, Onboarding** were
      audited and already render on the new system (tinted hero cards, section
      headers, gradient CTAs, animated page transitions) — no churn needed.
      **Diary / Timeline keep their deliberate paper/handwriting aesthetic**
      (refine-only per user choice), not unified into Aurora Noir.
- [x] Phase 6 (partial) — removed speculative `LifeOSRowGap` and newly-unused
      imports. Broader sweep still pending after Phase 5 completes.
