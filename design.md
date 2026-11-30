# LifeOS — Design System & UI/UX Specification

**Status:** Production design specification
**Version:** v6 — "Editorial Paper & Warm Ink"
**Supersedes:** v5 "Lumen" and v4 "Prism Glass"
**Platform:** Android (native, Jetpack Compose, minSdk 26)
**Owner:** LifeOS

> This document is the single source of truth for how LifeOS looks, moves and
> behaves. Where a value appears in this document it reflects the live tokens in
> `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/DiaryDesign2.kt`, and
> `ui/components/*`.

---

## 1. Product in one line

LifeOS is a private, local-first Android app for capturing, organising and
understanding your own life — tasks, habits, manual expenses, editorial diary,
timeline memories, live key-free Open-Meteo weather, and Gemini AI audio
transcription + Google AI voice — with **no account, no ads, and no telemetry**.

---

## 2. The design language — "Editorial Paper & Warm Ink"

**Concept: archival cotton stationery and warm fountain-pen ink.**

Every screen across LifeOS shares one tactile stationery craft: warm cotton paper
(`#F7F2E8`) in light mode and warm charcoal folio (`#121110`) in dark mode, with
crisp 1dp directional hairlines, calm warm shadows, deep ink forest (`#1B3B34` /
`#74C9AE`) as the primary ink, burnt terracotta wax-seal (`#B84A2E` / `#EA8B6D`)
as the secondary editorial accent, and antique ochre (`#B8862D` / `#E3BA66`) as
the tertiary highlight.

### Principles

1. **Content leads.** Chrome never outranks the user's own writing, tasks, or data.
2. **Stationery clarity.** Cards are opaque warm cotton/graphite sheets with a
   crisp 1dp hairline and soft pooled shadow — no muddy blur or synthetic glare.
3. **Calm, honest data.** Live Open-Meteo weather shows real conditions or an
   honest offline/location-needed state; every chart and counter traces directly
   to persisted local Room rows.
4. **Touch is physical.** Minimum 48dp interactive touch targets everywhere,
   including Top-bar App Lock buttons, Diary actions, and bottom navigation.
5. **No dead-end UI.** Every visible button and toolbar control is wired end-to-end.

---

## 3. Colour tokens

Defined in `ui/theme/Color.kt`, `ui/theme/DiaryDesign2.kt`, and `ui/theme/Theme.kt`.

### Brand — Deep Ink Forest, Burnt Terracotta Wax Seal & Antique Ochre

| Token | Light | Dark | Role |
|---|---|---|---|
| `LifeOSPrimary` (Deep Ink Forest / Eucalyptus Sage) | `#1B3B34` | `#74C9AE` | Primary action, selected tabs, editorial ink |
| `LifeOSPrimaryDeep` | `#122924` | `#52A68C` | Pressed states, gradient depth |
| `LifeOSSecondary` (Burnt Terracotta Wax Seal) | `#B84A2E` | `#EA8B6D` | Center Capture wax seal, Diary FAB, memory ink dots |
| `LifeOSTertiary` (Antique Ochre / Warm Gold) | `#B8862D` | `#E3BA66` | Streaks, highlights, warm accent |
| `LifeOSBackground` (Archival Cotton / Charcoal Folio) | `#F7F2E8` | `#121110` | App canvas |
| `LifeOSSurface` (Cotton Card / Warm Graphite) | `#FFFDF9` | `#1C1A18` | Cards and sheets |
| `LifeOSSurfaceVariant` (Warm Linen / Deep Slate) | `#EFE8DC` | `#262320` | Wells, chips, icon pill frames |
| `LifeOSTextPrimary` (Warm Espresso / Warm Linen) | `#1C1917` | `#F2ECE1` | Headings and primary copy |
| `LifeOSTextSecondary` | `#635B52` | `#B8AEA1` | Supporting copy and metadata |
| `LifeOSBorder` | `#24574E44` | `#26F2ECE1` | 1dp warm hairline border |

**Diary tokens** (`DiaryDesign2.kt` & `Color.kt`): scoped to the same Editorial
Paper & Warm Ink palette (`Diary2Canvas #F7F2E8`, `Diary2PaperCard #FFFDF9`,
`Diary2InkViolet #1B3B34`, `Diary2ActionViolet #B84A2E`, `Diary2Lavender #EFE8DC`,
`Diary2Hairline #DDD4C6`, `DiaryRuledLine`, `DiaryMarginLine`), with optional
ruled/plain paper toggle in `DiaryEditor`.

