# 00 — Project Overview

## Current state — 2026-11-30

LifeOS is a native Android personal life-management app built with Kotlin, Jetpack Compose, Material 3, Room + SQLCipher (schema v7), DataStore, Navigation Compose, WorkManager, and `AlarmManager` (`USE_EXACT_ALARM` + `SCHEDULE_EXACT_ALARM`).

### Active Product Areas
- **Home** (with key-free Open-Meteo live weather pill, top-bar App Lock action, and Mic shortcut for Gemini AI audio transcription)
- **Diary** (fully redesigned Editorial Paper & Warm Ink home, interactive date strip with memory dots, live weather, mood filter, rich media cards, ruled/plain editor with zero dead stubs, inline detail voice playback, calendar & insights)
- **Manual Expenses** (permanent root tab; Automatic notification-based expense capture removed)
- **Habits** (permanent root tab with guided wizard, Tick/Count/Checklist, Build/Quit, 12-week heatmap)
- **Life Timeline** (permanent root tab with top-bar App Lock action)
- **Tasks & Reliable Exact Alarms** (`USE_EXACT_ALARM` + `setAlarmClock` + Settings Background Battery Reliability row)
- **Capture & Voice** (Photo, Video, real Audio recorder/player, **Gemini AI Audio Transcription** via Firebase AI Logic + App Check, and **Google AI Voice** input via `LifeVoiceInputController`)
- **App Lock & Local Backup/Restore** (PBKDF2 PIN + recovery question, top-bar instant Lock button, local JSON export/restore)

*(AI Assistant chat and Automatic Expense Capture have been retired; Notes was previously retired.)*

### UI Direction & Privacy Model
- **Visual System**: Unified **Editorial Paper & Warm Ink** theme across light (`#F7F2E8` archival cotton paper, `#1B3B34` deep ink forest, `#B84A2E` terracotta) and dark (`#121110` warm charcoal folio, `#74C9AE` eucalyptus sage).
- **Local-First Storage**: Personal Room records stay strictly on-device in encrypted SQLCipher storage. Network calls are limited to key-free Open-Meteo live weather and user-triggered Gemini AI audio transcription.

---

## Historical state — 2026-09-16

LifeOS is a native Android personal life-management app using Kotlin, Jetpack Compose, Material 3, Room, DataStore, Navigation Compose, WorkManager and local capture/intelligence infrastructure.

### Product areas

- Notes
- Tasks
- Habits
- Diary
- Expenses
- Timeline
- Search
- Photo / Video / Audio capture
- Reminders
- App Lock
- Backup / Restore
- Local Intelligence

### Privacy model

The current source is local-first. `AndroidManifest.xml` does not declare `android.permission.INTERNET`. The Intelligence Engine is implemented in `core/intelligence/` and does not require a cloud provider or API key.

### Current UI direction

The 2026 UI pass uses shared LifeOS design tokens, soft lavender/violet surfaces, rounded cards, grouped settings, animated onboarding, animated bottom navigation and tactile component feedback. See [`DESIGN.md`](./DESIGN.md).

### Important verification boundary

This source snapshot was not compile-verified in the supplied environment because the Gradle wrapper is absent and a usable Android Gradle environment is unavailable. Documentation must not describe a build as passed unless it is actually executed.

## Current-state addendum — 2026-09-16

This document remains part of the LifeOS documentation set. Current UI/UX, motion, responsive and accessibility rules are centralized in [`DESIGN.md`](./DESIGN.md). The current Intelligence implementation is local/offline and requires no external AI provider or API key. Build/test statements are only considered verified when the exact command has been executed in a real Android/Gradle environment.

## Current implementation snapshot — 2026-09-16

The 2026-09-16 UI integration keeps the native Kotlin/Compose architecture and adds the Stitch reference visual language to the Android implementation.
