# LifeOs — Software Requirements Specification (SRS)

**Product Name:** LifeOs  
**Platform:** Android (Kotlin, Jetpack Compose, Material 3, Room)  
**Mode:** Health-Only Personal Transformation & Daily Accountability Coach  
**Architecture Model:** 100% Free, Offline-First, On-Device Persistence  
**Schema Version:** Room `v4` (`app/schemas/com.steffy.reclaim.database.ReclaimDatabase/4.json`)

---

## 1. Purpose & Scope

### 1.1 Product Purpose
LifeOs is a zero-bluff, mentor-driven personal health transformation application built for users committing to concrete multi-month weight goals (for example, losing `25 kg` in `4 months`). Instead of overwhelming users with generic multi-category menus or paid cloud subscriptions, LifeOs disables non-health categories and converts user profile inputs into **one actionable Daily Plate**, **Weekly consistency targets**, and a **Monthly milestone roadmap**, backed by live daily logging and deterministic offline mentor coaching.

### 1.2 Constraints & Non-Goals
- **Offline-First & Zero Cost:** All calculations, persistence, coaching responses, analytics charts, and notifications run locally on the device. No external LLM calls, paid APIs, cloud auth, ads, or telemetry SDKs are permitted.
- **Health-Only Scope:** Active UI routes focus strictly on Health (weight goal, diet/protein, water, steps/cardio, sleep, mood check-in, and mentor coaching).
- **Safe Guardrails:** Non-medical educational guidance only; aggressive weight-loss targets never bypass minimum daily calorie floors (`1,500 kcal` Male / `1,200 kcal` Female).

---

## 2. User Flow & Navigation Architecture

### 2.1 Application Entry Routing
At launch (`MainActivity` → `ReclaimNavGraph`):
1. If `coachUiState.isLoading == true`: display a centered pastel `CircularProgressIndicator`.
2. If `profile == null` or `profile.onboardingCompleted == false` (or `Edit Profile` is open): launch **Phase 1 Onboarding Flow (`HealthOnboardingFlow`)** without the bottom navigation bar.
3. Once `onboardingCompleted == true`: route to **Phase 2 Main Shell** featuring a 5-destination bottom `NavigationBar`:
   - `Home` (`Screen.Home`)
   - `Habits` (`Screen.Habits`)
   - `Health` (`Screen.Health`)
   - `Coach` (`Screen.Coach`)
   - `Sleep` (`Screen.Sleep`)

### 2.2 Back Navigation Behavior (`BackHandler`)
- When editing an already-completed profile inside `HealthOnboardingFlow`: system Back cancels editing and returns to the active Phase 2 screen.
- When on `Habits`, `Health`, `Coach`, or `Sleep`: system Back navigates to `Home`.
- When on `Home` (or initial mandatory onboarding): system Back exits normally.

---

## 3. Functional Requirements

### 3.1 Phase 1 — Onboarding & Body Profile (`FR-1xx`)

| ID | Screen | Requirement & Exact Behavior | Implementation |
|---|---|---|---|
| **FR-101** | Step 1 · Welcome | Display `LifeOs ✦`, tagline, full `HAPPY` mascot (`mascot_happy`), frosted glass summary card, and `Get Started →` CTA navigating to `BODY_AND_GOAL`. | `WelcomeStep` in `HealthOnboardingScreens.kt` |
| **FR-102** | Step 2 · Body & Goal | Collect 7 required inputs: `Name` (1–24 chars), `Sex` (`Male`/`Female`), `Age` (16–80), `Height` (120–230 cm), `Current Weight` (35.0–250.0 kg), `Target Weight` (35.0–250.0 kg, `abs(current - target) >= 1.0 kg`), and `Timeline` (1–12 months). | `HealthCoachEngine.validateBodyStep` |
| **FR-103** | Step 2 · Live Readout | As inputs change cleanly, calculate and display Total Change (`kg`), Weekly Pace (`kg/wk`), Total Weeks (`round(months * 4.33).coerceAtLeast(4)`), Starting BMI, and Target BMI. | `BodyAndGoalStep` |
| **FR-104** | Step 2 · Pace Guardrail | When weight-loss mode (`target <= current`) yields `requiredPace > 1.0 kg/wk`, render an amber Coach Guardrail notice informing the user that safe calorie floor, protein, hydration, and `7.5h` sleep stay locked. Never block saving. | `BodyAndGoalStep` & `HealthCoachEngine.buildPlan` |