**The gradient is deliberately deep.** Every stop keeps white text and icons at
or above WCAG AA — clay 5.4:1, amber 4.5:1, bronze 4.8:1. Any brightening of
these three values silently breaks every filled identity surface in the app, so
they are a contract, not a preference. The bronze tone also sits far better under
warm matte surfaces than a hot gold ramp would.

### Canvas, surface & content

| Token | Light | Dark | Role |
|---|---|---|---|
| `LifeOSBackground` | `#F7F4EF` | `#16130F` | The page behind everything |
| `LifeOSSurface` | `#FFFDF9` | `#221D17` | Cards and sheets |
| `LifeOSSurfaceVariant` | `#EFEAE2` | `#2B251E` | Wells, insets, recessed panels |
| `LifeOSSurfaceRaised` | `#FFFFFF` | `#302921` | Menus, popovers, raised sheets |
| `LifeOSTextPrimary` | `#241D15` | `#F6EFE6` | Headings and body |
| `LifeOSTextSecondary` | `#6B5F52` | `#BCAE9D` | Supporting copy |
| `LifeOSTextMuted` | `#7A6E60` | `#9C9083` | Structural labels, disabled hints |
| `LifeOSBorder` | `#1F6B5F52` | `#26F6EFE6` | Warm hairline on opaque surfaces |
| `LifeOSOutline` | `#A99C8C` | `#5A5044` | Controls, unchecked shapes |

Borders are tinted *from the ink* (a warm sepia) rather than set to a neutral
black alpha, so a hairline never reads as a cold grey rule on a warm sheet.

### Surface material (legacy `Glass*` names)

The whole component kit reads these by name; under Lumen their values describe an
opaque warm sheet with a soft top light and a pooled base shadow — **no blur and
no specular sheen**.

| Token | Light | Dark | Role |
|---|---|---|---|
| `Glass` | `#F7FFFDF9` | `#F22A241D` | The matte sheet (near-opaque) |
| `GlassBorder` | `#1F6B5F52` | `#26F6EFE6` | The one warm hairline |
| `GlassTopEdge` | `#40FFFFFF` | `#33F6EFE6` | Soft top light (kept, barely used) |
| `GlassBottomEdge` | `#1A000000` | `#40000000` | Kept for legacy call sites |
| `GlassSheen` | `#14FFFFFF` | `#12FFFFFF` | A whisper of upper wash — not a highlight |
| `GlassInnerShadow` | `#143B2F1E` | `#33000000` | Pooled base shadow (warm in light) |

### Ambient wash (the light the matte sits in)

| Token | Light | Dark |
|---|---|---|
| `AmbientGlowLavender` (clay haze) | `#4DAD5636` | `#4D8A4A2E` |
| `AmbientGlowMagenta` (amber haze) | `#3DD98A45` | `#3D6E4A22` |
| `AmbientGlowSky` (sage haze) | `#3D6E7F63` | `#3D3E4A34` |

### State & premium

| Token | Light | Dark | Role |
|---|---|---|---|
| `LifeOSSuccess` | `#3F7D4E` | `#7CC48F` | Done, on-track |
| `LifeOSWarning` | `#9A6216` | `#E8B45C` | Attention |
| `LifeOSDanger` | `#B23A34` | `#FF9B8F` | Destructive |
| `LifeOSInfo` | `#3A6EA5` | `#8FB8E0` | Neutral information |
| `LifeOSGold` / `LifeOSGoldBright` | `#B8860B` / `#E8B44A` | `#E8C978` | **Premium only**: streaks, records, achievements |

Gold is the one colour with a licence requirement: it may only mark a personal
record, a streak or an achievement. Anywhere else it is a bug. It is a flat
accent token — it is *not* a gradient stop, precisely so it stays scarce.

### Diary — now the warm pole, not an exception

The Diary remains a **paper object** (`DiaryPaperBase`, `DiaryPaperCard`,
`DiaryLavender`, ruled lines, a margin rule, a cloth ribbon) with a handwriting
face. In v4 this was a deliberate exception to an obsidian system; under Lumen
the rest of the app has adopted the same warmth, so the Diary is now the
reference the whole design leans on. Mood colours (`DiaryMood*`) are data, not
chrome.

---

## 4. Typography

Bundled in `res/font` so the app is fully offline — no runtime download.

