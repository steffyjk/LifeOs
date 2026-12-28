# LifeOs (`com.steffy.reclaim`) — Multidisciplinary Codebase Audit

**Repository:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`)  
**Scope:** Static source-code audit across all 10 specialist teams (Teams A–J)  
**Constraints:** 100% offline-first, zero paid third-party APIs/cloud services, analysis-only (zero code changes)

---

## Audit Summary & Verification Methodology

### 1. Environment & Verification Honesty Statement
- **Runtime Gradle Execution Status:** **BLOCKED / NOT RUN IN SANDBOX.** Executing `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --offline` exited with code `1` due to sandbox filesystem permissions (`java.io.FileNotFoundException: C:\Users\ADMIN\.gradle\wrapper\dists\gradle-8.9-bin\90cnw93cvbtalezasaz0blq0a\gradle-8.9-bin.zip.lck (Access is denied)`), and direct `gradle.bat --version` failed with exit code `1` (`Failed to load native library 'native-platform.dll' for Windows 11 amd64`). No instrumented device/emulator test run was executed.
- **Pre-Existing Build Artifacts:** XML reports present in `app/build/test-results/testDebugUnitTest/*.xml` (timestamped `2026-12-28T09:58:49Z..52Z`, prior to commit `8a14386`) record **28 unit/Robolectric tests across 7 suites** (`0` failures, `0` errors, `0` skipped).
- **Static Test Inventory (Verified in Commit `8a14386`):** **10 test files / 38 `@Test` methods total**:
  - `app/src/test/`: **7 files / 28 `@Test` methods** (`HealthCoachEngineAndRepoTest`: 4, `ReclaimV1MigrationAndRepoTest`: 2, `WeightMigrationTest`: 1, `ReclaimV1EngineTest`: 6, `ReminderScheduleTest`: 4, `ProfileModelsTest`: 6, `WeightModelsTest`: 5).
  - `app/src/androidTest/`: **3 files / 10 `@Test` methods** (`WeightMigrationTest`: 1, `ProfilePersistenceTest`: 3, `WeightPersistenceTest`: 6).
- **Methodology:** Every finding below is grounded in direct static inspection of the checked-out Kotlin sources, Gradle scripts, Android manifest, Room schemas (`1.json`–`4.json`), resources, documentation (`README.md`, `docs/SRS.md`), and prototypes at commit `8a14386`. Zero test outcomes were fabricated.

### 2. Finding Severity Distribution

| Team | Specialist Role | Critical | High | Medium | Low | Total |
|---|---|---|---|---|---|---|
| **Team A** | Product Manager | 1 | 2 | 1 | 0 | 4 |
| **Team B** | Android Software Architect | 0 | 2 | 2 | 0 | 4 |
| **Team C** | Senior Kotlin Engineer | 0 | 2 | 2 | 1 | 5 |
| **Team D** | UI/UX Design Director | 0 | 2 | 2 | 0 | 4 |
| **Team E** | Health & Habit Product Specialist | 1 | 2 | 2 | 0 | 5 |
| **Team F** | Database & Data Engineer | 0 | 2 | 2 | 0 | 4 |
| **Team G** | QA & Automation Engineer | 0 | 2 | 1 | 0 | 3 |
| **Team H** | Security & Privacy Engineer | 0 | 1 | 2 | 1 | 4 |
| **Team I** | Performance Engineer | 0 | 1 | 2 | 0 | 3 |
| **Team J** | Technical Lead | 1 | 1 | 1 | 0 | 3 |
| **Total** | **All 10 Teams** | **3** | **17** | **17** | **2** | **39** |

---

## Team A — Product Manager Audit

### AUD-A01 — JSON Backup Export Exports Legacy `schemaVersion: 3` Data and Omits Active Coach Tables
1. **Severity:** `Critical`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onCreate`, lines 55–58; `onExportJson`, lines 127–137)
   - `app/src/main/java/com/steffy/reclaim/reclaim/ReclaimViewModel.kt` (`init`, lines 70–74; `exportJson()`, line 264)
   - `app/src/main/java/com/steffy/reclaim/data/reclaim/ReclaimRepository.kt` (`ensureInitialized()`, lines 100–124; `seedStarterWorkspace()`, lines 126–263; `exportAsJson()`, lines 564–647)
3. **Existing Implementation:** `MentorCoachChatScreen` exposes an `"Export Local Backup JSON"` button wired through `ReclaimNavGraph` to `MainActivity.onExportJson`, which calls `reclaimViewModel.exportJson()` (`RoomReclaimRepository.exportAsJson()`). Meanwhile, `MainActivity.onCreate()` unconditionally instantiates `ReclaimViewModel`, whose `init` block runs `repository.ensureInitialized()` and seeds legacy 4-pillar v1 starter goals/tasks/XP into Room on first launch.
4. **Problem:** `RoomReclaimRepository.exportAsJson()` writes `"schemaVersion": 3` containing legacy `goals`, `tasks`, `xpEvents`, `mirrorEntries`, `weightEntries`, and `meta` — completely omitting `health_coach_profile` and `daily_health_logs`, which hold all active LifeOs user profile, targets, habits, sleep, meal notes, and night check-in data.
5. **Consequences:** Users who tap `"Export Local Backup JSON"` expecting a full backup of their LifeOs health plan and daily logs receive a decoy JSON payload of synthetic legacy starter data (plus weight entries) and silently lose all Health Coach data if they wipe or switch devices.
6. **Recommended Solution:** Implement a unified, offline-first `v4`/`v5` backup exporter inside `HealthCoachRepository` (or a dedicated `LocalBackupRepository`) that serializes `health_coach_profile`, `daily_health_logs`, `weight_entries`, `profile_configuration`, and any non-empty legacy tables with `"schemaVersion": 4` (or `5`), plus a corresponding local JSON restore/import flow, and remove eager `ReclaimViewModel` seeding from `MainActivity`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Blocks Phase 0 P0 data-safety sign-off; coordinated with `AUD-F04` and `AUD-H01`.

### AUD-A02 — `CutoutRule.HIGH_PROTEIN` Is Selectable in Onboarding but Ignored in Daily Habits, Scoring, and Persistence
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`CutoutRule.HIGH_PROTEIN`, line 56; `DailyHealthLog.plateChecks`, lines 250–268)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt` (`FoodAndRoutineStep`, lines 476–488)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`CoachHabitsScreen`, lines 442–448)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`toggleCutout`, lines 194–203)
3. **Existing Implementation:** Onboarding Step 2 (`FoodAndRoutineStep`) renders all `CutoutRule.entries`, allowing users to select `HIGH_PROTEIN ("High-Protein Focus")` and persisting it in `cutoutsCsv`. However, `CoachHabitsScreen` explicitly filters `profile.cutouts.filter { it != CutoutRule.HIGH_PROTEIN }`, `DailyHealthLog.plateChecks()` never adds a check item for `HIGH_PROTEIN`, and `RoomHealthCoachRepository.toggleCutout()` returns `log` unchanged on `CutoutRule.HIGH_PROTEIN`.
4. **Problem:** A user-selected daily rule disappears after onboarding and has zero representation in `DailyHealthLogEntity` or daily plate completion math.
5. **Consequences:** Erodes user trust (`"I picked High-Protein Focus during setup, where did it go?"`) and skews the daily completion denominator relative to user expectations.
6. **Recommended Solution:** Add a persisted `highProteinDone: Boolean` column to `daily_health_logs` via non-destructive Room migration (`v4 -> v5`), include `CutoutRule.HIGH_PROTEIN` in `plateChecks()`, render it in `CoachHabitsScreen`, and implement `toggleCutout` for `HIGH_PROTEIN` (or make it a distinct nutrition preference if separated from cutouts).
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** Requires Room `v4 -> v5` migration (`AUD-F03`) or immediate UI/domain fix if backed by a new column.

### AUD-A03 — Full Weight History, Past-Entry Correction, and Legacy 4-Pillar Screens Are Unreachable
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/navigation/Screen.kt` (`Screen` enum, lines 13–22)
   - `app/src/main/java/com/steffy/reclaim/navigation/ReclaimNavGraph.kt` (`ReclaimNavGraph`, lines 136–180)
   - `app/src/main/java/com/steffy/reclaim/feature/progress/WeightTrackingScreen.kt` (`WeightTrackingScreen`, lines 46–282)
   - `app/src/main/java/com/steffy/reclaim/feature/v1/TodayScreen.kt` (`TodayScreen`, lines 71–720)
   - `app/src/main/java/com/steffy/reclaim/feature/settings/ProfileGoalsScreen.kt` (`ProfileGoalsScreen`, lines 38–273)
3. **Existing Implementation:** `ReclaimNavGraph` renders only the 5 active Coach screens (`CoachHomeScreen`, `CoachHabitsScreen`, `CoachHealthScreen`, `MentorCoachChatScreen`, `CoachSleepAndCheckInScreen`) plus `HealthOnboardingFlow`. The dedicated `WeightTrackingScreen` (with chronological list, delta vs. previous, and past-entry edit), `ProfileGoalsScreen`, and the 4 v1 screens (`TodayScreen`, `GoalsScreen`, `InsightsScreen`, `MeScreen`) have zero navigation entry points.
4. **Problem:** Users who mistype a weight entry on an earlier day cannot view or correct individual `weight_entries` in `CoachHealthScreen`, even though full tested DAO/repository/UI logic exists in `WeightTrackingScreen` and `RoomProfileRepository.updateWeightEntry`.
5. **Consequences:** Permanent chart distortion from accidental typos and significant dead-code bloat in the APK.
6. **Recommended Solution:** Surface weight history & entry-correction directly inside `CoachHealthScreen` (or as a typed sub-route from `Health -> Overview`), and retire/quarantine unreachable legacy v1 screens after extracting any reusable comeback/theme/privacy mechanics.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-B02` (sub-route navigation) and `AUD-J01` (legacy retirement).

### AUD-A04 — Product Coverage Stops at Basic Checkboxes Without Structured Workouts, Food Diary, Daily Planning, or Deep Analytics
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`CoachHabitsScreen`, lines 410–419)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachHealthScreen` `Meals` tab, lines 190–240)
   - `app/src/main/java/com/steffy/reclaim/database/HealthCoachEntities.kt` (`DailyHealthLogEntity`, lines 41–58)
3. **Existing Implementation:** Workouts are a single boolean (`workoutDone`), meals are 3 boolean checkboxes plus a 240-char `mealNotes` string, daily planning does not exist beyond static `plateChecks`, and analytics consist of a 7-day sleep bar chart and unlabelled weight line.
4. **Problem:** Users aiming for multi-month transformation (`1–12` months) lack guided joint-safe workout routines, offline meal/calorie/protein estimation, daily time-blocking, and multi-week trend correlations.
5. **Consequences:** Low long-term retention past Week 2 once novelty wears off and users need practical execution tools rather than generic checkboxes.
6. **Recommended Solution:** Prioritize modular offline-first domain expansions in Phases 2–5 (Workout Library & Session Logger, Local Indian/Global Food Diary Estimator, Daily Time-Block Planner, Habit Intelligence & Analytics) while preserving the single-plate simplicity on `Home`.
7. **Estimated Effort:** `L (3–5d+ per domain)`
8. **Dependencies:** Depends on Phase 0 bug fixes, Room `v5+` schema expansion (`AUD-F03`), and navigation scaling (`AUD-B02`).

---

## Team B — Android Software Architect Audit

### AUD-B01 — Manual `Application` Wiring Without Cohesive DI Container or Lifecycle-Scoped Dependencies
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/ReclaimApplication.kt` (lines 13–32)
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onCreate`, lines 48–58)
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`HealthCoachViewModelFactory`, lines 299–307)
   - `app/src/main/java/com/steffy/reclaim/reclaim/ReclaimViewModel.kt` (`ReclaimViewModelFactory`, lines 267–275)
   - `app/src/main/java/com/steffy/reclaim/profile/ProfileViewModelFactory.kt` & `app/src/main/java/com/steffy/reclaim/weight/WeightTrackingViewModelFactory.kt`
3. **Existing Implementation:** `ReclaimApplication` exposes 4 `lateinit var` repository properties initialized in `onCreate()`, and `MainActivity` manually casts `application as ReclaimApplication` to construct `ViewModelProvider.Factory` instances. Two of the four repositories (`profileRepository`, `weightRepository`) have no active UI consumers.
4. **Problem:** As new domain engines and repositories (Workouts, Food Diary, Daily Planner, Analytics, Backup) are added, `MainActivity` and `ReclaimApplication` will accumulate boilerplate factories and cross-cutting singletons without constructor-testable `AppContainer` boundaries or dispatcher injection (`IoDispatcher`).
5. **Consequences:** Tight coupling to `MainActivity`, harder unit testing of ViewModels/repositories with fake dispatchers/clocks, and fragile manual wiring.
6. **Recommended Solution:** Introduce a pure-Kotlin offline `AppContainer` (or optional compile-time Hilt if desired, keeping zero runtime network/paid deps) exposing repository interfaces, `Clock`/`EpochDayProvider`, `CoroutineDispatcher`s, and a unified `ViewModelFactory` registry.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Blocks clean multi-feature expansion in Phases 2–5 (`AUD-B03`).

### AUD-B02 — Enum-Only `Screen` Navigation With 28-Parameter Prop Drilling in `ReclaimNavGraph`
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/navigation/Screen.kt` (lines 13–22)
   - `app/src/main/java/com/steffy/reclaim/navigation/ReclaimNavGraph.kt` (`ReclaimNavGraph`, lines 40–70, 130–181; 28 parameters at lines 42–69)
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`selectedScreen`, line 87; `BackHandler`, lines 89–97; `ReclaimNavGraph(...)`, lines 99–167 passing 27 arguments)
3. **Existing Implementation:** Navigation relies on a single `rememberSaveable { mutableStateOf(Screen.Home) }` for 5 flat tabs and `AnimatedContent`. All screen callbacks (25+ lambdas) are hoisted through `MainActivity` into `ReclaimNavGraph` (`28` parameters total; `27` passed from `MainActivity`).
4. **Problem:** There is no back-stack for detail screens (e.g., weight history, workout player, food search, planner block editor, analytics drilldown), no parameterized route arguments, and every new user action forces signature changes across `MainActivity`, `ReclaimNavGraph`, and screen composables.
5. **Consequences:** Adding 5+ new domain screens will make `MainActivity` and `ReclaimNavGraph` unmaintainable and break standard Android back-navigation expectations.
6. **Recommended Solution:** Adopt typed Kotlin `@Serializable` / sealed-interface routes (either Jetpack Navigation Compose or a lightweight type-safe route stack if keeping minimal dependencies) with screen-level ViewModels/action-sealed-intents instead of 28-parameter lambda prop drilling.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-B01` and `AUD-A03`.

### AUD-B03 — Monolithic Single-Module Package Layout Mixing 3 Competing Product Generations
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `settings.gradle.kts` (`include(":app")`)
   - `app/src/main/java/com/steffy/reclaim/` (`coach/`, `feature/coach/`, `reclaim/`, `feature/v1/`, `profile/`, `weight/`, `feature/progress/`, `feature/settings/`, `core/ui/`)
3. **Existing Implementation:** A single Gradle module `:app` contains active Health Coach classes alongside legacy RECLAIM v1 and legacy Profile/Weight stacks, with domain engines (`HealthCoachEngine`, `PlanEngine`, `InsightsEngine`) co-located in `domain/` and duplicated UI primitives in `core/ui/`.
4. **Problem:** No package/module isolation enforces dependency direction (e.g., preventing `MainActivity` or `feature/coach` from depending on legacy `reclaim`), and `core/ui` mixes active pastel components with dead v1/botanical components.
5. **Consequences:** Accidental cross-imports (as occurred with `MainActivity` calling `ReclaimViewModel.exportJson()`), slow incremental builds as features grow, and high onboarding friction for engineers.
6. **Recommended Solution:** Reorganize into strict feature-first packages (`core/database`, `core/designsystem`, `core/domain`, `core/notifications`, `feature/onboarding`, `feature/home`, `feature/habits`, `feature/health`, `feature/workouts`, `feature/nutrition`, `feature/planner`, `feature/coach`, `feature/sleep`, `feature/analytics`) — or Gradle multi-module if build-cache scaling warrants it — after retiring dead legacy code.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-J01`, `AUD-B01`.

### AUD-B04 — Zero Error Handling or Persistence-Failure Channels in `HealthCoachViewModel`
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`init`, lines 75–92; `lockPlanAndStart` through `submitNightCheckIn`, lines 181–278)
   - Contrast: `app/src/main/java/com/steffy/reclaim/profile/ProfileViewModel.kt` (lines 23–40, 71–87)
3. **Existing Implementation:** Every `viewModelScope.launch { repository.... }` call in `HealthCoachViewModel` omits `try/catch` (and `CancellationException` rethrow), and `uiState` has no `errorMessage` or `MutableSharedFlow<CoachEvent>` channel. Meanwhile `MainActivity.kt` (lines 154–165) fires optimistic Snackbars (`"Weight saved"`, `"Day submitted!"`) before the async Room transaction finishes.
4. **Problem:** If a SQLite constraint, disk-full error, or migration failure occurs inside `RoomHealthCoachRepository`, the coroutine crashes the process (`UncaughtExceptionHandler`) or the user sees a false success Snackbar.
5. **Consequences:** Unhandled crashes on low-storage devices and misleading confirmation messages.
6. **Recommended Solution:** Add a typed `Result` / `UiEvent` channel (`SharedFlow<CoachUiEvent>`) in `HealthCoachViewModel`, catch non-cancellation `Throwable`s around repository calls, and emit Snackbar/error states only after repository transactions succeed.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None (standalone ViewModel/MainActivity fix).

---

## Team C — Senior Kotlin Engineer Audit

### AUD-C01 — `Today's Focus` Card Click Always Toggles `workoutDone` Even When Showing Steps, Water, Meals, or Sleep
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`CoachHomeScreen`, line 93 `nextFocus`, lines 230–249 `Today's Focus` `ReclaimGlassCard`, specifically lines 233–235)
3. **Existing Implementation:** Line 93 computes `nextFocus = log.plateChecks(profile).firstOrNull { !it.second }?.first ?: "All daily items complete! Submit tonight."` (e.g., `"Drink 3.0 L water"` or `"Walk 8500 steps"`). However, lines 233–235 hardcode:
   ```kotlin
   onClick = {
       if (!log.workoutDone) onToggleWorkout() else onOpenHabits()
   }
   ```
4. **Problem:** Tapping `"Today's Focus"` when it displays `"Drink 3.0 L water"` silently marks `"Daily cardio / movement"` (`workoutDone = true`) instead of hydrating or opening the relevant action.
5. **Consequences:** Corrupts workout completion metrics and confuses users who see their cardio checkmark toggle when tapping a water/steps prompt.
6. **Recommended Solution:** Replace `firstOrNull { !it.second }?.first` with a typed `PlateCheckItem(id, label, completed, action)` domain model in `DailyHealthLog.plateChecks()` so `Today's Focus` dispatches the exact matching action (`addWater(250)`, `addSteps(1000)`, `toggleWorkout()`, `openSleep()`, etc.) or navigates to `Habits` when ambiguous.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

### AUD-C02 — `MealPattern.IF_16_8` (`mealCount = 2`) Overflows to `3/2` Meals on `Home` Quick Tile
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`MealPattern.IF_16_8`, line 27 `mealCount = 2`; `DailyHealthLog.mealsCompleted`, lines 247–248)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`nextMealSlot`, lines 88–92; `+Meal` tile, lines 218–225)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`toggleMeal`, lines 172–180)
3. **Existing Implementation:** `nextMealSlot` computes `1` if `!breakfastDone`, `2` if `!lunchDone`, else `3` (`dinnerDone`). For `IF_16_8` (`mealCount = 2`), once Breakfast and Lunch are done (`2/2`), tapping the `+Meal` quick tile on `CoachHomeScreen` passes `slot = 3`, setting `dinnerDone = true`. Because `mealsCompleted` counts all three booleans (`listOf(breakfastDone, lunchDone, dinnerDone).count { it }`), the tile displays `"3/2"`.
4. **Problem:** Meal slot cycling is not bounded by `profile.mealPattern.mealCount`, and `IF_16_8` / `TWO_MEALS_SNACK` are mapped onto hardcoded `Breakfast`/`Lunch`/`Dinner` fields.
5. **Consequences:** Impossible `"3/2"` counter on the home dashboard and inability to untoggle meal 2 from the quick tile when `mealCount == 2`.
6. **Recommended Solution:** Bound `nextMealSlot` to `1..profile.mealPattern.mealCount` (or toggle slot `mealCount` / open meal sheet when already full), rename slot labels dynamically per `MealPattern` (`Meal 1 (12 PM)` / `Meal 2 (8 PM)` for `IF_16_8`; `Meal 1` / `Meal 2` / `Evening Snack` for `TWO_MEALS_SNACK`), and clamp `mealsCompleted` display or store normalized meal entries.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** Coordinated with `AUD-E03` and `AUD-F03`.

### AUD-C03 — `openEditProfile()` + `saveGeneratedPlan()` Ignores User Edits to `currentWeightKg`, and `toOnboardingInput()` Freezes Targets on `startingWeightKg`
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`openEditProfile`, lines 200–225, line 207)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`saveGeneratedPlan`, lines 78–86, lines 83–84)
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`HealthCoachProfile.toOnboardingInput`, lines 209–226, line 214)
3. **Existing Implementation:** `openEditProfile()` pre-fills `draft.currentWeightKg` with `profile.currentWeightKg`, letting the user edit it. However, `RoomHealthCoachRepository.saveGeneratedPlan()` sets `val latestLogged = weightDao.loadLatest()?.weightKg; val currentKg = latestLogged ?: input.currentWeightKg`, silently discarding the user's edited `currentWeightKg` whenever a prior `weight_entries` row exists. Additionally, `HealthCoachProfile.toOnboardingInput()` passes `currentWeightKg = startingWeightKg`, so `HealthCoachViewModel` (`line 115`) always displays static initial targets even after the user loses 10+ kg.
4. **Problem:** Editing current weight in `Edit Profile & Goal` appears to work in `TargetPreviewStep`, then reverts to the old weight upon saving; meanwhile live BMR/water targets never adapt to weight progress.
5. **Consequences:** Confusing UX on profile edit and stale calorie/water targets over multi-month transformations.
6. **Recommended Solution:** In `saveGeneratedPlan`, when `input.currentWeightKg` differs from `latestLogged`, record/update today's `weight_entries` row (matching `RoomProfileRepository.saveProfile` behavior) and persist `input.currentWeightKg`; explicitly separate initial plan snapshot vs. optional periodic adaptive target recalculation.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

### AUD-C04 — Silent Input Drops & Unbounded Truncations Across `Set` Steps, Weight Precision, Time Inputs, and Notes
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`showStepDialog`, lines 478–502, line 494)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt` (`FoodAndRoutineStep`, lines 456–469)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachHealthScreen` `mealNotes` lines 222–239; `showWeightDialog` lines 276–311; `CoachSleepAndCheckInScreen` `note` lines 518–530)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`take(240)` line 184, `take(280)` line 243)
3. **Existing Implementation:**
   - `showStepDialog` executes `stepText.toIntOrNull()?.let { onSetSteps(it) }; showStepDialog = false` — invalid or `> 50,000` input silently dismisses or clamps with zero error text.
   - `CoachHealthScreen.showWeightDialog` accepts `30.0..300.0` without using `WeightValidation.parseKilograms()` (allowing `75.1234` which repository silently rounds).
   - `wakeTime` and `sleepTime` are raw free-text `OutlinedTextField`s (`"25:99"` or `"abc"` accepted).
   - `mealNotes` (`240` chars) and `nightNote` (`280` chars) silently truncate in the repository without UI character counters or `maxLength` guards.
4. **Problem:** Inconsistent validation and silent truncation cause unexpected data loss or confusion.
5. **Consequences:** Corrupted `wakeTime`/`sleepTime` strings blocking future notification wiring, and silent user text loss in notes.
6. **Recommended Solution:** Add inline validation in `showStepDialog` (`0..50_000`), reuse `WeightValidation` 1-decimal validation in `CoachHealthScreen`, replace `wakeTime`/`sleepTime` text fields with a `Material3 TimePicker` (or `HH:mm` validator), and enforce `240`/`280` character counters in the UI.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

### AUD-C05 — Midnight Date Rollover Gap in `todayFlow` and Weekday Label Calculation Offset Risk
1. **Severity:** `Low`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onResume`, lines 37–41)
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`todayFlow`, line 70; `refreshToday`, lines 137–139)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`weekDays`, lines 357–365)
3. **Existing Implementation:** `todayFlow` only updates inside `MainActivity.onResume()`. If the user leaves the app open in the foreground past midnight (or receives a notification action while alive), `todayFlow` remains stuck on yesterday's `epochDay`. Additionally, `CoachSleepAndCheckInScreen` derives weekday initials manually via `(((d + 3L) % 7L) + 7L).toInt() % 7` instead of `Calendar`/`java.time` locale formatting.
4. **Problem:** Foreground sessions crossing midnight log next-day water/steps/meals onto yesterday's row; `weekDays` relies on magic epoch-day offset `3L` (1970-01-01 = Thursday) and non-localized single letters `"M","T","W","T","F","S","S"`.
5. **Consequences:** Misattributed daily logs for late-night users and subtle localization defects.
6. **Recommended Solution:** Observe `ACTION_DATE_CHANGED` / `ACTION_TIME_CHANGED` or check `todayEpochDay` on user actions in `HealthCoachViewModel`, and use `SimpleDateFormat("EEE", Locale.getDefault())` (or `java.time` with desugaring) for chart day labels.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

---

## Team D — UI/UX Design Director Audit

### AUD-D01 — Active Coach Screens Bypass `MaterialTheme.colorScheme`, `ReclaimTokens`, and `strings.xml` With Hardcoded Colors & Copy
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/ui/theme/Theme.kt` (`ReclaimTheme`, lines 60–74)
   - `app/src/main/java/com/steffy/reclaim/ui/theme/ReclaimTokens.kt` (`ReclaimSpace`, `ReclaimRadius`, lines 5–20)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt` (inline `Color(0xFFDCD0F2)` line 674; hardcoded strings throughout)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (inline `Color(0xFFE5F4E6)` line 413, `Color(0xFFFCEAD9)` line 452; hardcoded strings)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (inline `Color(0xFFC2687A)` line 150, `Color(0xFFD9C8F0)` line 331, `Color(0xFFBD9CFA)`/`0xFF7D4BE8`/`0xFF5B32BA` line 393, `moodBgs` line 492)
   - `app/src/main/res/values/strings.xml` (lines 1–127 — only `app_name` and 5 `nav_*` strings are used by active UI)
3. **Existing Implementation:** While `Color.kt`, `Theme.kt`, `ReclaimTokens.kt`, and `strings.xml` define theme tokens and string resources, the active `feature/coach/` screens import `Pastel*` global `val`s directly, inline raw `Color(0x...)` hex literals, use raw `.dp` numbers instead of `ReclaimSpace`/`ReclaimRadius`, and hardcode 100% of visible copy in Kotlin strings.
4. **Problem:** The active UI cannot support dark/calming evening mode, dynamic theming, or localization (`strings.xml`), and visual spacing/corner radii drift across cards (`18.dp`, `20.dp`, `22.dp`, `24.dp`).
5. **Consequences:** High cost to introduce a calming evening/dark-lavender mode or translate the app, and visual inconsistency as new domain screens are added.
6. **Recommended Solution:** Extend `ReclaimTheme` with a `CompositionLocal` `ReclaimDesignTokens` (semantic pastel surface/glass/tile/status tokens supporting Daylight Lavender-Pink + optional Evening Dark Lavender), standardize spacing/radii on `ReclaimSpace`/`ReclaimRadius`, and externalize all active UI strings to `strings.xml`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Blocks consistent Phase 2–5 UI scaling (`04-ui-ux-upgrade.md`).

### AUD-D02 — WCAG Contrast, TalkBack Semantics, and Touch-Target Deficiencies in Active Pastel UI
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/ui/theme/Color.kt` (`PastelMutedText = Color(0xFF6E5F86)` line 60, `PastelSuccessGreen = Color(0xFF35925E)` line 68, `PastelPurpleStart = Color(0xFF9C7CF8)` line 61, `PastelGlassSurface = Color(0xB8FFFFFF)` line 64)
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimPastelComponents.kt` (`ReclaimPillChip` line 193–196; `PastelCheckCircle` lines 330–358; `ReclaimWeightTrendChart` line 266)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachSleepAndCheckInScreen` mood faces, lines 501–516; `MealCircleChip`, lines 315–343)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`LiveQuickTile`, lines 297–336)
3. **Existing Implementation:**
   - `PastelSuccessGreen` (`#35925E`) on translucent `PastelGlassSurface` (`72%` white over `#E8D5FA`–`#FCE3EE` ~ `#F4ECF7`) achieves ~`3.4:1` contrast — below WCAG AA `4.5:1` for `bodySmall`/`labelLarge` text (`CoachHomeScreen` line 274, `CoachHealthScreen` line 138).
   - `PastelMutedText` (`#6E5F86`) on translucent `PastelGlassSurface` over lavender (`#E8D5FA`) hovers near `4.3–4.6:1` depending on scroll position.
   - `CoachSleepAndCheckInScreen` mood selector buttons are `44.dp` (< `48.dp` Material minimum touch target) with `Role.RadioButton` but **no `stateDescription`/`selected` semantics and only emoji text (`😞..😍`)** read verbatim by TalkBack.
   - `PastelCheckCircle` (line 344) is `24.dp` and exposes no `semantics` state; `ReclaimWeightTrendChart` (line 266) announces only `"Weight progress chart"` without latest/delta/target values.
4. **Problem:** Screen-reader users and low-vision users face unlabeled emoji controls, sub-48dp targets, and borderline contrast on status labels.
5. **Consequences:** Accessibility compliance failure (`Play Console` pre-launch accessibility warnings) and degraded usability in bright outdoor lighting.
6. **Recommended Solution:** Darken `PastelSuccessGreen` to `#226F45` (`~5.7:1` on `PastelGlassSurface` and `4.47:1` on bare `#E8D5FA` — use `>= 14sp` bold or `#1F6840` on bare gradient) and `PastelMutedText` to `#584A70` (`>= 4.5:1` on glass), enforce `48.dp` minimum touch targets on mood chips and `MealCircleChip`, add explicit `semantics(mergeDescendants = true)` + `stateDescription`/`contentDescription` on all interactive cards/circles/charts, and replace raw emoji indicators with accessible labels or vector icons where appropriate.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-D01`.

### AUD-D03 — Missing Chart Axes/Target Reference, Undo Affordances, Custom Sleep Picker, and Lock Behavior
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimPastelComponents.kt` (`ReclaimWeightTrendChart`, lines 255–328)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`LiveQuickTile` lines 193–226; `CoachHabitsScreen` water card lines 383–394)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachHealthScreen` `"Save Note"` line 234; `CoachSleepAndCheckInScreen` sleep pills lines 416–422, `"Submit Day & Lock Score"` line 527)
3. **Existing Implementation:**
   - `ReclaimWeightTrendChart` draws a curve and dots with no min/max Y-axis labels, no date labels, and no dashed target-weight line.
   - Quick tiles (`+1k steps`, `+250ml`) and `CoachHabitsScreen` water card (`+250ml` / `+500ml`) provide no decrement/undo button when tapped accidentally.
   - Sleep logging offers only 5 discrete pills (`6h`, `7h`, `7.5h`, `8h`, `8.5h`) — users sleeping `5.5h`, `6.5h`, or `9h` cannot log their true sleep.
   - `"Save Note"` (`CoachHealthScreen`) gives zero visual confirmation/Snackbar, and `"Submit Day & Lock Score"` (`CoachSleepAndCheckInScreen`) does not lock anything (`submittedAt` is purely cosmetic; all tiles remain editable).
4. **Problem:** Minor UX friction points accumulate across daily logging loops and create misleading expectations (`"Lock Score"`).
5. **Consequences:** Accidental over-logging of water/steps forces manual dialog workarounds (and water has no `Set` dialog at all!), and sleep accuracy is artificially quantized.
6. **Recommended Solution:** Upgrade `ReclaimWeightTrendChart` with Y-axis bounds, start/end dates, and dashed goal line; add `-250ml` / `-1k` or Snackbar `Undo` actions; add a stepper/slider for `0.0–14.0h` sleep (`0.5h` increments); add Snackbar feedback for meal notes; and clarify `"Submit Day & Lock Score"` copy or add an explicit lock-with-unlock-confirm state.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** None.

### AUD-D04 — Duplicate UI Component Files, Identical HTML Prototypes, Locked `DAYLIGHT` Theme, and System-Only Typography
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimComponents.kt` (lines 1–154)
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimV1Components.kt` (lines 1–279)
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimPastelComponents.kt` (lines 1–381)
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (line 86: `ReclaimTheme(themeMode = ThemeMode.DAYLIGHT)`)
   - `app/src/main/java/com/steffy/reclaim/ui/theme/Type.kt` (lines 8–71, no custom `FontFamily`)
   - `docs/RECLAIM-v1-Prototype.html` and `docs/vercel-prototype/index.html` (byte-identical 3,226-line HTML files)
3. **Existing Implementation:** Three separate UI kit files coexist in `core/ui/`, `MainActivity` hardcodes `ThemeMode.DAYLIGHT` (making `SageDarkColors` and `ObsidianColors` in `Theme.kt` dead code), `res/font/` does not exist, and two identical 3,226-line HTML v1 prototypes sit in `docs/`.
4. **Problem:** Duplicate component files and stale prototypes confuse contributors about the canonical design system.
5. **Consequences:** Engineers accidentally import legacy `MetricCard`/`EmptyStateCard` or non-pastel `Button` styles into new screens (already visible in `CoachHabitsScreen` line 493 `AlertDialog` using default `Button` instead of `ReclaimGradientButton`).
6. **Recommended Solution:** Consolidate `core/ui/` around `ReclaimPastelComponents` (retiring `ReclaimComponents.kt` and `ReclaimV1Components.kt` alongside v1 screens), archive or deduplicate `docs/vercel-prototype/index.html`, and wire an optional user-selectable Calming Evening Dark Lavender theme mode into `ReclaimTheme`.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** `AUD-D01`, `AUD-J01`.

---

## Team E — Health & Habit Product Specialist Audit

### AUD-E01 — Active Health Coach Flow Lacks Medical vs. General Wellness Disclaimer
1. **Severity:** `Critical`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`GeneratedHealthPlan`, lines 123–144; `buildPlan`, lines 334–416; `generateMentorReply`, lines 461–517)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt` (`BodyAndGoalStep`, lines 330–345; `TargetPreviewStep`, lines 512–623)
   - Contrast: `app/src/main/java/com/steffy/reclaim/domain/PlanEngine.kt` (line 119: `"Planning guide only — not medical or dietary advice."`)
3. **Existing Implementation:** `HealthCoachEngine` computes BMR, TDEE, calorie targets (`1,200`/`1,500 kcal` floors), protein grams, water volume, and pace guardrails (`> 1.0 kg/wk`) and presents them authoritatively in `TargetPreviewStep` and `CoachHealthScreen` with **zero** medical/wellness disclaimer anywhere in the active UI. Only legacy `PlanEngine` (unreachable) contained a disclaimer string.
4. **Problem:** Presenting deterministic calorie deficits and aggressive pace plans (e.g., `25 kg` in `4 months`) without an explicit non-medical wellness boundary creates safety, App Store/Play Store compliance, and user-expectation risks.
5. **Consequences:** Users with underlying metabolic, eating-disorder, pregnancy, or medical conditions may treat app outputs as clinical prescriptions.
6. **Recommended Solution:** Add a non-dismissible, clear general-wellness educational notice in `TargetPreviewStep` (before `"Lock Plan & Start Day 1"`), in the pace guardrail banner, and in `MentorCoachChatScreen` / `CoachHealthScreen` (`"General wellness & habit planning estimate only — not medical, clinical, or dietary advice. Consult a qualified healthcare professional before starting an aggressive weight-loss plan."`).
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** P0 requirement across `SPEC.md` and `01-product-assessment.md`.

### AUD-E02 — Pace Guardrail Thresholds Conflict Between `HealthCoachEngine` (`1.0 kg/wk`) and `PlanEngine` / `RoomHealthCoachRepository` (`0.75 kg/wk`), Plus Unrounded Live BMI
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`buildPlan`, line 364 `requiredPace > 1.0`, line 347 `min(850.0, ...)`, line 360 `round1`)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (line 144: `if (plan.requiredWeeklyPaceKg > 0.75) PlanType.ACCELERATED else PlanType.NORMAL`)
   - `app/src/main/java/com/steffy/reclaim/domain/PlanEngine.kt` (line 27: `MAX_SAFE_LOSS_KG_PER_WEEK = 0.75`)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthOnboardingScreens.kt` (`BodyAndGoalStep`, lines 207–208 unrounded BMI vs. `HealthCoachEngine` `round1` lines 360–361)
3. **Existing Implementation:** `HealthCoachEngine` warns only above `1.0 kg/wk` loss (`0.6 kg/wk` gain), caps daily deficit at `850 kcal` (`~0.77 kg/wk` theoretical fat loss), yet `RoomHealthCoachRepository` classifies `> 0.75 kg/wk` as `ACCELERATED` when syncing `ProfileEntity`. Meanwhile `BodyAndGoalStep` calculates BMI using unrounded inputs whereas `buildPlan` rounds height/weight first.
4. **Problem:** Two conflicting definitions of safe pace exist in the codebase, and `requiredPace > 1.0` allows `0.76–1.0 kg/wk` aggressive deficits with zero coaching warning. Furthermore, if `tdee - cappedDeficit` hits `1500`/`1200` floor, `expectedWeeklyRangeLabel` (`line 387`) uses `actualDailyDiff`, which can still show a conservative range while the user's monthly roadmap still linearly schedules `1.0+ kg/wk`!
5. **Consequences:** Contradictory math between weekly expected pace (`~0.6–0.7 kg/wk` at capped `850 kcal` deficit) and monthly roadmap checkpoints (`1.4 kg/wk` for `25 kg / 4 mo`), setting users up to feel behind even on 100% adherence.
6. **Recommended Solution:** Unify pace guardrails (`0.75 kg/wk` amber caution, `> 1.0 kg/wk` strong recommendation to extend timeline or recognize realistic fat-loss vs. goal horizon), reconcile monthly roadmap milestones with realistic calorie-capped pace (or clearly label `"Goal Target"` vs. `"Estimated Safe Pace"`), and reuse `HealthCoachEngine` helpers for live BMI in `BodyAndGoalStep`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-E01`.

### AUD-E03 — `JointFilter.LOW_IMPACT`, `FoodEnvironment`, and `MealPattern` Labels Are Not Applied in Daily Habit/Meal Screens
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`CoachHabitsScreen`, line 415 `"30m brisk walk or joint-safe session"`, line 423 `listOf(1 to "Breakfast (Clean)", 2 to "Lunch (Clean)", 3 to "Dinner (Light & Clean)")`)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachHealthScreen`, lines 196–215: `mealRows = listOf(1 to "Breakfast", 2 to "Lunch", 3 to "Dinner")`, subtitle `"Clean portion · Zero added sugar"`)
3. **Existing Implementation:** Onboarding collects `JointFilter` (`STANDARD` vs. `LOW_IMPACT`), `FoodEnvironment` (`HOME_COOKED` vs. `OUTSIDE_TIFFIN` vs. `MIXED`), and `MealPattern` (`THREE_CLEAN_MEALS`, `TWO_MEALS_SNACK`, `IF_16_8`). In Phase 2 screens, `CoachHabitsScreen` always displays `"30m brisk walk or joint-safe session"` regardless of `jointFilter`, `CoachHealthScreen` shows `"Clean portion · Zero added sugar"` even if `ZERO_SUGAR` was unchecked, `FoodEnvironment` never adapts meal suggestions, and `TWO_MEALS_SNACK` / `IF_16_8` display `"Breakfast / Lunch / Dinner"`.
4. **Problem:** Personalization choices collected during onboarding fail to tailor the daily experience.
5. **Consequences:** Users with knee/back pain (`LOW_IMPACT`), hostel/tiffin constraints (`OUTSIDE_TIFFIN`), or intermittent fasting (`IF_16_8`) feel the app ignored their inputs.
6. **Recommended Solution:** Drive movement card copy & workout library filtering directly from `profile.jointFilter`, adapt meal slot labels to `profile.mealPattern`, and tailor food swap tips on `Meals` tab to `profile.foodEnvironment` + active `profile.cutouts`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-C02`.

### AUD-E04 — Offline Mentor Coach Loses History on Process Death, Uses Brittle `contains()` Rules, and Misstates Reminder Schedule
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`chatMessages`, line 72)
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`generateMentorReply`, lines 461–517)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`MentorCoachChatScreen`, line 666: `"Wake ${profile.wakeTime} · Bedtime ${profile.sleepTime}"`)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReminderSchedule.kt` (`ReminderConfig`, lines 13–22: `morningHour = 8`, `eveningHour = 21`, `eveningMinute = 30`)
3. **Existing Implementation:** `chatMessages` lives solely in `MutableStateFlow` inside `HealthCoachViewModel` (lost on process death). `generateMentorReply` uses sequential `q.contains(...)` checks (`"plan"`, `"week"`, `"slip"`, `"food"`, `"sleep"`), where `"plan my sleep today"` matches `"plan"` and ignores `"sleep"`. Meanwhile `MentorCoachChatScreen` displays `"Wake ${profile.wakeTime} · Bedtime ${profile.sleepTime}"` right next to the `"Daily Reminders"` switch even though `ReclaimReminderScheduler` fires at fixed `08:00` and `21:30`.
4. **Problem:** Fragile rule matching, ephemeral chat history, and deceptive reminder timing label.
5. **Consequences:** Users miss bedtime reminders when their configured `sleepTime` differs from `21:30`, and lose helpful coaching context across app restarts.
6. **Recommended Solution:** Persist `coach_messages` in Room (`v5`), upgrade `HealthCoachEngine.generateMentorReply` to multi-intent scoring incorporating sleep/mood/streak/workout/food-environment context, and wire `ReclaimReminderScheduler` to actual parsed `wakeTime`/`sleepTime` offsets.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-J02`, `AUD-F03`.

### AUD-E05 — Monthly Roadmap Degrades to Generic Copy After Month 4, and Missing Habit Streak / Comeback Intelligence
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/domain/HealthCoachEngine.kt` (`buildMonthlyRoadmap`, lines 437–450)
   - Contrast: `app/src/main/java/com/steffy/reclaim/domain/InsightsEngine.kt` (`absenceDays`, `recommendedTask`, `headlineReason`)
3. **Existing Implementation:** `buildMonthlyRoadmap` defines 4 specific monthly focuses (`"Reset & Detox"`, `"Momentum Lock"`, `"Plateau Breaker"`, `"Finish Strong"`), then falls back to `"Consistency Month ${idx + 1}"` for Months `5..12`. Also, the active Coach stack does not implement streak tracking, graceful comeback/Zero-Day recovery (present only in legacy `ReclaimRepository`), or sleep-to-mood/craving correlation.
4. **Problem:** 6–12 month plans look repetitive after Month 4, and users returning after a 2–3 day gap get no compassionate comeback reset flow.
5. **Consequences:** Reduced engagement during mid-journey plateaus (Months 3–9) and higher churn after missed weekends.
6. **Recommended Solution:** Expand `buildMonthlyRoadmap` with progressive milestone phases up to 12 months (including maintenance transition on final month) and port non-punitive streak + comeback recovery mechanics into `HealthCoachEngine` / `Home`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** None.

---

## Team F — Database & Data Engineer Audit

### AUD-F01 — Room `v4` Maintains 5 Dead `v3` Tables Populated on Launch and Redundantly Dual-Writes `profile_configuration`
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/database/ReclaimDatabase.kt` (lines 10–34, `MIGRATION_2_3` lines 53–105)
   - `app/src/main/java/com/steffy/reclaim/database/V1Entities.kt` (`GoalEntity`, `TaskEntity`, `XpEventEntity`, `MirrorEntryEntity`, `AppMetaEntity`, lines 8–92)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`saveGeneratedPlan`, lines 131–150; `logWeightKg`, lines 233–235)
3. **Existing Implementation:** `ReclaimDatabase` (`version = 4`) registers 9 entities. On first launch, `ReclaimViewModel` seeds synthetic rows into `goals`, `tasks`, `xp_events`, and `app_meta` that no active screen reads. Furthermore, `RoomHealthCoachRepository` writes duplicate fields (`name`, `age`, `heightCm`, `currentWeightKg`, `goalWeightKg`, `selectedPlan`) into `profile_configuration` on every onboarding save and weight log.
4. **Problem:** Unnecessary SQLite write amplification, wasted disk space, and split source-of-truth risk between `health_coach_profile` and `profile_configuration`.
5. **Consequences:** Slower transactions, potential drift if legacy `ProfileRepository` were ever invoked, and bloated schema complexity.
6. **Recommended Solution:** Stop seeding `goals`/`tasks`/`xp_events`/`app_meta` on Health Coach launches (retire `ReclaimViewModel` init seeding immediately); preserve legacy tables non-destructively during `v4 -> v5` (or export-then-deprecate cleanly without dropping user data until a verified archive step).
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** Coordinated with `AUD-A01` and `AUD-J01`.

### AUD-F02 — Unnormalized `cutoutsCsv` String and Unvalidated `wakeTime`/`sleepTime` Strings in `health_coach_profile`
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/database/HealthCoachEntities.kt` (`HealthCoachProfileEntity`, lines 6–39, specifically `wakeTime` line 24, `sleepTime` line 25, `cutoutsCsv` line 26)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (`cutoutsCsv.split(",")`, lines 277–279)
   - `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/4.json`
3. **Existing Implementation:** `HealthCoachProfileEntity` stores `cutoutsCsv` as comma-joined enum names and `wakeTime`/`sleepTime` as arbitrary `TEXT` strings (`"07:00"`, `"23:00"`), with no Room `@TypeConverter` or `HH:mm` format validation.
4. **Problem:** String-encoded sets cannot be queried or indexed cleanly in SQL, and free-text `wakeTime`/`sleepTime` values can store invalid strings (e.g., `""` or `"9pm"`) that break downstream alarm scheduling.
5. **Consequences:** Fragile parsing when wiring reminders or custom habits, and silent ignoring of malformed cutouts (`mapNotNull { ... firstOrNull ... }`).
6. **Recommended Solution:** Store `wakeMinutesFromMidnight: Int` and `sleepMinutesFromMidnight: Int` (or validated `HH:mm` strings) and normalize user rules/habits into a structured table or typed JSON/bitmask converter in `v5` non-destructive migration.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-C04`, `AUD-E04`.

### AUD-F03 — `DailyHealthLogEntity` Uses Fixed Boolean Columns and Lacks Relational Tables for Workouts, Food Diary, and Daily Plans
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/database/HealthCoachEntities.kt` (`DailyHealthLogEntity`, lines 41–58)
   - `app/src/main/java/com/steffy/reclaim/database/HealthCoachDao.kt` (`observeLogsFrom`, lines 26–27; `loadAllLogs`, lines 29–30)
3. **Existing Implementation:** `daily_health_logs` has 15 flat columns keyed by `epochDay`, including 3 hardcoded booleans (`breakfastDone`, `lunchDone`, `dinnerDone`), 1 boolean (`workoutDone`), and 2 short note strings (`mealNotes`, `nightNote`).
4. **Problem:** Multi-workout logging, per-meal food diary items with calories/protein estimates, time-blocked daily planner items, `HIGH_PROTEIN` cutout status, and persisted coach chat messages cannot fit cleanly into the flat `DailyHealthLogEntity` row without turning it into a bloated anti-pattern.
5. **Consequences:** Future domain expansions require normalized child tables linked by `epochDay` (indexed) rather than endlessly appending columns to `daily_health_logs`.
6. **Recommended Solution:** Keep `daily_health_logs` intact as the fast daily rollup table (adding `highProteinDone`, `isLocked` in `v5`) and add normalized Room entities across `v5`–`v7` (`workout_templates`, `workout_logs`, `food_items`, `meal_entries`, `habit_streaks`, `weekly_reviews`, `coach_messages`, `daily_plan_blocks`) indexed by `epochDay`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-A02`, `AUD-A04`.

### AUD-F04 — Missing JSON Restore/Import Pipeline and Schema Version Mismatch (`schemaVersion: 3` vs. Room `v4`)
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/data/reclaim/ReclaimRepository.kt` (`exportAsJson`, lines 564–647)
   - `app/src/main/java/com/steffy/reclaim/data/coach/HealthCoachRepository.kt` (no `export` or `import` method)
3. **Existing Implementation:** `HealthCoachRepository` has zero backup/restore methods. Only `RoomReclaimRepository` has `exportAsJson()` (`"schemaVersion": 3`), and there is no `importFromJson()` anywhere in the codebase.
4. **Problem:** Backup is one-way (`export` only) and exports the wrong tables (`AUD-A01`). Users migrating to a new offline device have no way to restore a backup file.
5. **Consequences:** Complete inability to recover or transfer offline health history across devices or reinstalls.
6. **Recommended Solution:** Implement transactional `exportBackupJson()` and schema-validated, idempotent `importBackupJson()` in a dedicated `BackupRepository` supporting `v3` and `v4`/`v5` JSON schemas (`health_coach_profile`, `daily_health_logs`, `weight_entries`, and new `v5` tables) using Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`) + `FileProvider`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-A01`, `AUD-H01`.

---

## Team G — QA & Automation Engineer Audit

### AUD-G01 — Room `MigrationTestHelper` Only Covers `1 -> 2`; Migrations `2 -> 3` and `3 -> 4` Lack Schema-JSON Verification
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/androidTest/java/com/steffy/reclaim/database/WeightMigrationTest.kt` (lines 14–56 — only tests `MIGRATION_1_2`)
   - `app/src/test/java/com/steffy/reclaim/database/ReclaimV1MigrationAndRepoTest.kt` (lines 22–82 — hand-written `CREATE TABLE` SQL for `2 -> 3`)
   - `app/src/test/java/com/steffy/reclaim/coach/HealthCoachEngineAndRepoTest.kt` (lines 98–143 — hand-written `CREATE TABLE profile_configuration` only, omitting all `v2`/`v3` tables for `3 -> 4`)
   - `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/1.json` .. `4.json`
3. **Existing Implementation:** `app/build.gradle.kts` (`line 25`) configures `androidTest` assets to include `$projectDir/schemas`, yet `WeightMigrationTest` in `androidTest` stops at version `2`. The Robolectric tests for `2 -> 3` and `3 -> 4` construct partial tables manually and never validate Room's `identityHash` against `3.json` or `4.json`.
4. **Problem:** A column-type, nullability, default-value, or index mismatch in `MIGRATION_2_3` or `MIGRATION_3_4` (or future `MIGRATION_4_5`) would crash on real upgrading user devices (`IllegalStateException: Migration didn't properly handle...`) while passing existing Robolectric tests.
5. **Consequences:** High risk of production crash/data loss on app updates across Room versions.
6. **Recommended Solution:** Add full `MigrationTestHelper` instrumented tests covering `1 -> 2 -> 3 -> 4` (and `4 -> 5`) using `runMigrationsAndValidate(..., true, ...)` against exported schema JSONs, plus a Robolectric/JVM `RoomSchemaTest` if `schemas/` is also mapped into unit-test resources.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** None (critical prerequisite before any `v4 -> v5` migration).

### AUD-G02 — Zero Compose UI Tests, Zero ViewModel Unit Tests (`HealthCoachViewModel`), and Zero `ReminderReceiver` Tests
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - Static inventory (`10` test files / `38` `@Test` methods): `app/src/test/` (`7` files) and `app/src/androidTest/` (`3` files)
   - `app/build.gradle.kts` (lines 54–59 — lacks `androidx.compose.ui:ui-test-junit4`, `androidx.compose.ui:ui-test-manifest`, `kotlinx-coroutines-test`)
   - Untested files: `HealthCoachViewModel.kt`, `HealthOnboardingScreens.kt`, `HealthHomeAndHabitsScreens.kt`, `HealthMetricsSleepCoachScreens.kt`, `ReclaimNavGraph.kt`, `MainActivity.kt`, `ReminderReceiver.kt`, `ReclaimReminderScheduler.kt`
3. **Existing Implementation:** Existing tests cover domain calculators (`HealthCoachEngine`, `PlanEngine`, `InsightsEngine`, `ProfileCalculations`, `WeightCalculations`, `ReminderSchedule`) and Room repositories/DAOs, but **zero** tests exercise `HealthCoachViewModel` state transitions, Compose screen rendering/clicks, `BackHandler`, or `ReminderReceiver` intent handling.
4. **Problem:** UI regressions like `Today's Focus` clicking the wrong action (`AUD-C01`), `IF_16_8` showing `3/2` (`AUD-C02`), `HIGH_PROTEIN` disappearing (`AUD-A02`), or `onExportJson` exporting legacy JSON (`AUD-A01`) went completely undetected by the test suite.
5. **Consequences:** Every UI and ViewModel change requires slow manual QA and risks silent regressions.
6. **Recommended Solution:** Add `kotlinx-coroutines-test` + `HealthCoachViewModelTest` (testing onboarding flow, `openEditProfile`, `askCoach`, `refreshToday`), add `ui-test-junit4` Compose tests (covering all 4 onboarding steps and 5 tabs including `IF_16_8` & `Today's Focus`), and add Robolectric tests for `ReminderReceiver` / `ReclaimReminderScheduler`.
7. **Estimated Effort:** `L (3–5d)`
8. **Dependencies:** Baseline test infrastructure upgrade (`app/build.gradle.kts`).

### AUD-G03 — Missing Engine & Edge-Case Coverage in `HealthCoachEngineAndRepoTest`
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/test/java/com/steffy/reclaim/coach/HealthCoachEngineAndRepoTest.kt` (lines 34–212 — only 4 `@Test` methods)
3. **Existing Implementation:** The 4 tests verify `validateBodyStep` invalid/valid bounds, a single `MALE` 95 -> 70 kg loss scenario, a partial `3 -> 4` SQL test, and a happy-path repository log sequence.
4. **Problem:** `FEMALE` (`1200 kcal` floor), weight-gain surplus (`!isLoss`), `Months 5..12` roadmap rounding, `CutoutRule.HIGH_PROTEIN`, `MealPattern.IF_16_8` (`mealsCompleted`), `generateMentorReply` across both `DIRECT`/`CALM` styles, and `openEditProfile` weight sync have zero unit tests.
5. **Consequences:** Edge-case math and behavioral regressions remain invisible in CI.
6. **Recommended Solution:** Expand `HealthCoachEngineAndRepoTest` with parameterized/matrix unit tests covering female/male calorie floors, gain vs. loss, all 3 `MealPattern`s, all 4 `CutoutRule`s, `1..12` month roadmaps, and all `generateMentorReply` intents.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

---

## Team H — Security & Privacy Engineer Audit

### AUD-H01 — Backup JSON Export Uses `Intent.EXTRA_TEXT` (Binder Limit Risk + Unencrypted Exposure to Any Text-Receiving App)
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onExportJson`, lines 127–137: `putExtra(Intent.EXTRA_TEXT, json)`)
   - `app/src/main/AndroidManifest.xml` (no `FileProvider` configured)
   - `app/src/main/res/` (no `res/xml/` directory)
3. **Existing Implementation:** Tapping `"Export Local Backup JSON"` invokes `Intent(Intent.ACTION_SEND)` with `type = "application/json"` and puts the entire raw JSON string directly into `Intent.EXTRA_TEXT`.
4. **Problem:**
   - Android IPC `Binder` transaction buffer is capped at ~1 MB across the process; as `daily_health_logs`, weight logs, and future food/workout diaries grow over months, `EXTRA_TEXT` will throw `TransactionTooLargeException` and crash `MainActivity`.
   - Sharing sensitive health/body/mood JSON via `EXTRA_TEXT` exposes plaintext health data to clipboards, messaging apps, and note apps rather than writing a `.json` file via `Storage Access Framework` (`ACTION_CREATE_DOCUMENT`) or `FileProvider` (`EXTRA_STREAM`).
5. **Consequences:** Guaranteed export crash at scale and unintended plaintext health data leakage.
6. **Recommended Solution:** Replace `EXTRA_TEXT` with `ActivityResultContracts.CreateDocument("application/json")` (SAF) as primary local file save, or `FileProvider` (`res/xml/file_paths.xml` + `Intent.FLAG_GRANT_READ_URI_PERMISSION`) for explicit file sharing, optionally offering local passphrase-based AES-GCM encrypted `.lifeos` backup export.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Coordinated with `AUD-A01` and `AUD-F04`.

### AUD-H02 — Lock-Screen Notification Privacy Toggle Removed From Active UI; Alarms Armed Before Onboarding Completes
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/notifications/ReclaimReminderScheduler.kt` (`loadConfig` lines 39–45, `loadTone` lines 47–51, `recordAppOpened` lines 73–82)
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onCreate` line 46, `onResume` line 40)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`MentorCoachChatScreen` lines 660–682)
3. **Existing Implementation:** `ReclaimReminderScheduler` supports `hideLockScreenText` (defaulting `true`), `MentorTone`, and `quietHours`, and `MainActivity` invokes `recordAppOpened()` immediately on launch and resume — which schedules 3 `AlarmManager` alarms even before the user finishes onboarding or grants notification context. Meanwhile, `MentorCoachChatScreen` only exposes a single `Daily Reminders` `Switch`, hiding `hideLockScreenText` and quiet hours controls.
4. **Problem:** Users cannot configure lock-screen privacy visibility or quiet hours in the active app, and reminder alarms are armed before onboarding completion.
5. **Consequences:** Unwanted/premature background alarms for users who abandon onboarding, and inability to toggle notification privacy.
6. **Recommended Solution:** Expose a `"Hide sensitive text on lock screen"` toggle and quiet-hours selector in Coach/Settings preferences, gate initial alarm scheduling on `onboardingCompleted == true`, and unify `CoachStyle` with reminder copy.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** `AUD-E04`, `AUD-J02`.

### AUD-H03 — Health/Body/Mood Data Stored Unencrypted in SQLite & `SharedPreferences` With No App-Lock or Wipe-Data Control
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/database/ReclaimDatabase.kt` (lines 142–149)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReclaimReminderScheduler.kt` (`PREFS_NAME = "reclaim_reminders_prefs"`, line 20)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (lines 660–682 — no `"Delete All Local Data"` action)
3. **Existing Implementation:** All health metrics (weight, age, sex, mood scores, night reflections, meal notes) reside in standard unencrypted Room SQLite (`reclaim_database`), and users have no in-app option to erase all local data or gate app entry behind device biometric/PIN lock (`BiometricPrompt`).
4. **Problem:** On shared or unlocked devices, anyone opening the app can read personal weight and reflection notes, and users cannot perform a clean in-app data reset without going to Android OS Settings.
5. **Consequences:** Reduced privacy posture for sensitive lifestyle/health reflections.
6. **Recommended Solution:** Add an offline `"Reset / Delete All Local Data"` confirmation flow (clearing Room tables + `SharedPreferences` + cancelling alarms), and evaluate optional `androidx.biometric:biometric` device-credential app lock in Phase 5/6 (zero network/paid deps).
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** None.

### AUD-H04 — Good Offline-First Baseline (`allowBackup="false"`, Zero `INTERNET`), Missing Explicit Android 12+ `dataExtractionRules`
1. **Severity:** `Low`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/AndroidManifest.xml` (lines 1–32: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `allowBackup="false"`, `ReminderReceiver` `exported="false"`)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReclaimReminderScheduler.kt` (lines 144, 181: `PendingIntent.FLAG_IMMUTABLE`)
3. **Existing Implementation:** Manifest declares zero `INTERNET` or network permissions, sets `android:allowBackup="false"`, marks `ReminderReceiver` `android:exported="false"`, and uses `PendingIntent.FLAG_IMMUTABLE`. However, `targetSdk = 35` ignores `allowBackup="false"` for device-to-device (D2D) transfers unless `android:dataExtractionRules` (API 31+) is explicitly declared.
4. **Problem:** On Android 12+, default D2D transfer rules are implicit when `android:dataExtractionRules` is omitted.
5. **Consequences:** Minor compliance ambiguity for strict local-only privacy guarantees on Android 12–15 (`targetSdk 35`).
6. **Recommended Solution:** Add `res/xml/data_extraction_rules.xml` (`<cloud-backup>` disabled, explicit `<device-transfer>` policy) and `res/xml/backup_rules.xml` referenced from `AndroidManifest.xml`.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

---

## Team I — Performance Engineer Audit

### AUD-I01 — `HealthCoachViewModel.uiState` Recomputes Full `HealthCoachEngine.buildPlan()` on Every Single Log/Chat Emission
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/coach/HealthCoachViewModel.kt` (`uiState` `combine`, lines 94–135, specifically line 115 `profile?.let { HealthCoachEngine.buildPlan(it.toOnboardingInput()) }`)
3. **Existing Implementation:** `uiState` combines 7 upstream flows (`loadedInitial`, `observeProfile()`, `observeTodayLog()`, `observeRecentLogs()`, `observeWeightHistory()`, `onboardingState`, `chatMessages`). Every time the user taps `+250ml` water, `+1k` steps, toggles a meal, types a draft field, or sends a chat message, the `combine` lambda runs on the calling/main dispatcher and recomputes `HealthCoachEngine.buildPlan()` (BMR, TDEE, BMI, `String.format`, and 1–12 `MonthlyMilestone` objects).
4. **Problem:** Unnecessary CPU allocations and object churn on every single interaction, plus running `buildPlan()` on the main collection context instead of `distinctUntilChanged()` on `profile` alone.
5. **Consequences:** UI frame drops / GC pressure during rapid onboarding typing or quick-tile tapping, especially when expanding to food/workout/analytics collections.
6. **Recommended Solution:** Derive `planFlow = repository.observeProfile().distinctUntilChanged().mapLatest { it?.let { p -> HealthCoachEngine.buildPlan(p.toOnboardingInput()) } }.flowOn(Dispatchers.Default)` independently before combining into `uiState`.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** Coordinated with `AUD-B01`.

### AUD-I02 — Unkeyed `LazyColumn` Items, Per-Recomposition Allocations, and `Path()` Allocation Inside `Canvas` Draw Phase
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthHomeAndHabitsScreens.kt` (`CoachHomeScreen` lines 82–293 unkeyed `LazyColumn` items; `timeGreeting` `Calendar.getInstance()` line 569)
   - `app/src/main/java/com/steffy/reclaim/feature/coach/HealthMetricsSleepCoachScreens.kt` (`CoachSleepAndCheckInScreen` line 492 `moodBgs` list literal; `CoachHealthScreen` `weekOnPlate`/`weekSteps` lines 243–244 not wrapped in `remember`)
   - `app/src/main/java/com/steffy/reclaim/core/ui/ReclaimPastelComponents.kt` (`ReclaimWeightTrendChart`, lines 262–327 allocates `points`, `linePath`, `fillPath`, and `Brush.verticalGradient` inside `Canvas` `onDraw`)
3. **Existing Implementation:** `ReclaimWeightTrendChart` allocates `List<Offset>`, two `Path`s, and a `Brush` on every draw pass (`onDraw`). `CoachHomeScreen` recalculates `plateChecks()` `7` times per recomposition (`doneCount`, `totalCount`, `completionFraction` calling `doneCount`+`totalCount`, `completionPercent` calling `completionFraction`, and `nextFocus` each invoke `plateChecks(profile)`).
4. **Problem:** `DailyHealthLog.plateChecks(profile)` creates a new `MutableList` and formats strings `7` times per recomposition of `CoachHomeScreen`, and `Canvas` allocates `Path` objects during draw frames.
5. **Consequences:** Avoidable GC churn on mid-range/low-end `minSdk 24` devices.
6. **Recommended Solution:** Compute `plateChecks` once per `(log, profile)` via `remember(log, profile)`, cache `Path`/`Brush` via `drawWithCache` in `ReclaimWeightTrendChart`, hoist `moodBgs` to `private val`, and assign stable `key`s to `LazyColumn` items.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.

### AUD-I03 — Eager Unused `ReclaimViewModel` Initialization and Synchronous `SharedPreferences` + `AlarmManager` IPC on `onCreate` & `onResume`
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (`onResume` lines 37–41; `onCreate` lines 46, 55–58)
   - `app/src/main/java/com/steffy/reclaim/reclaim/ReclaimViewModel.kt` (`init` lines 70–74)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReclaimReminderScheduler.kt` (`recordAppOpened` lines 73–82; `scheduleAll` lines 84–113)
3. **Existing Implementation:** Every cold start creates `ReclaimViewModel` (which launches a Room write transaction to seed `4` goals, `4` tasks, `5` `xp_events`, and `1` `app_meta` in `ReclaimRepository.kt:126–263`), AND `MainActivity` executes `ReclaimReminderScheduler.recordAppOpened(this)` in **both** `onCreate` and `onResume` (running `SharedPreferences` reads/edits, `NotificationChannel` creation, and 3 `AlarmManager.setAndAllowWhileIdle` Binder calls synchronously on the main thread on every resume).
4. **Problem:** Redundant cold-start SQLite seeding and main-thread Binder IPC (`StrictMode` disk/IPC violation) on every resume.
5. **Consequences:** Slower cold-start time-to-initial-display (TTID) and unnecessary battery/wake-lock overhead.
6. **Recommended Solution:** Remove `ReclaimViewModel` from `MainActivity` once `onExportJson` moves to `HealthCoachRepository`/`BackupRepository`, and dispatch `recordAppOpened()` off the main thread (with once-per-foreground-session throttling instead of double-firing in `onCreate` + `onResume`).
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** `AUD-A01`, `AUD-J01`.

---

## Team J — Technical Lead Audit

### AUD-J01 — Unfinished Product Pivot Left Three Competing Stacks (`HealthCoach`, `Reclaim v1`, `Profile/Weight`) Coupled in Production
1. **Severity:** `Critical`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/MainActivity.kt` (lines 48–58, 127–137)
   - `app/src/main/java/com/steffy/reclaim/ReclaimApplication.kt` (lines 14–31)
   - `app/src/main/java/com/steffy/reclaim/database/ReclaimDatabase.kt` (lines 10–34)
   - `app/src/main/java/com/steffy/reclaim/reclaim/ReclaimViewModel.kt`, `profile/ProfileViewModel.kt`, `weight/WeightTrackingViewModel.kt`
3. **Existing Implementation:** The repository underwent two pivots (Weight/Profile -> RECLAIM 4-Pillar -> LifeOs Health Coach) without consolidating ownership. Legacy `ReclaimViewModel` is still wired into `MainActivity` for JSON export (`AUD-A01`), legacy `ProfileEntity` is still dual-written by `HealthCoachRepository` (`AUD-F01`), `ReclaimReminderScheduler` still uses `MentorTone` (`AUD-H02`), and 20+ unreachable files remain compiled into `:app`.
4. **Problem:** Active and legacy subsystems cross-contaminate runtime behavior and mislead engineers and documentation (`README.md` / `docs/SRS.md` claim full local JSON backup while `MainActivity` calls legacy `exportJson()`).
5. **Consequences:** Critical functional defects (`AUD-A01`), inflated APK size/build times, and high risk of regression during future domain additions.
6. **Recommended Solution:** Execute a clean Phase 0 stabilization & quarantine: sever `MainActivity` from `ReclaimViewModel`, unify backup/reminders/weight-history under the active LifeOs container, and formally deprecate/remove unreachable v1/profile screens after extracting reusable domain logic (comeback/streaks, `WeightValidation`, `WeightTrackingScreen` history UI).
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** Anchor item for Phase 0 (`AUD-A01`, `AUD-B01`, `AUD-F01`).

### AUD-J02 — `AlarmManager` Uses Inexact `setAndAllowWhileIdle`, Ignores User Wake/Sleep Times, and Lacks `WorkManager` Resilience
1. **Severity:** `High`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/src/main/java/com/steffy/reclaim/notifications/ReclaimReminderScheduler.kt` (`setAlarm`, lines 163–171 `setAndAllowWhileIdle`)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReminderSchedule.kt` (`ReminderConfig`, lines 13–22 `morningHour = 8`, `eveningHour = 21`, `eveningMinute = 30`)
   - `app/src/main/java/com/steffy/reclaim/notifications/ReminderReceiver.kt` (lines 8–26)
   - `app/build.gradle.kts` (no `androidx.work:work-runtime-ktx`)
3. **Existing Implementation:** Reminders rely exclusively on `AlarmManager.setAndAllowWhileIdle` triggered at hardcoded `08:00` and `21:30` plus `48h` absence, re-armed inside `ReminderReceiver.onReceive()`.
4. **Problem:** `setAndAllowWhileIdle` does not wake Doze-idled devices reliably on OEMs (Xiaomi/Samsung/OnePlus) and `ReminderReceiver` re-arms without reading user `wakeTime`/`sleepTime` or checking whether today's Night Check-In was already submitted (causing nagging evening reminders even after submission). Furthermore, there is no `WorkManager` periodic integrity worker to re-sync alarms if killed or after time-zone changes (`ACTION_TIMEZONE_CHANGED` is not in `AndroidManifest.xml`).
5. **Consequences:** Missed or badly timed notifications and noisy evening alerts for already-submitted days.
6. **Recommended Solution:** Add `androidx.work:work-runtime-ktx` (offline Jetpack dependency) for resilient daily/periodic scheduling & alarm health-checks alongside `AlarmManager.setWindow`, respect user `wakeTime`/`sleepTime` + `CoachStyle`, suppress evening reminders if today's log is already submitted, and listen for `TIMEZONE_CHANGED` / `TIME_SET` / `MY_PACKAGE_REPLACED`.
7. **Estimated Effort:** `M (1–2d)`
8. **Dependencies:** `AUD-E04`, `AUD-F02`, `AUD-H02`.

### AUD-J03 — Missing Gradle Version Catalog, Release Minification (`R8`), and Static Code-Quality Gates (`ktlint`/`detekt`)
1. **Severity:** `Medium`
2. **Relevant File / Package & Source-Code Evidence:**
   - `app/build.gradle.kts` (lines 1–61 — no `buildTypes { release { ... } }`, inline dependency versions)
   - `gradle/` (only `wrapper/`, no `libs.versions.toml`)
   - `build.gradle.kts` (lines 1–6 — no `detekt` / `ktlint` / `spotless`)
3. **Existing Implementation:** Dependencies are hardcoded as string literals in `app/build.gradle.kts`, there is no `release` buildType enabling `isMinifyEnabled = true` / `isShrinkResources = true` + ProGuard/R8 rules for Room/Compose, and no static lint/formatting checks exist.
4. **Problem:** Unminified release builds would ship ~20+ dead legacy classes (`AUD-J01`) and unoptimized bytecode, while manual dependency strings and unformatted Kotlin code drift across contributors.
5. **Consequences:** Larger APK footprint, inconsistent code style, and risk of R8 stripping reflection-used types if enabled hastily without `proguard-rules.pro`.
6. **Recommended Solution:** Migrate dependency declarations to `gradle/libs.versions.toml`, configure `release` `isMinifyEnabled = true` / `isShrinkResources = true` with tested `proguard-rules.pro`, and add offline-compatible `ktlint`/`detekt` + Android Lint gates in CI/local verification.
7. **Estimated Effort:** `S (0.5d)`
8. **Dependencies:** None.