### 3.2 Phase 1 — Food Choices, Routine & Coach Style (`FR-2xx`)

| ID | Field | Allowed Values / Options | Default |
|---|---|---|---|
| **FR-201** | `DietPreference` | `Pure Veg`, `Eggetarian`, `Non-Veg`, `Vegan` (each paired with protein food examples) | `PURE_VEG` |
| **FR-202** | `MealPattern` | `3 Clean Meals` (`3`), `2 Meals + 1 Snack` (`3`), `16:8 Window (12–8 PM)` (`2`) | `THREE_CLEAN_MEALS` |
| **FR-203** | `FoodEnvironment` | `Home-Cooked`, `Hostel / Tiffin`, `Mixed` | `HOME_COOKED` |
| **FR-204** | `CoachActivityLevel` & `JointFilter` | Activity: `Sedentary` (`1.2x`, `7,000` steps), `Light` (`1.375x`, `8,500` steps), `Moderate` (`1.55x`, `10,000` steps). Joints: `Standard`, `Knee / Back Safe`. | `LIGHT`, `STANDARD` |
| **FR-205** | Timing, Cutouts & Style | `Wake Time` (`07:00`), `Sleep Time` (`23:00`), multi-select `CutoutRule` (`ZERO_SUGAR`, `NO_JUNK`, `NO_LATE_EATING`, `HIGH_PROTEIN`), `CoachStyle` (`DIRECT`, `CALM`). | `DIRECT` |

### 3.3 Deterministic Target Engine (`FR-3xx`)

Implemented in [`HealthCoachEngine.buildPlan`](../app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt):

1. **FR-301 · BMR (Mifflin-St Jeor):**
   - `bmr = round(10 * currentWeightKg + 6.25 * heightCm - 5 * age + sexOffset)` where `sexOffset = +5` (`MALE`) or `-161` (`FEMALE`).
2. **FR-302 · Maintenance (TDEE) & Daily Calories:**
   - `tdee = round(bmr * activityLevel.multiplier)`.
   - Weight loss: `dailyCalories = max(safeFloor, round(tdee - min(850, (requiredPace * 7700) / 7)))`, where `safeFloor = 1500` (`MALE`) / `1200` (`FEMALE`).
   - Weight gain: `dailyCalories = round(tdee + min(500, (requiredPace * 7700) / 7))`.
3. **FR-303 · Protein, Water, Steps & Sleep:**
   - `dailyProteinG = round(targetWeightKg * 1.4).coerceIn(55, 190)`
   - `dailyWaterMl = (((round(currentWeightKg * 35.0).coerceIn(2500, 4000)) + 125) / 250) * 250` (nearest `250 ml` increment).
   - `dailyStepsTarget = activityLevel.startingSteps` (`7000`, `8500`, or `10000`).
   - `dailySleepHours = 7.5`.
4. **FR-304 · Weekly Targets:**
   - `weeklyOnPlateDays = 6` (days meeting `>= 75%` of `DailyHealthLog.plateChecks`).
   - `weeklyStepVolume = dailyStepsTarget * 7`.
   - `expectedWeeklyRangeLabel`: realistic fat-loss pace range derived from daily calorie delta (`0.85x` to `min(requiredPace, 1.25x)`).
5. **FR-305 · Monthly Roadmap (`buildMonthlyRoadmap`):**
   - Generates `durationMonths` sequential `MonthlyMilestone` checkpoints ending cleanly at `targetWeightKg`. For multi-month loss plans (`months >= 3`), Month 1 allocates `28%` of total delta (accounting for initial glycogen/water loss), dividing remaining `72%` evenly across Months `2..N`.
6. **FR-306 · Target Preview & Commit:**
   - Step 4 (`TargetPreviewStep`) renders switchable `Daily`, `Weekly`, and `Monthly` tabs; tapping `Lock Plan & Start Day 1 →` atomically writes `health_coach_profile`, seeds initial `weight_entries` if empty, syncs legacy `profile_configuration`, and transitions to `Home`.