- **Display / headings:** **Fraunces** (regular, semibold, bold) — a warm,
  slightly old-style serif that carries real letterform character at heading
  sizes. It is what makes the app read as a well-made object rather than a
  dashboard. It carries `display*` and `headline*` **only**.
- **UI / body:** **Manrope** (regular, medium, semibold, bold) — a quiet,
  slightly geometric sans with open counters. Legible at 12sp, neutral enough to
  sit under a serif without competing. It carries every `title*`, `body*` and
  `label*`.
- **Diary hand:** **Kalam** (light, regular, bold) — a real handwriting face used
  only for things a person writes in the diary: the date, a memory's title and
  body, the empty-page invitation. Controls in the Diary stay in Manrope.

Both variable upstream faces are instanced to static TTFs at build-prep time
(`fontTools varLib.instancer`), so the shipped files need no runtime
variable-axis support:

- **Fraunces** at `opsz=48` (display optical size), `SOFT=0`, `WONK=0` (clean,
  non-wonky letterforms), `wght` 400 / 600 / 700.
- **Manrope** at `wght` 400 / 500 / 600 / 700.

### Scale

| Style | Size / line / tracking | Weight | Face | Use |
|---|---|---|---|---|
| `displayLarge` | 48 / 56 / −1.0 | Bold | Fraunces | Hero numerals |
| `displayMedium` | 40 / 48 / −0.8 | Bold | Fraunces | Hero `%` |
| `displaySmall` | 32 / 42 / −0.5 | Bold | Fraunces | Large figures |
| `headlineLarge` | 30 / 38 / −0.4 | Bold | Fraunces | Screen titles |
| `headlineMedium` | 25 / 33 / −0.3 | Bold | Fraunces | Greeting |
| `headlineSmall` | 21 / 29 / −0.2 | SemiBold | Fraunces | **Section titles** |
| `titleLarge` | 19 / 26 / −0.1 | SemiBold | Manrope | Top-bar titles |
| `titleMedium` | 16 / 23 | SemiBold | Manrope | Card titles |
| `titleSmall` | 14 / 20 | SemiBold | Manrope | Row titles |
| `bodyLarge` | 16 / 26 | Regular | Manrope | Primary reading |
| `bodyMedium` | 14 / 23 | Regular | Manrope | Secondary |
| `bodySmall` | 12.5 / 19 | Regular | Manrope | Captions |
| `labelLarge` | 14 / 18 / +0.2 | SemiBold | Manrope | Buttons |
| `labelMedium` | 12 / 16 / +0.4 | SemiBold | Manrope | Chips, tabs |
| `labelSmall` | 11 / 14 / +0.5 | Medium | Manrope | Eyebrows |

Serif headings want slightly more size and line-height than the geometric sans
they replaced, so display steps sit a step larger than v4 and carry negative
tracking to bind into units. Body relaxes to a ~1.6× line-height for comfortable
long-form reading. Labels keep positive tracking so small caps read as deliberate
eyebrows. `headlineSmall` is the **section voice** — every section title in the
app is serif, so the app "speaks" in Fraunces and the user's content sits in
Manrope beneath it.

---

## 5. Shape & radius

Defined in `ui/theme/Shape.kt` (`LifeOSRadius`, `LifeOSShapes`). Softer and more
pillowy than v4 — the warm palette asks for a gentler curve — while controls stay
tighter than cards so they still read as pressable.

| Token | Value | Use |
|---|---|---|
| `small` | 16 dp | Chips, image tiles |
| `medium` | 22 dp | Controls, small panels |
| `large` | 28 dp | Cards, list rows, top bar |
| `xlarge` | 34 dp | Hero surfaces, bottom-nav pill |
| `sheet` | 40 dp | Full-width sheets, capture surface |
| `pill` | 50 dp | Fully-round buttons, pills |

The Diary keeps its own paper geometry and is deliberately outside this scale.

---

## 6. Spacing

Base-4 rhythm (`ui/theme/Spacing.kt`): `xs 4 · sm 8 · md 12 · lg 16 · xl 24 ·
xxl 32 · xxxl 48 · huge 64`. Named semantic steps: `screenPadding 24`,
`compactPadding 16`, `sectionSpacing 20`. Every screen snaps to these so vertical
rhythm is identical screen to screen.

---

## 7. Elevation & the soft shadow

