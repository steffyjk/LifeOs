# LifeOs — Daily Health Coach & Weight Transformation App

An offline-first, 100% free personal health transformation and accountability Android app built with **Kotlin, Jetpack Compose, Material 3, and Room**.

> **Status:** Health-only edition (`LifeOs`), evolved from RECLAIM with a pastel lavender-pink frosted-glass UI, a 5-expression 3D mascot companion, a deterministic Phase 1 Target Engine, and a Phase 2 Live Daily Tracker. *(Internal Android namespace `com.steffy.reclaim` is preserved for Room database upgrade compatibility.)*

---

## Key Features

### Phase 1 · Guided Onboarding & Deterministic Target Engine
- **Step 1 — Welcome:** Checks local persistence (`health_coach_profile`) and routes first-time users through setup or returning users straight to `Home`.
- **Step 2 — Body & Weight Goal:** Captures Name, Biological Sex (`Male` / `Female`), Age (`16–80`), Height (`120–230 cm`), Current & Target Weight (`35–250 kg`, `>= 1.0 kg` change), and Timeline (`1–12` months) with live BMI and weekly pace computation.
  - Triggers an upfront **Coach Pace Guardrail** when loss pace exceeds `1.0 kg/week`, keeping calorie floors safe (`1,500 kcal` Male / `1,200 kcal` Female).
- **Step 3 — Food Choices & Routine:** Configures Diet (`Pure Veg`, `Eggetarian`, `Non-Veg`, `Vegan`), Meal Pattern (`3 Clean Meals`, `2 Meals + 1 Snack`, `16:8 Window`), Food Environment (`Home-Cooked`, `Hostel / Tiffin`, `Mixed`), Activity Level (`Sedentary`, `Light`, `Moderate`), Joint Filter (`Standard` / `Knee & Back Safe`), Wake/Sleep schedule, Cutout Rules (`Zero Added Sugar`, `No Fried / Junk`, `No Food After 8:30 PM`, `High-Protein Focus`), and Mentor Style (`Direct Mentor` / `Calm Mentor`).
- **Step 4 — Daily / Weekly / Monthly Target Plate:** Uses Mifflin-St Jeor BMR/TDEE equations offline to generate:
  - **Daily Targets:** Calories, protein (`1.4 g/kg target`, capped `55–190 g`), hydration (`35 ml/kg`, `2.5–4.0 L`), steps (`7,000` / `8,500` / `10,000`), and `7.5h` sleep.
  - **Weekly Targets:** `6 / 7` On-Plate days (`>= 75%` daily completion), weekly step volume, expected kg range, and Sunday fasted weigh-in.
  - **Monthly Roadmap:** Month `1..N` target weight checkpoints and habit focuses.

### Phase 2 · Live Daily Tracker & Mentor Coach (5 Tabs)
1. **Home (`CoachHomeScreen`):** Peeking companion mascot, live `Daily Progress` score/bar, 4 quick-tap pastel tiles (`+1k steps`, `Sleep`, `+250ml water`, `+Meal`), `Today's Focus`, goal progress card, and quick Night Check-In trigger.
2. **Habits (`CoachHabitsScreen`):** Filterable (`All`, `Meals`, `Walk`, `Sleep`) daily non-negotiable checklist with `+500ml` hydration steppers, step count editor, meal toggles, cardio check, cutout toggles, and sleep link.
3. **Health (`CoachHealthScreen`):** `Overview | Meals | Roadmap` tabs with a smooth Bezier weight trend chart (`ReclaimWeightTrendChart`), live BMI, water progress, meal circles + meal notes, `Log Today's Weight` dialog (synced with `weight_entries`), and monthly checkpoint completion.
4. **Coach (`MentorCoachChatScreen`):** Deterministic 100% offline coach answering quick prompts (`Plan my day`, `Analyze my week & pace`, `I slipped — reset me today`) and free-text questions using live daily stats, plus `Edit Profile & Goal`, reminder controls, and JSON backup export.
5. **Sleep & Night Check-In (`CoachSleepAndCheckInScreen`):** Glowing radial sleep orb, quick hour presets (`6h–8.5h`), 7-day sleep bars, `SLEEPY` mascot peek, and a 5-mood **Night Check-In (`Submit Day & Lock Score`)** card.

### Brand, Theme & Local Privacy
- **Mascot Companion (`drawable-nodpi/`):** 5 sharp HD (`640×739`) transparent expressions (`HAPPY`, `FOCUSED`, `PROUD`, `SLEEPY`, `COACH`) plus a `432×432` adaptive launcher foreground (`mascot_launcher_fg.png`) over a lavender-to-pink backdrop (`#E8D5FA → #F5E6F6 → #FCE3EE`).
- **100% Free & Offline:** Zero paid APIs, zero cloud accounts, zero ads. Data persists locally in Room with JSON backup export and local `AlarmManager` notifications.

---

## Documentation
- **[Detailed Software Requirements Specification (SRS)](docs/SRS.md)** — Full functional requirements, validation bounds, formulas, screen flows, Room v4 schema, and test traceability.
- [Legacy v1 Web Prototype Reference](docs/RECLAIM-v1-Prototype.html)

---

## Architecture
- **UI:** Jetpack Compose, Material 3, edge-to-edge single-activity [`ReclaimNavGraph`](app/src/main/java/com/steffy/reclaim/navigation/ReclaimNavGraph.kt) (`Home`, `Habits`, `Health`, `Coach`, `Sleep`) + [`HealthOnboardingFlow`](app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt).
- **State:** `StateFlow`-backed `ViewModel` ([`HealthCoachViewModel`](app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt)).
- **Domain:** Pure unit-tested Kotlin logic ([`HealthCoachEngine`](app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt), [`PlanEngine`](app/src/main/java/com/steffy/reclaim/domain/PlanEngine.kt), [`InsightsEngine`](app/src/main/java/com/steffy/reclaim/domain/InsightsEngine.kt), [`ReminderSchedule`](app/src/main/java/com/steffy/reclaim/notifications/ReminderSchedule.kt)).
- **Data:** Room `2.6.1` database [`ReclaimDatabase`](app/src/main/java/com/steffy/reclaim/database/ReclaimDatabase.kt) (`version = 4`, tested migrations `1→2`, `2→3`, `3→4`) + transactional [`RoomHealthCoachRepository`](app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt).

---

## Tech Stack
- Kotlin `2.0.21` · Android Gradle Plugin `8.7.3` · KSP `2.0.21-1.0.28`
- Jetpack Compose BOM `2024.12.01` · Material 3 · Lifecycle `2.8.7`
- Room `2.6.1` · JUnit `4.13.2` · Robolectric `4.14.1`
- `minSdk 24` · `compileSdk 35` · `targetSdk 35` · JDK `17`

---

## Build & Verify
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --offline
```
- **Unit & Robolectric Tests:** `28` tests across `7` suites (`HealthCoachEngineAndRepoTest`, `ReclaimV1MigrationAndRepoTest`, `WeightMigrationTest`, `ReclaimV1EngineTest`, `ReminderScheduleTest`, `ProfileModelsTest`, `WeightModelsTest`).
- **Debug APK Output:** `app/build/outputs/apk/debug/app-debug.apk`

---

## License
MIT — see [LICENSE](LICENSE).