### 3.4 Phase 2 — Live Daily Tracker (`FR-4xx`)

| ID | Screen | Requirement & Exact Interaction | Persistence Mutation |
|---|---|---|---|
| **FR-401** | Home | Display time-of-day greeting, `Week · X/6 On-Plate` badge, `Night Check-In` pill, peeking companion (`HAPPY` / `PROUD`), live `Daily Progress (done/total · %)` bar, `Today's Focus` next unchecked item, `-kg` goal progress bar, and Mentor Coach shortcut. | Reads `health_coach_profile` + `daily_health_logs` |
| **FR-402** | Home Quick Tiles | Tapping `Steps (+1k)` increments `stepsCount += 1000`; `Water (+250ml)` increments `waterMl += 250`; `Meals (+Meal)` toggles next pending meal slot (`breakfast → lunch → dinner`); `Sleep` navigates to `Sleep` tab. | `addSteps`, `addWater`, `toggleMeal` in Room |
| **FR-403** | Habits (Daily Plate) | Filterable checklist (`All`, `Meals`, `Walk`, `Sleep`) covering Water (`+250ml` row tap, `+500ml` pill), Steps (`+1000` tap, `Set` modal dialog up to `50,000`), Cardio toggle, Meal slot toggles, active `CutoutRule` toggles, and Sleep target shortcut. | `DailyHealthLogEntity` upserted atomically |
| **FR-404** | Health · Overview | Shows current weight (`kg`), change since Day 1, cubic Bezier `ReclaimWeightTrendChart` over sorted `weight_entries`, current vs target BMI, tap-to-hydrate Water card (`+250ml`), Meal circle chips (`B`, `L`, `D`), and `Log Today's Weight (kg)` validated dialog (`30.0–300.0 kg`). | `logWeightKg` updates `weight_entries`, `health_coach_profile`, and `profile_configuration` |
| **FR-405** | Health · Meals & Roadmap | `Meals` tab displays daily calorie/protein budget, diet-specific protein sources, meal toggles, and editable `mealNotes` saved locally (`<= 240` chars). `Roadmap` tab shows `Weekly Consistency (X/6)` + Monthly milestone cards auto-checked as `currentWeightKg` reaches each target. | `updateMealNotes`, reactive queries |
| **FR-406** | Sleep & Night Check-In | Displays glowing radial Sleep Orb, quick hour pills (`6h`, `7h`, `7.5h`, `8h`, `8.5h`), 7-day vertical bar chart from `weekLogs`, `SLEEPY` peeking card, and Night Check-In (`1–5` mood faces, reflection note `<= 280` chars, `Submit Day & Lock Score`). | `logSleep`, `submitNightCheckIn` |

### 3.5 Offline Mentor Coach & Utilities (`FR-5xx`)
- **FR-501 · Quick & Free-Text Coaching:** `MentorCoachChatScreen` displays quick-tap prompts (`Plan my day`, `Analyze my week & pace`, `I slipped — reset me today`) plus free-text input handled deterministically by `HealthCoachEngine.generateMentorReply` using remaining steps/water/meals, 7-day on-plate consistency, food/protein/sleep guidance, and the user's `CoachStyle` (`DIRECT` vs `CALM`).
- **FR-502 · Profile Re-Calibration:** `Edit Profile & Goal` re-opens Step 2 (`BODY_AND_GOAL`) pre-populated with current profile fields while preserving `startingWeightKg` and weight history.
- **FR-503 · Local Reminders & Export:** Toggle daily local notifications (`AlarmManager`), send test reminder (handling Android 13+ `POST_NOTIFICATIONS` permission), and share full local database JSON via Android `ACTION_SEND`.

---

## 4. Data Model & Database Schema (Room `v4`)

Database: `ReclaimDatabase` (`reclaim_database`, `version = 4`), tested migrations `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`.