`LifeOSElevation`: `none · card 4 · raised 10 · floating 16 · sheet 22 · hero 28`,
with `shadowAlphaRest 0.12` and `shadowAlphaLift 0.20`. Shadows are mixed from
`LifeOSShadow` (`#2A1F14` — warm, never a brand hue) so depth stays neutral and
never becomes a coloured smear. Under Lumen a matte surface expresses depth
**primarily through its shadow**: the ladder is deeper and softer than v4's,
because v4's rim and sheen no longer carry any of the work.

---

## 8. The matte material (`liquidGlass`)

`ui/components/LiquidGlass.kt`. Located behind an unchanged public API — the name
is legacy, the material is not. Android has no backdrop-blur behind a sibling
tree at minSdk 26, so v4 *painted* a frosted lens. Lumen paints a solid object
instead:

1. an **opaque vertical fill** — a hair lighter at the top where the lamp falls,
   flat at the foot;
2. an optional accent `tint` overlay, a *whisper* (6% base) of the content's
   colour;
3. a faint **upper wash** (the `GlassSheen` slot at ~7%) — matte surfaces catch
   light, they do not glint;
4. a **pooled base shadow** settling into the desk;
5. **one warm hairline** around the whole shape — a physical object has a single
   edge, not a bright top rim and a deeper dark foot.

One token set and one ambient wash make separate cards read as one material.
`interactive` surfaces react to press through **scale and a lifted shadow**; they
deliberately do **not** brighten, because a matte object doesn't.

**Where it is used:** the ambient background, the bottom-nav pill, top bars,
cards, quick-action tiles, capture tiles, and the Capture/AI identity surfaces.
**Where it is not:** long-form reading (Notes body, Diary page), where a calm
opaque surface protects legibility.

### The ambient background (`LifeOSAmbientBackground`)

Paints the theme background, three soft clay / amber / sage radial hazes and a
gentle vignette that settles the edges — so a wash never reaches the system bars
hot. Drawn with `DrawScope` gradients: no assets, any screen size, smooth in both
themes.

---

## 9. Motion

`ui/theme/Motion.kt`. Heavier and more physical than v4 — the palette is warm and
tactile, so the motion is too. Surfaces *lift and settle* rather than snap.

- **Ease** (`CubicBezier(0.05, 0.7, 0.1, 1.0)`) for entrances, exits and content swaps;
- **Exit** (`CubicBezier(0.3, 0, 0.8, 0.15)`) for leaving;
- **`springy()`** (damping 0.80, medium-low stiffness) for press-scale feedback — the finger's weight;
- **`snappy()`** (damping 0.86, medium stiffness) for toggles, chips, tab selection;
- **`gentle()`** (no overshoot) for layout settles — progress, counters, widths.

Durations: `instant 110 · fast 200 · standard 300 · slow 440 · lazy 620` ms —
each a touch longer than v4 so movement reads as weight. `staggerDelay(index)`
steps list entrance by 50 ms (capped at 8 items). Nothing animates that isn't
caused by the user or by data arriving.

---

## 10. Components

`ui/components/`. Every component reads tokens by intent and implements all eight
UI states (rest, hover, focus, pressed, selected, disabled, loading, error) where
the state applies.

| Component | Purpose |
|---|---|
| `LiquidGlassSurface` | The base matte sheet, optionally press-reactive |
| `LiquidGlassChip` | Round filter/choice chip; `selected` strengthens the tint |
| `LiquidGlassButton` | Fully-round button; `prominent` = identity gradient |
| `LiquidGlassFab` | Circular floating action; `prominent` = identity orb |
| `LifeOSSurface` / `LifeOSCard` | Token-configured matte card |
| `LifeOSTopBar` | Floating header: title, subtitle, optional back/search, trailing actions |
| `LifeOSBottomBar` | The floating navigation pill (see §11) |
| `LifeOSPrimaryButton` / `LifeOSSecondaryButton` | Hero and quiet actions |
| `LifeOSIconBadge` / `LifeOSPill` / `LifeOSMetric` | Small identity and status atoms |
| `LifeOSSectionTitle` | The serif section voice; optional trailing action |
| `LifeOSProgressBar` / `LifeOSProgressRing` | Identity-gradient-filled progress |
| `LifeOSWeeklyRhythm` | The shared seven-day consistency row |
| `LifeOSBanner` | Inline notice with an action |
| `LifeOSEmptyState` | Honest empty state with one next step |
| `prismBrush()` | The single identity gradient brush (`horizontal`, `alpha`) |

---

