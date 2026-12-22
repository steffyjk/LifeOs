# RECLAIM — Take your life back.

An offline-first personal life-management and accountability Android app built with **Kotlin, Jetpack Compose, Material 3, and Room**.

> **Live interactive web prototype:** https://reclaim-prototype-six.vercel.app

RECLAIM is built for people trying to rebuild direction across **Life, Health, Relationships, and Money** — turning goals into realistic daily promises, keeping earned XP permanently safe, and offering a shame-free comeback path when life falls off track.

## Key Features (v1)
- **4 Canonical Pillars:** `Life`, `Health`, `Relationships`, and `Money` connected across goals, tasks, filters, and balance analytics.
- **Task → Goal Points (`GP`) Sync:** Completing a task awards `GP` and advances its linked metric (`kg`, `apps`, `₹`, `days`, `moments`). Undoing reverses `GP` and metric progress cleanly while **lifetime `XP` stays permanent** in an append-only ledger (unique `eventKey` prevents duplicates).
- **6 Built-In Plan Templates:** `Weight Loss`, `Weight Gain`, `Job Search`, `Emergency Buffer`, `Life Reset`, and `Relationships` — with live pace calculation and safe weight-pace warnings (`Use Safer Pace`).
- **Comeback & Honest Accountability:**
  - **"Where have you been?"** check-in after 2+ days away with zero XP penalty.
  - **Zero-Day Rescue** mode (shrinks your day to 1 manageable step).
  - **Evening Mirror** 60-second reflection (`Yes` / `Partly` / `No` + optional note).
  - Selectable **Mentor Tone:** `Calm`, `Balanced`, or `Firm`.
- **Offline Local Reminders:** Built-in `AlarmManager` + `BroadcastReceiver` scheduling for Morning check-in (8:00 AM), Evening Mirror (9:30 PM), and 48h absence nudge — with quiet hours (`22:00–07:00`), lock-screen privacy toggle, boot reschedule, and test button.
- **3 Built-In Themes:** `Obsidian` (dark violet), `Botanical Sage`, and `Daylight`.
- **100% Free & Private:** Zero paid APIs, zero cloud accounts, zero ads/trackers, plus local JSON export via Android's share sheet.
- **Preserved Weight Tracking Module:** Full Room-backed weight history, trend chart, and personal profile goals editor linked directly from `Health` goals and `Me`.

## Architecture
- **UI:** Jetpack Compose, Material 3, single-activity `ReclaimNavGraph` (`Today`, `Goals`, `Insights`, `Me`).
- **State:** Immutable UI state via `StateFlow` + `ViewModel` (`ReclaimViewModel`, `ProfileViewModel`, `WeightTrackingViewModel`).
- **Domain:** Pure, unit-testable Kotlin engines (`PlanEngine`, `InsightsEngine`, `ReminderSchedule`).
- **Data:** Room 2.6.1 (schema `v3`, tested migrations `1→2` and `2→3`), Kotlin Flow, transactional repository (`RoomReclaimRepository`).

## Tech Stack
- Kotlin `2.0.21` · Android Gradle Plugin `8.7.3` · Compose BOM `2024.12.01`
- Room `2.6.1` (KSP) · Coroutines · JUnit 4 + Robolectric `4.14.1`
- `minSdk 24` · `compileSdk 35` · `targetSdk 35` · JDK 17

## Run Tests & Build APK
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## License
MIT — see [LICENSE](LICENSE).