### 4.1 `health_coach_profile` (Singleton, `id = 1`)
Stores onboarding status, demographics (`name`, `sex`, `age`, `heightCm`), weights & horizon (`startingWeightKg`, `currentWeightKg`, `targetWeightKg`, `durationMonths`, `journeyStartEpochDay`), diet/lifestyle enums (`dietType`, `mealPattern`, `foodEnvironment`, `activityLevel`, `jointFilter`, `wakeTime`, `sleepTime`, `cutoutsCsv`, `coachStyle`), and derived daily/weekly targets (`dailyCalories`, `dailyProteinG`, `dailyWaterMl`, `dailyStepsTarget`, `dailySleepHours`, `weeklyOnPlateDays`, `paceKgPerWeek`).

### 4.2 `daily_health_logs` (Primary Key: `epochDay`)
Stores per-day live tracking (`stepsCount`, `waterMl`, `breakfastDone`, `lunchDone`, `dinnerDone`, `mealNotes`, `sleepHours`, `workoutDone`, `sugarFree`, `noJunk`, `noLateEating`) and Night Check-In submission (`submittedAt`, `moodScore`, `nightNote`).

### 4.3 Preserved Legacy Tables (Backward Compatibility)
`profile_configuration`, `weight_entries`, `goals`, `tasks`, `xp_events`, `mirror_entries`, `app_meta` remain intact so all existing user data and v1–v3 migrations upgrade cleanly to v4 without data loss.

---

## 5. Visual Design System & Mascot Mapping

### 5.1 Pastel Lavender-Pink Theme Tokens (`ui/theme/Color.kt`)
- **Canvas Backdrop:** 3-stop gradient `PastelLavenderBg` (`#E8D5FA`) → `PastelMidBg` (`#F5E6F6`) → `PastelPinkBg` (`#FCE3EE`).
- **Frosted Cards:** `PastelGlassSurface` (`#B8FFFFFF`), `PastelGlassStrong` (`#D6FFFFFF`), border `PastelGlassBorder` (`#EBFFFFFF`), rounded `20–22 dp` corners.
- **Primary Gradient CTAs:** Diagonal pill gradient `PastelPurpleStart` (`#9C7CF8`) → `PastelPurpleMid` (`#865CF0`) → `PastelPurpleEnd` (`#7648E5`).
- **Typography Ink:** `PastelPlumText` (`#261D3A`) primary, `PastelMutedText` (`#6E5F86`) secondary, `PastelSuccessGreen` (`#35925E`), `PastelWarningInk` (`#7A4909`) on warm cream (`#FFF4E3` → `#FCE9D5`).

### 5.2 Mascot Sprite Expressions (`640×739` HD Transparent PNGs)
- `mascot_happy.png`: Welcome hero & active-day Home default.
- `mascot_focused.png`: Body & Goal setup (`-5°` tilt).
- `mascot_proud.png`: Plan Ready & Home card peek when daily plate is `100%` complete.
- `mascot_sleepy.png`: Sleep & Recovery card peek (`Zzz`).
- `mascot_coach.png`: Food & Routine setup (`+5°` tilt) & Mentor Coach card.
- `mascot_launcher_fg.png`: `432×432` adaptive foreground icon inset inside Android's safe zone over the pink-lavender `ic_launcher_background.xml` gradient.

---

## 6. Non-Functional Requirements & Verification

| Category | Requirement / Verification Status |
|---|---|
| **Determinism & Safety** | BMR, calorie floor, water scaling, monthly roadmap, and coach responses are pure functions covered by [`HealthCoachEngineAndRepoTest`](../app/src/test/java/com/steffy/reclaim/coach/HealthCoachEngineAndRepoTest.kt). |
| **Persistence & Migrations** | Tested Room `1→2`, `2→3`, and `3→4` migrations ensure zero data loss across upgrades (`WeightMigrationTest`, `ReclaimV1MigrationAndRepoTest`, `HealthCoachEngineAndRepoTest`). |
| **Test Execution** | Verified via `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --offline`: **28/28 unit tests passed across 7 suites (`0` failed, `0` skipped)** + debug APK build green. |
| **Minimum SDK & Tooling** | Android API `24` (`minSdk`) to `35` (`targetSdk` / `compileSdk`), Kotlin `2.0.21`, JDK `17`. |