## 11. Information architecture & navigation

### The primary bar

A floating matte pill with five slots. Capture is **not** a tab — it is the
raised centre action that opens the full-window Capture hub, so it must not join
the tab selection model.

```
Home   ·   Notes   ·   [ ＋ Capture ]   ·   Life   ·   You
```

| Slot | Route | What it is |
|---|---|---|
| **Home** | `home` | The command centre: today's real progress, quick actions, today's tasks, habits, weekly rhythm, spend, recent activity, AI entry |
| **Notes** | `notes` | Long-form thinking: list, filters, editor |
| **＋ Capture** | `capture` | Full-window hub: thought, photo, video, audio, mood, location, attach |
| **Life** | `life` | The connected-history hub: timeline, calendar, search, and every module |
| **You** | `profile` | Profile, App Lock, Local Backup, Settings |

Labels are always visible; icon-only navigation is a UX trap. The active tab is a
**solid clay pill** (content in `onPrimary`) — loud enough that "where am I" is
never a guess, but deliberately not the identity gradient: the gradient is
reserved for Capture, the hero and the AI orb, and solid clay also holds the
label at 5.4:1 where the gradient's mid-stop would drop it under 4.5:1. The bar
hides itself on full-window flows (Capture, Note editor, AI, Snap, Global Search,
App Lock setup) and while the Diary composer owns the window.

### What changed from the previous IA

- **The Insights tab was removed.** Its analytics lived only on that screen and
  duplicated figures the Life hub and the AI assistant already surface. The route,
  screen, view model and bottom-bar slot were deleted. The underlying analytics
  (habit stats, weekly rhythm, spend) are unchanged and still appear where they
  belong.
- **"You" replaces it** as the fourth slot, so the personal hub (profile, lock,
  backup, settings) is one tap from anywhere instead of an overlay pushed from
  Home.
- The AI assistant's answer chips now point at **Life** instead of the removed
  Insights screen.

### Route map

```
root_tabs (bottom bar visible)
├── home
├── notes
├── life
└── profile            (You)

full-screen / pushed (bar hidden or stacked above tabs)
├── capture            ── full-window sheet
├── note/{noteId}      ── full-window editor
├── ai                 ── full-height transcript
├── snap               ── camera
├── search             ── full-window search
├── timeline, tasks, habits, habits/{habitId}, expenses
├── diary + diary/search, diary/calendar, diary/insights, diary/{entryId}
├── settings, settings/app_lock
└── snap/view/{captureId}
```

---

## 12. Screen specifications

### Home — the command centre
Header (greeting, date, search, avatar) → **hero** (today's % of goals done, in
the identity gradient, with inline task/habit/spend stats) → quick-action rail
(Tasks · Habits · Money · Diary) → overdue banner (only when true) → today's
tasks (tappable completion) → habits (streak + progress) → weekly rhythm → spend
+ quick capture → recent activity → AI entry. AI is the **last** entry, never a
competing hero: today's real day ranks first.

### Notes — thinking surface
Title bar with search and new-note; filter pills (All · Recent · Pinned ·
Favorites · Archived); note cards with folder and updated time; pinned notes
marked; identity-gradient FAB. The editor is a full-window, distraction-free
surface.

### Capture — the hub
Thought composer first (fastest capture), then a grid of tiles: Photo, Video,
Audio, Mood, Location, Attach. Everything is saved privately on-device.

### Life — connected history
Timeline, calendar, global search and module entry points, so every captured
thing can be found in one place.

### You — personal hub
Profile card (name, photo, crop editor), then App Lock, Local Backup, Settings,
About. States plainly that data never leaves the device.

### Tasks · Habits · Expenses · Diary
Each keeps its own focused, single-purpose layout on the shared system. The Diary
is the paper pole of the design (§3).

---

## 13. Accessibility

- **Target:** WCAG 2.2 AA for text and UI components.
- **Contrast, checked at the token layer.** Every text/background pair in §3 is
  arithmetic-checked: `onSurface` 14.9:1 light / 13.6:1 dark, `onSurfaceVariant`
  6.4:1 / 7.1:1, `muted` 4.9:1 / 4.9:1, and the identity gradient's three stops
  5.4 / 4.5 / 4.8 against white. This is *why* the gradient stops are deep (§3) —
  the values, not the call sites, hold the contract. Final automated
  contrast/state verification (axe-style gate) remains part of the QA pass.
