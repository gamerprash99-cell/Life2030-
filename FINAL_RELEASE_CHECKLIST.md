# LIFE Final Release Checklist

- [x] Complete supplied LifeOS source retained as the base project.
- [x] LIFE controller integrated through existing repositories.
- [x] Existing Room schema retained; no migration added by Phase 18.
- [x] Existing Compose Navigation retained.
- [x] Local voice bridge integrated without cloud fallback.
- [x] No INTERNET permission added by Phase 18.
- [x] No arbitrary external-app or shell control exposed by LIFE.
- [x] Phase 18 documentation added.
- [ ] Android compile/build verification — blocked: no Gradle wrapper/system Gradle in supplied project/environment.
- [ ] Instrumentation/lint verification.
- [ ] Final APK size <= 80 MB verification.
- [ ] Real trained LIFE checkpoint packaging and inference validation.
- [ ] GitHub push only after the remaining release checks are completed.

## 2026-09-18 verification note
- [x] Stitch UI integrated natively in Compose for Profile, Expenses, Add Expense, and App Lock.
- [x] Home Settings action removed; Profile exposes Settings.
- [x] Profile photo persistence added through local DataStore.
- [x] Onboarding startup flash addressed.
- [x] Compose navigation Back handling added.
- [x] Audio capture/playback lifecycle hardened.
- [ ] Full Gradle build/test/lint verification — blocked by missing Gradle wrapper in supplied archive.

## 2026-09-19 verification note — Expenses micro UX fix
- [x] `gradle :app:compileDebugKotlin` executed successfully.
- [x] `gradle :app:assembleDebug` executed successfully (using a locally-installed
      Gradle 8.9; the repo still ships no `gradlew`).
- [x] `gradle :app:testDebugUnitTest` executed successfully (81 tests, 0 failures).
- [x] `gradle :app:lintDebug` executed successfully (0 errors, 4 pre-existing warnings).
- [x] Offline/privacy preserved: no INTERNET permission, no network/cloud/AI/telemetry,
      no Room schema or migration change.
- [ ] Instrumentation / on-device UI verification — not executed (no emulator/device,
      no `androidTest` source set).
- [ ] Real production keystore + signed release validation.
- [ ] Final APK size <= 80 MB verification.
- [ ] GitHub push/PR only after the remaining release checks are accepted by the owner.

## 2026-11-30 release readiness update — Editorial Paper & Warm Ink Redesign
- [x] Editorial Paper & Warm Ink design system applied across shared theme tokens, bottom bar, cards, Home, Diary, Timeline, and Settings.
- [x] Full Diary overhaul completed (DateStrip + memory dots, Today jump, LiveWeatherPill, mood filter, rich photo/voice/place cards, one-tap favorites, ruled/plain paper toggle, word+char counter, zero dead editor stubs, inline Detail voice playback, Calendar previous-month fix).
- [x] Top-bar App Lock button added to Home & Life Timeline headers + Settings App Lock status card & instant lock.
- [x] `USE_EXACT_ALARM` declared alongside `SCHEDULE_EXACT_ALARM` for Android 13+ automatic exact-alarm delivery + Settings Background Battery Reliability row.
- [x] Key-free real-time Open-Meteo weather integrated into Home and Diary with 15-min coordinate-rounded cache and offline fallback.
- [x] Removed AI Assistant chat (`Screen.AiAssistant`, Home `AiNudge`) and Automatic Expense Capture (`AutoCaptureCard`, `TransactionCaptureService` manifest registration, `BIND_NOTIFICATION_LISTENER_SERVICE`).
- [x] Preserved Gemini AI Audio Transcription (`gemini-3.5-transcribe` via Firebase AI Logic + App Check), Google AI voice input (`LifeVoiceInputController`), manual Expenses tab, and Room schema v7 (no destructive migrations).
- [ ] On-device / emulator instrumentation QA (`connectedDebugAndroidTest`) — requires physical device or emulator.
- [ ] Real production keystore + signed release validation.