- **Content colour always comes from the theme, never from a static token.**
  `MaterialTheme.colorScheme.*` and `LocalLifeOSSemanticColors.current.*` flip
  with the theme; the raw `LifeOSPrimary` / `LifeOSSuccess` values are the *light*
  stops and do not. Used as a text or icon colour they measure 3.3:1 on the dark
  canvas — under AA. Every call site that had been doing this (39 of them) now
  reads the theme, and **no UI code reads the static brand tokens directly any
  more**: `LifeOSPrimary` / `LifeOSSecondary` / `LifeOSSuccess` / … are now purely
  the light-stop primitives the theme schemes are built from, and reach a screen
  only through `MaterialTheme.colorScheme.*` or `LocalLifeOSSemanticColors`.
  **One deliberate exception: the Diary.** Its screens render on a fixed paper
  surface (`diaryPage`, `DiaryPaperCard`) and never read `colorScheme.surface`, so
  they do not flip with the theme. Its ink and status tints (`DiaryInk*`,
  `DiaryActionViolet`, and the warning tint on the location row) therefore stay
  static on purpose — routing them through the theme would put the *dark* amber
  (`#E8B45C`, ~1.5:1 on cream) onto cream paper. The Diary's contrast is checked
  against the paper tokens, not the app canvas.
- Every text style scales to 200% without clipping; key numbers use
  `fontScale`-safe layouts and wrapping is allowed on labels. Section titles
  ellipsise rather than pushing their action off-screen.
- Colour is never the only signal: completion uses a check glyph, not just green;
  selected tabs use a filled pill *and* a filled icon; destructive actions carry
  a word.
- The bottom bar always shows labels, and each tab exposes a `Role.Tab` with a
  `selected` semantic so screen readers announce position.
- Icon-only controls carry `contentDescription`; decorative icons are `null`.
- Touch targets are ≥ 48 dp.
- Motion is decorative-free; entrances are short and non-oscillating so reduced-motion
  users are not disoriented.

---

## 14. Platform & implementation notes

- **Stack:** Kotlin, Jetpack Compose, Material 3, Room + SQLCipher, DataStore,
  offline intelligence package. Single `:app` module.
- **Fonts:** bundled (Fraunces, Manrope, Kalam) — no runtime download, no internet
  permission.
- **Theming:** `LifeOSTheme` provides the Material scheme plus three composition
  locals — `LocalGlassColors`, `LocalAmbientGlowColors`,
  `LocalLifeOSSemanticColors` — so a palette change is a one-file edit and no
  screen reaches for a raw hex. (Three files still hardcode a colour: two camera
  overlays that must sit on live video, and the Diary insights positive/negative
  accent pair.)
- **Dynamic colour** stays opt-in (`dynamicColor = false` by default) so the
  LifeOS brand palette is stable.
- **Backwards compatibility:** every legacy public token and component name is
  preserved, so existing call sites adopt the new look without a rewrite and the
  app keeps compiling throughout the migration. Legacy names are honest about
  their lineage — `Glass*` now means "matte surface", `Prism*` means "identity
  gradient stop", and `PoppinsFamily` is a deprecated alias for `ManropeFamily`.

---

## 15. Change log

| Version | Name | Change |
|---|---|---|
| v2 | Neon/Gen-Z gradient | Original violet→magenta gradient language |
| v3 | Aurora Noir | Cinematic jewel tones, calmer palette |
| v4 | Prism Glass | Rebuilt from zero: obsidian canvas, painted glass material, single iridescent spectrum, reworked IA (Insights removed, "You" added), new type/shape/motion scales |
| **v5** | **Lumen** | Warm paper canvas, matte surfaces, clay/sage/amber palette, Fraunces + Manrope typography |
| **v6** | **Editorial Paper & Warm Ink** | **Full-app & Diary redesign unifying archival cotton paper (`#F7F2E8`) / warm charcoal folio (`#121110`), deep ink forest (`#1B3B34`/`#74C9AE`), burnt terracotta wax seal (`#B84A2E`/`#EA8B6D`), antique ochre (`#B8862D`/`#E3BA66`), floating folio dock, Top-bar App Lock buttons, live key-free Open-Meteo weather pill, redesigned Diary Home/Editor/Detail/Calendar/Insights, zero stubbed toolbar controls, auto exact alarms (`USE_EXACT_ALARM`) + battery reliability, AI chat & auto expense scraping removed, Gemini AI audio transcription + Google AI voice retained** |
