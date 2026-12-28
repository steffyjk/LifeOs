# LifeOs (`com.steffy.reclaim`) — Phased Feature Roadmap (Phases 0–6, P0–P3)

**Prepared by:** Team A (Product Manager), Team E (Health & Habit Product Specialist), and Team J (Technical Lead)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`, `applicationId = "com.steffy.reclaim"`, `Room version = 4`)  
**Aligned Specifications:** [`01-product-assessment.md`](01-product-assessment.md), [`02-codebase-audit.md`](02-codebase-audit.md) (`AUD-*`), [`03-target-architecture.md`](03-target-architecture.md), [`04-ui-ux-upgrade.md`](04-ui-ux-upgrade.md), [`07-technical-debt.md`](07-technical-debt.md) (`TD-*`), [`DECISIONS.md`](DECISIONS.md) (`ADR-*`, `PDR-*`)  
**Non-Negotiable Constraints:** Analysis-only deliverable (zero source code modified). **100% offline-first, zero paid third-party APIs, zero cloud services, zero `INTERNET` permission, non-destructive Room continuity (`reclaim_database`), and explicit general-wellness vs. medical-advice boundaries.**

> **Verification & Build Honesty Notice:** Runtime Gradle execution in this sandbox is **blocked by environment filesystem/native-library restrictions** (`Access is denied` on `gradle-8.9-bin.zip.lck` and `Failed to load native library 'native-platform.dll'`). Pre-existing XML reports in `app/build/test-results/testDebugUnitTest/*.xml` (timestamped `2026-12-28T09:58:49Z..52Z`, prior to `8a14386`) record `28` unit/Robolectric tests across `7` suites (`0` failures), and static source inspection confirms `10` test files (`38` `@Test` methods). All test requirements below define concrete targets to execute in local Android Studio / CI, with zero fabricated runs.

---

## 1. Roadmap Overview & Strategic Prioritization (`P0–P3`)

Guided by `PDR-002` and the 8-criteria evaluation in `01-product-assessment.md §3.4`, the roadmap sequences **core reliability and trust repairs (`P0`)** before **high-value health domain expansions (`P1` Workouts & Food Diary)**, **retention/analytics/coaching intelligence (`P1–P2`)**, and **calm daily time-blocking (`P3`)**:

| Phase | Priority | Theme & Key Deliverables | Target Room Version | Key `AUD-*` / `TD-*` Resolved | Est. Effort |
|---|---|---|---|---|---|
| **Phase 0** | **P0 (Weight-Loss Core)** | Immediate Trust, Weight-Loss Loop Bug Fixes, Safe Backup Export & Wellness Disclaimers | `v4` (no schema bump) | `AUD-A01..A03`, `AUD-C01..C04`, `AUD-D03`, `AUD-E01..E02`, `AUD-E04`, `AUD-F04`, `AUD-H01..H02`, `AUD-J01..J02`; `TD-01..02`, `TD-05..09`, `TD-12..17` | `8–10d` |
| **Phase 1** | **P0 / P1 (Foundation)** | Architecture Foundation (`AppContainer`, Typed Nav), Design System (`LocalReclaimTokens`, A11y, `strings.xml`), `MigrationTestHelper` & UI Test Net, Legacy Cleanup | `v4` (`1->2->3->4` verified; `v5` prep) | `AUD-B01..B04`, `AUD-C05`, `AUD-D01..D04`, `AUD-G01..G03`, `AUD-H04`, `AUD-I01..I03`, `AUD-J03`; `TD-01..05`, `TD-10..13`, `TD-16`, `TD-18..23` | `12–15d` |
| **Phase 2** | **P1 (Weight-Loss Core)** | Joint-Safe Fat-Loss Workout Planning & Exercise Library + `v5` Schema Rollout | **`v5`** (`MIGRATION_4_5`) | `AUD-A02` (DB col), `AUD-A04`, `AUD-E03`, `AUD-F02`, `AUD-F03`; `TD-07`, `TD-08`, `TD-23` | `7–9d` |
| **Phase 3** | **P1 (Weight-Loss Core)** | Meal & Food Diary + Local Indian/Global Calorie & Protein Estimator | **`v6`** (`MIGRATION_5_6`) | `AUD-A04`, `AUD-E03`, `AUD-F03`; `TD-08`, `TD-23` | `9–12d` |
| **Phase 4** | **P1 / P2 (Weight-Loss Core)** | Weight-Loss Habit Intelligence, `6/7` Resilient Streaks, Comeback Engine, Adaptive Weight Recalibration & SAF/Encrypted Restore | **`v7`** (`MIGRATION_6_7` Step A) | `AUD-C03`, `AUD-E05`, `AUD-F04`, `AUD-H01`, `AUD-H03`; `TD-06`, `TD-09`, `TD-14`, `TD-15`, `TD-16` | `7–9d` |
| **Phase 5** | **P2 (Weight-Loss Intel)** | 7-Day Moving Avg Weight Analytics, Correlations, Persisted Multi-Intent Weight-Loss Mentor Coach & Evening Lavender Mode | **`v7`** (incl. `coach_messages`) | `AUD-A04`, `AUD-D01`, `AUD-D04`, `AUD-E04`; `TD-14`, `TD-22`, `TD-23` | `8–10d` |
| **Phase 6** | **P3 (Deferred / Optional)** | **Deferred Post-Weight-Loss:** Calm Daily Time-Block Planner & Optional Biometric Lock; **R8 Release Hardening** runs right after Phase 5 for Weight-Loss release | **`v7`** (incl. `daily_plan_blocks`) | `AUD-A04`, `AUD-H03`, `AUD-J03`; `TD-16`, `TD-19`, `TD-21` | `7–9d` (`2–3d` R8 only) |

*(Note on `v7` rollout per `ADR-006`: Phases 4–6 target the unified `v7` relational tables `habit_streaks`, `weekly_reviews`, `coach_messages`, and `daily_plan_blocks`. If Phases 4, 5, and 6 ship in separate Play Store releases, each release bumps Room sequentially `v7 -> v8 -> v9` with dedicated `MigrationTestHelper`-verified scripts; see `06-implementation-plan.md §3`.)*

---

## 2. Phase-by-Phase & Feature-Level Roadmap

---

### Phase 0 — Immediate Trust, Bug Fixes & Safety Baseline (`P0`)

#### Phase Summary (`P0`)
1. **Objectives:** Eliminate critical silent data-loss risks (`onExportJson` legacy decoy export, `seedStarterWorkspace` cold-start pollution), fix all user-facing daily tracking bugs (`Today's Focus`, `IF_16_8` `3/2`, `HIGH_PROTEIN` cutout, `Edit Profile` weight overwrite, `Set` steps silent drop), surface orphaned weight history, wire reminders honestly to `wakeTime`/`sleepTime` and `CoachStyle`, and add explicit general-wellness disclaimers.
2. **Priority:** `P0` (Critical Release Blocker — must ship before any new domain expansion).
3. **Features & User Value:**
   - **F0.1 — Real `v4` Local JSON Backup Export via SAF/`FileProvider` & Stop Legacy Seeding:** Users exporting a backup receive their actual `health_coach_profile`, `daily_health_logs`, and `weight_entries` in a `.json` file without `TransactionTooLargeException` or synthetic v1 starter clutter.
   - **F0.2 — Daily Loop Accuracy (`Today's Focus`, `IF_16_8`, `HIGH_PROTEIN`, Water/Step Undo, Input Validation):** Every tap on `Home` and `Habits` updates the exact habit shown, respects `MealPattern` bounds, tracks `High-Protein Focus`, prevents accidental tap-overcount, and validates numbers inline.
   - **F0.3 — Profile Edit Weight Sync, Unified Guardrails & Weight History Reachability:** Editing `currentWeightKg` persists properly, BMI/pace math is consistent (`0.75/1.0 kg/wk`, `round1`), and users can view/correct past weight entries.
   - **F0.4 — Wellness vs. Medical Disclaimer & Honest Wake/Sleep Reminder Wiring:** Clear educational disclaimers protect users; reminders respect `onboardingCompleted`, user `wakeTime`/`sleepTime`, `CoachStyle`, and lock-screen privacy.
4. **Concrete Tasks:**
   - **F0.1 Tasks (`AUD-A01`, `AUD-F04`, `AUD-H01`, `AUD-J01`, `AUD-I03`, `TD-02`, `TD-06`, `TD-15`):**
     - Remove `ReclaimViewModel` instantiation and `repository.ensureInitialized() -> seedStarterWorkspace()` from `MainActivity.onCreate()` (`MainActivity.kt:55-58`).
     - Implement `HealthCoachBackupSerializer` / `LocalBackupRepository` exporting `"schemaVersion": 4` (`health_coach_profile`, `daily_health_logs`, `weight_entries`, `profile_configuration`, plus read-only non-empty legacy v3 rows).
     - Replace `Intent.EXTRA_TEXT` (`MainActivity.kt:127-137`) with `ActivityResultContracts.CreateDocument("application/json")` (SAF) and `FileProvider` (`res/xml/file_paths.xml` + `EXTRA_STREAM` + `FLAG_GRANT_READ_URI_PERMISSION`).
   - **F0.2 Tasks (`AUD-A02`, `AUD-C01`, `AUD-C02`, `AUD-C04`, `AUD-D03`, `TD-08`, `TD-12`, `TD-13`):**
     - Refactor `DailyHealthLog.plateChecks()` (`HealthCoachEngine.kt:250-268`) to return `List<PlateCheckItem(id, label, completed, action)>` and dispatch the exact matching action when tapping `Today's Focus` (`HealthHomeAndHabitsScreens.kt:233-235`).
     - Bound `nextMealSlot` (`HealthHomeAndHabitsScreens.kt:88-92`) strictly to `1..profile.mealPattern.mealCount`; render pattern-aware labels (`Meal 1 (12 PM)` / `Meal 2 (8 PM)` for `IF_16_8`; `Meal 1` / `Meal 2` / `Evening Snack` for `TWO_MEALS_SNACK`) and open a detail/uncheck prompt when all slots are complete instead of overflowing to `3/2`.
     - Remove `filter { it != CutoutRule.HIGH_PROTEIN }` (`HealthHomeAndHabitsScreens.kt:442`), include `HIGH_PROTEIN` in `plateChecks()`, and persist its daily state in `PreferencesStore` keyed by `epochDay` as a zero-migration `v4` bridge until `MIGRATION_4_5` moves it into `daily_health_logs.highProteinDone`.
     - Add inline error validation (`0..50_000`) to `CoachHabitsScreen` `Set` steps dialog (`478-502`), reuse `WeightValidation.parseKilograms` in `CoachHealthScreen` weight dialog (`276-311`), add `-250ml` / Snackbar `"Undo"` for water/steps (`AUD-D03`), and add `0/240` (`mealNotes`) and `0/280` (`nightNote`) character counters + post-commit `"Saved"` Snackbars (`MainActivity.kt:154-165`).
   - **F0.3 Tasks (`AUD-A03`, `AUD-C03`, `AUD-E02`, `TD-01`, `TD-05`, `TD-09`):**
     - Fix `RoomHealthCoachRepository.saveGeneratedPlan()` (`HealthCoachRepository.kt:83-84`) so user-edited `input.currentWeightKg` updates today's `weight_entries` row and persists cleanly instead of being overwritten by `weightDao.loadLatest()`.
     - Unify BMI calculation (`HealthCoachEngine.computeLiveMetrics()` using `round1`) in `BodyAndGoalStep` (`HealthOnboardingScreens.kt:207-208`) and unify pace guardrails (`> 0.75 kg/wk` amber caution, `> 1.0 kg/wk` strong timeline extension banner) across `HealthCoachEngine` and `RoomHealthCoachRepository` (`PDR-001`).
     - Expose `"Weight History (N entries)"` modal sheet / route from `CoachHealthScreen -> Overview` surfacing chronological entries, deltas, and past-entry edit/delete (reusing `WeightTrackingScreen.kt` / `RoomProfileRepository.updateWeightEntry` logic).
   - **F0.4 Tasks (`AUD-E01`, `AUD-E04`, `AUD-H02`, `AUD-J02`, `AUD-A04` alignment, `TD-14`, `TD-16`, `TD-17`):**
     - Add `WellnessDisclaimerBanner` copy to `WelcomeStep`, `TargetPreviewStep` (above `"Lock Plan & Start Day 1"`), pace guardrail banners, `CoachHealthScreen`, and `MentorCoachChatScreen` (`PDR-001`).
     - Add strict `HH:mm` parser + Material 3 `TimePickerDialog` for `wakeTime`/`sleepTime` (`HealthOnboardingScreens.kt:456-469`).
     - Wire `ReclaimReminderScheduler` + `ReminderSchedule` to `wakeTime + 30m` / `sleepTime - 60m`, `CoachStyle` (`DIRECT`/`CALM`) replacing legacy `MentorTone`, gate scheduling on `profile?.onboardingCompleted == true`, suppress evening alarm if `log?.submittedAt != null`, offload `recordAppOpened()` off main thread, and expose `"Hide sensitive text on lock screen"` in `Coach` preferences (`MentorCoachChatScreen.kt:660-682`).
5. **Affected Files / Packages:**
   - Existing: `MainActivity.kt`, `AndroidManifest.xml`, `domain/HealthCoachEngine.kt`, `data/coach/HealthCoachRepository.kt`, `coach/HealthCoachViewModel.kt`, `feature/coach/HealthOnboardingScreens.kt`, `feature/coach/HealthHomeAndHabitsScreens.kt`, `feature/coach/HealthMetricsSleepCoachScreens.kt`, `notifications/ReclaimReminderScheduler.kt`, `notifications/ReminderSchedule.kt`, `notifications/ReminderReceiver.kt`, `weight/WeightModels.kt`, `feature/progress/WeightTrackingScreen.kt`, `navigation/ReclaimNavGraph.kt`.
   - New (Phase 0): `res/xml/file_paths.xml`, `data/coach/BackupSerializer.kt` (precursor to `core/data/BackupRepository.kt`), `core/ui/WellnessDisclaimerBanner.kt`.
6. **Dependencies:** Baseline commit `8a14386`; `ADR-001`, `ADR-008` (SAF/`FileProvider`), `PDR-001`; zero schema bump (`Room v4`), zero paid APIs.
7. **Risks & Mitigations:**
   - *Risk:* Legacy `ReclaimViewModel` removal could break existing unit tests referencing `ReclaimRepository`. *Mitigation:* Keep `ReclaimRepository` intact for `ReclaimV1MigrationAndRepoTest` during Phase 0 until Phase 1 retires v1 files cleanly; only sever `MainActivity` from `ReclaimViewModel`.
   - *Risk:* Existing user profiles may have malformed `wakeTime`/`sleepTime` strings (`AUD-C04`). *Mitigation:* Safe `HH:mm` parser falls back to `07:00` / `23:00` cleanly without throwing.
8. **Acceptance Criteria:**
   - Tapping `"Export Local Backup JSON"` opens SAF save / `FileProvider` share producing a valid `schemaVersion: 4` `.json` containing `healthCoachProfile`, `dailyHealthLogs`, and `weightEntries`; cold-starting a fresh install inserts `0` rows into `goals`, `tasks`, `xp_events`, `app_meta`.
   - Tapping `Today's Focus` executes the exact displayed item's action (water/steps/meal/workout/sleep).
   - `IF_16_8` never exceeds `2/2` on Home or Habits; `HIGH_PROTEIN` appears in Habits and counts in `plateChecks()`.
   - Editing `currentWeightKg` in `Edit Profile & Goal` persists after save; past weight entries can be viewed and edited from `Health -> Overview`.
   - Non-medical wellness disclaimers are visible in Onboarding Step 1/4, Health, and Coach; reminders never schedule before `onboardingCompleted == true` and fire relative to parsed `wakeTime`/`sleepTime` using `CoachStyle`.
9. **Test Requirements:**
   - *Unit:* Expand `HealthCoachEngineAndRepoTest` & `ReminderScheduleTest` to test `PlateCheckItem` dispatch, `IF_16_8` / `TWO_MEALS_SNACK` slot caps, `HIGH_PROTEIN` scoring, unified `0.75/1.0` pace + `1200/1500` floors, `saveGeneratedPlan` weight edit persistence, `v4` JSON export round-trip, and `CoachStyle` + `wakeTime`/`sleepTime` alarm calculation.
   - *Robolectric:* Verify `ReminderReceiver` (`submittedAt != null` suppression, `hideLockScreenText`), and `MainActivity` cold-start leaves `goals`/`tasks` empty.
   - *Compose UI / Manual QA:* Verify inline error messages on `Set` steps & weight dialogs, `+250ml` / `+1k` Undo Snackbars, and SAF export flow on physical/emulator device.
10. **Estimated Effort:** `8–10 engineer-days` (`M–L`).

---

### Phase 1 — Architecture Foundation, Design System & Test Safety Net (`P0/P1`)

#### Phase Summary (`P1`)
1. **Objectives:** Eliminate structural scaling blockers (`28-parameter` `ReclaimNavGraph` (`ReclaimNavGraph.kt:42–69`, with `MainActivity.kt:99–167` passing `27` arguments), manual `Application` wiring, 7-flow `combine` plan recomputation, missing `MigrationTestHelper` `2->3->4`, zero Compose UI tests, hardcoded colors/strings, WCAG AA & TalkBack gaps, and 20+ dead legacy v1 files) so Phases 2–6 can land cleanly and safely.
2. **Priority:** `P0/P1` (Mandatory architectural & quality foundation before `v5+` domain expansions).
3. **Features & User Value:**
   - **F1.1 — Offline `AppContainer` DI, Typed Navigation & Feature-Scoped ViewModels:** Faster, smoother UI responsiveness (`planFlow` memoized on `DefaultDispatcher`), automatic midnight date rollover (`EpochDayTicker`), real post-commit error/Snackbar feedback (`Channel<UiEvent>`), and standard Android back-stack navigation across nested detail screens.
   - **F1.2 — Calming Design System (`LocalReclaimTokens`), Accessibility & `strings.xml`:** WCAG AA compliant Daylight Lavender-Pink contrast (`>= 4.5:1`), `48.dp` touch targets, full TalkBack semantics, tabular numerals (`tnum`), `ReclaimWeightTrendChart` with Y-axis/dates/target line, custom `0.0–14.0h` sleep stepper, and genuine Day Lock/Unlock state.
   - **F1.3 — `WorkManager` Reminder Resilience & Privacy Controls:** `ReminderSyncWorker` prevents OEM alarm drops; `data_extraction_rules.xml` enforces local-only D2D privacy; Quiet Hours & `hideLockScreenText` exposed cleanly.
   - **F1.4 — Quality, Migration & Test Safety Net + Legacy Retirement:** `gradle/libs.versions.toml`, `ktlint`/`detekt`, full chained `MigrationTestHelper` (`1->2->3->4`), `HealthCoachViewModelTest`, Compose UI test harness, and removal of dead v1/profile screens after extracting reusable logic.
4. **Concrete Tasks:**
   - **F1.1 Tasks (`AUD-B01..B04`, `AUD-C05`, `AUD-I01`, `AUD-I03`, `TD-10..13`, `TD-18`, `ADR-002..004`, `ADR-009`):**
     - Add `androidx.navigation:navigation-compose`, `kotlinx-serialization-json` (plus serialization plugin), `androidx.work:work-runtime-ktx`, `kotlinx-coroutines-test`, `app.cash.turbine:turbine`, and `androidx.compose.ui:ui-test-junit4` via `gradle/libs.versions.toml`.
     - Create `core/di/AppContainer.kt`, `core/di/DispatcherProvider.kt`, `core/common/AppResult.kt`, `core/common/EpochDayTicker.kt`, and `navigation/Route.kt` (`@Serializable` tabs + nested routes).
     - Split `HealthCoachViewModel` into focused feature ViewModels (`OnboardingViewModel`, `HomeViewModel`, `HabitsViewModel`, `HealthViewModel`, `CoachViewModel`, `SleepViewModel`) with `SavedStateHandle`, `Channel<UiEvent>`, `safeSuspendCall`, and memoized `planFlow` (`distinctUntilChanged().mapLatest().flowOn(Default)`).
     - Reorganize `:app` into `core/*` + `feature/*` packages (`03-target-architecture.md §3.2`).
   - **F1.2 Tasks (`AUD-D01..D04`, `AUD-I02`, `TD-03`, `TD-18`, `TD-22`, `TD-23`, `PDR-003`):**
     - Implement `ReclaimDesignTokens` + `LocalReclaimTokens` in `core/designsystem/theme/` calibrating `statusSuccessInk = #226F45`, `textSecondary = #584A70`, `statusRoseInk = #9E4257`, `brandPrimary = #6B3CE0`, `statusErrorInk = #B32645`, plus `Evening Dark Lavender` token definition ready for Phase 5 toggle.
     - Externalize 100% of active UI strings to `app/src/main/res/values/strings.xml` (`<plurals>` for `"item(s)"`), add `tnum` numeric styles (`Type.kt`), and optionally bundle open-source SIL OFL `Plus Jakarta Sans` / `Nunito` in `res/font/`.
     - Enforce `48.dp` min touch targets on mood buttons & `ReclaimPillChip`, `semantics(mergeDescendants = true)` + `stateDescription` on `PastelCheckCircle` / `MealCircleChip` / sleep bars / `ReclaimWeightTrendChart`, font-scale `2.0x` layout safety, and reduced-motion `snap()` checks (`04-ui-ux-upgrade.md §2.4`).
     - Upgrade `ReclaimWeightTrendChart` with `Modifier.drawWithCache`, min/max Y-axis labels, start/end dates, dashed target line, and tap-to-inspect; key all `LazyColumn` items; add custom `0.5h` sleep stepper/slider and real `"Day Submitted & Locked ✓"` + `"Unlock to Edit"` UX (`isLocked` backed in `v5`).
   - **F1.3 Tasks (`AUD-H04`, `AUD-J02`, `TD-14`, `TD-16`, `ADR-007`):**
     - Implement `ReminderSyncWorker` (`WorkManager` 24h periodic alarm health-check), migrate `AlarmManager` to `setWindow` (15m window), add `TIMEZONE_CHANGED` / `TIME_SET` / `MY_PACKAGE_REPLACED` receiver actions with `goAsync()`.
     - Add `res/xml/data_extraction_rules.xml` and `res/xml/backup_rules.xml` in `AndroidManifest.xml`.
   - **F1.4 Tasks (`AUD-G01..G03`, `AUD-J01`, `AUD-J03`, `TD-01..05`, `TD-19..21`, `ADR-006`):**
     - Retire unreachable `feature/v1/*`, `reclaim/ReclaimViewModel`, `profile/ProfileViewModel`, `weight/WeightTrackingViewModel`, `ProfileGoalsScreen`, `WeightTrackingScreen` (after moving weight history UI to `feature/health/WeightHistoryScreen`), `ReclaimComponents.kt`, `ReclaimV1Components.kt`, `PlanEngine`, and duplicate `docs/vercel-prototype/index.html` (`TD-01..05`). Keep `LegacyEntities.kt` + `LegacyReadDao` schema-only (zero `DROP TABLE`, zero cold-start seeding).
     - Stop dual-writes to `profile_configuration` (`AUD-F01`, `TD-07`).
     - Add `ktlint` / `detekt` configs, Android Lint `HardcodedText` / `NewApi` checks, `ReclaimMigrationTest` (`MigrationTestHelper` validating `1->2->3->4` against `1..4.json` + preparing `4->5`), `HomeViewModelTest` / `HabitsViewModelTest`, and Compose UI tests (`ui-test-junit4`) for Onboarding Steps 1–4 and all 5 primary tabs.
5. **Affected Files / Packages:**
   - Existing: `gradle/libs.versions.toml` (new), `build.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml`, `ReclaimApplication.kt`, `MainActivity.kt`, `res/values/strings.xml`, `ui/theme/*`, `core/ui/*` -> `core/designsystem/*`, `navigation/*`, `database/*` -> `core/database/*`, `notifications/*` -> `core/notifications/*`, `feature/coach/*` -> `feature/onboarding|home|habits|health|coach|sleep/*`, plus retirement of `feature/v1/*`, `reclaim/*`, `profile/*`, `weight/*`, `feature/progress/*`, `feature/settings/*`.
   - New: `core/di/AppContainer.kt`, `core/di/DispatcherProvider.kt`, `core/common/AppResult.kt`, `core/common/EpochDayTicker.kt`, `core/notifications/ReminderSyncWorker.kt`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `app/src/androidTest/.../database/ReclaimMigrationTest.kt`, `app/src/androidTest/.../ui/CoreFlowsUiTest.kt`, `app/src/test/.../feature/*ViewModelTest.kt`.
6. **Dependencies:** Phase 0 completed; `ADR-001..004`, `ADR-006`, `ADR-007`, `ADR-009`, `PDR-003`. Zero paid dependencies.
7. **Risks & Mitigations:**
   - *Risk:* Splitting `HealthCoachViewModel` and retiring v1 files could break existing `ReclaimV1EngineTest` / `ProfileModelsTest` / `WeightModelsTest`. *Mitigation:* Port pure-domain tests (`InsightsEngine` capacity/comeback math, `WeightValidation`) to the active domain engines before deleting retired files so test coverage only increases.
   - *Risk:* Moving packages breaks `ReclaimDatabase` schema path (`app/schemas/com.steffy.reclaim.database.ReclaimDatabase/`). *Mitigation:* **Keep `ReclaimDatabase` in package `com.steffy.reclaim.database`** (or preserve exact `schemaLocation` mapping) so `1.json..4.json` continuity is untouched!
8. **Acceptance Criteria:**
   - `MainActivity.kt` reduced to thin host (<80 lines), zero 28-parameter prop drilling, and system Back pops nested routes cleanly (`WeightHistory`, `Onboarding(isEditMode=true)`).
   - Zero raw `Color(0x...)` or hardcoded user-facing English strings in `feature/*` composables (`ktlint`/`detekt` + Android Lint pass).
   - All modified text/surface tokens pass WCAG AA (`>= 4.5:1`), all touch targets `>= 48.dp`, and TalkBack traversal announces merged check/mood/chart descriptions.
   - `MigrationTestHelper` validates `1 -> 2 -> 3 -> 4` with `validateDroppedTables = true` and zero data loss.
9. **Test Requirements:**
   - *Unit:* ViewModel tests (using `TestDispatcherProvider` + `Turbine`) for Onboarding, Home, Habits, Health, Sleep, Coach; `EpochDayTicker` midnight rollover test; `AppResult` error-channel tests.
   - *Robolectric:* `ReminderSyncWorker` (`work-testing`), `ReminderReceiver` (`TIMEZONE_CHANGED`, `BOOT_COMPLETED`, `submittedAt` suppression).
   - *Instrumented (`MigrationTestHelper`):* Chained `1->2->3->4` test validating schema JSONs + legacy data survival.
   - *Compose UI (`ui-test-junit4`):* Onboarding 4-step wizard, `IF_16_8` 2-meal cap, `Today's Focus` action match, `WeightHistory` past-entry edit, `AlertDialog` validation errors, and `BackHandler` tab return.
10. **Estimated Effort:** `12–15 engineer-days` (`XL`).

---

### Phase 2 — Workout Planning & Joint-Safe Exercise Library (`P1`)

#### Phase Summary (`P2`)
1. **Objectives:** Fulfill the neglected `JointFilter` (`STANDARD` vs. `LOW_IMPACT`) and binary `workoutDone` promise by delivering an offline, joint-safe Exercise Library, progressive movement selector, and guided session timer synced directly to `DailyHealthLog.workoutDone`, backed by non-destructive Room **`v5`** (`MIGRATION_4_5`).
2. **Priority:** `P1` (`5/5` User Value & `5/5` Product Relevance in `01-product-assessment.md §3.4`).
3. **Features & User Value:**
   - **F2.1 — Room `v5` Non-Destructive Schema & Bundled Offline Exercise Catalog:** Migrates `v4 -> v5` cleanly (`highProteinDone`, `isLocked`, `wakeMinutes`, `sleepMinutes`, `workout_templates`, `workout_logs`) and seeds ~45–55 curated bodyweight/walking/mobility/strength routines from `assets/catalogs/workouts_v1.json`.
   - **F2.2 — Joint-Safe Workout Library (`WorkoutLibraryScreen`):** Filters automatically by `profile.jointFilter` (`Knee / Back Safe` vs. `Standard`), `CoachActivityLevel`, duration (`10 / 20 / 30 / 45 min`), and focus (`Walk | Mobility | Strength`), with `[Swap Exercise]` alternatives and mandatory warm-up + stop-on-pain wellness guardrails (`PDR-001`).
   - **F2.3 — Guided Session Timer & `workoutDone` Sync (`WorkoutSessionScreen`):** Calm circular countdown orb (`tnum`), `SavedStateHandle`/DB timer persistence across process death, `[Pause]` / `[Skip]` / `[Complete]`, and automatic `workout_logs` + `daily_health_logs.workoutDone = true` transaction.
4. **Concrete Tasks:**
   - **Schema & Data (`AUD-A02`, `AUD-D03`, `AUD-F02`, `AUD-F03`, `TD-07`, `TD-08`, `ADR-006`):**
     - Implement `MIGRATION_4_5` (`ReclaimDatabase` `version = 5`, export `5.json`):
       - `ALTER TABLE daily_health_logs ADD COLUMN highProteinDone INTEGER NOT NULL DEFAULT 0` (migrating Phase 0 `PreferencesStore` `highProteinDone` flags cleanly on first run).
       - `ALTER TABLE daily_health_logs ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0`.
       - `ALTER TABLE health_coach_profile ADD COLUMN wakeMinutes INTEGER NOT NULL DEFAULT 420` and `ADD COLUMN sleepMinutes INTEGER NOT NULL DEFAULT 1380` (with safe `HH:mm` cursor backfill inside `migrate()`).
       - `CREATE TABLE workout_templates` and `CREATE TABLE workout_logs` (indexed on `epochDay`).
     - Author `app/src/main/assets/catalogs/workouts_v1.json` (~50 routines with explicit knee-safe / back-safe / seated / standing tags, warm-up steps, and swap pairs) + `LocalWorkoutCatalogSeeder` (`OnConflictStrategy.IGNORE` so custom user routines survive updates).
   - **Domain & UI (`AUD-A04`, `AUD-E01`, `AUD-E03`, `ADR-005`, `PDR-001`, `04-ui-ux-upgrade.md §3.3.1`):**
     - Implement `WorkoutEngine` (template recommendation based on `jointFilter`, `activityLevel`, and recent logged soreness/sessions; countdown state machine; swap logic) and `WorkoutRepository`.
     - Build `WorkoutLibraryScreen`, `WorkoutSessionScreen` (hiding bottom nav bar during active timer, respecting reduced-motion settings, `FOCUSED` mascot header), and `Home` `"Today's Movement"` + `Habits` `[Browse Routines]` links (`AUD-E03`).
     - Display non-PT movement disclaimer & stop-on-pain banner (`PDR-001`).
5. **Affected Files / Packages:**
   - Existing: `database/ReclaimDatabase.kt` (`v5`), `database/HealthCoachEntities.kt`, `core/data/HealthCoachRepository.kt`, `core/di/AppContainer.kt`, `navigation/Route.kt`, `navigation/ReclaimNavHost.kt`, `feature/home/*`, `feature/habits/*`.
   - New: `app/schemas/.../5.json`, `app/src/main/assets/catalogs/workouts_v1.json`, `core/database/entity/WorkoutEntities.kt`, `core/database/dao/WorkoutDao.kt`, `core/domain/WorkoutEngine.kt`, `core/data/WorkoutRepository.kt`, `core/data/catalog/LocalWorkoutCatalogSeeder.kt`, `feature/workouts/WorkoutLibraryScreen.kt`, `feature/workouts/WorkoutSessionScreen.kt`, `feature/workouts/WorkoutViewModel.kt`.
6. **Dependencies:** Phase 1 (`AppContainer`, `Route`, `LocalReclaimTokens`, `MigrationTestHelper` harness); `ADR-005`, `ADR-006`, `PDR-001`. Zero paid APIs or video CDNs.
7. **Risks & Mitigations:**
   - *Risk:* Workout timer loses elapsed progress if OS kills backgrounded app. *Mitigation:* Persist `startedAtElapsedRealtime` / `remainingSeconds` in `SavedStateHandle` + draft state so resuming restores exact countdown.
   - *Risk:* Users mistake `"Knee / Back Safe"` for physical therapy. *Mitigation:* Non-dismissible pre-session banner explicitly states *"General low-impact movement guide — not physical therapy; stop immediately on sharp pain or dizziness."*
8. **Acceptance Criteria:**
   - `MIGRATION_4_5` migrates real `v4` data (`health_coach_profile`, `daily_health_logs`, `weight_entries`) to `v5` with zero data loss and populates `wakeMinutes`/`sleepMinutes` & `highProteinDone`.
   - Users with `JointFilter.LOW_IMPACT` default to knee/back-safe routines in `WorkoutLibraryScreen` and see tailored movement copy on `Habits`.
   - Completing a session writes a `workout_logs` row and atomically marks `daily_health_logs.workoutDone = true` on `Home` & `Habits`.
9. **Test Requirements:**
   - *Unit:* `WorkoutEngineTest` (filtering by `JointFilter` & `CoachActivityLevel`, swap alternatives, timer state transitions) and `WorkoutViewModelTest`.
   - *Robolectric:* `LocalWorkoutCatalogSeederTest` (verifying JSON catalog integrity, idempotent re-seeding, custom template preservation).
   - *Instrumented (`MigrationTestHelper`):* Chained `1 -> 2 -> 3 -> 4 -> 5` validation against `5.json`.
   - *Compose UI:* Filter selection, exercise swap, and completing a workout session updating `Home` progress.
10. **Estimated Effort:** `7–9 engineer-days` (`M–L`).

---

### Phase 3 — Meal & Food Diary + Local Nutrition Estimator (`P1`)

#### Phase Summary (`P3`)
1. **Objectives:** Transform `Health -> Meals` and meal checkboxes from static booleans + a 240-char note into an offline-first Indian & global household-portion Food Diary with `DietPreference`, `MealPattern`, and `FoodEnvironment` intelligence, backed by Room **`v6`** (`MIGRATION_5_6`).
2. **Priority:** `P1` (`5/5` User Value & `5/5` Product Relevance in `01-product-assessment.md §3.4`).
3. **Features & User Value:**
   - **F3.1 — Room `v6` Schema & Curated Offline Indian/Global Food Catalog (`~150–250` items):** Pre-packaged household portions (`1 katori dal`, `1 wheat roti`, `100g paneer`, `2 boiled eggs`, `1 plate poha`, `150g chicken breast`, `1 cup curd`, `tofu`, `soya chunks`, `idli`, `oats`, etc.) tagged by `DietPreference` and `FoodEnvironment`.
   - **F3.2 — `MealPattern`-Aligned Food Diary & Custom Food Builder:** Dynamic 2-slot (`IF_16_8`) or 3-slot (`THREE_CLEAN_MEALS`, `TWO_MEALS_SNACK`) logging, `"Repeat Yesterday"` 1-tap copy, `"High-Protein Swap"` suggestions tailored to `Home-Cooked` vs. `Hostel / Tiffin`, and `+ Create Custom Food`.
   - **F3.3 — Educational Calorie & Protein Rollup (`PDR-001` Safe Framing):** Feeds daily `~kcal` and `~g protein` progress bars on `Health -> Meals` and `CoachHomeScreen` (`High-Protein Focus`), syncing meal completion without red deficit-shame badges or sub-floor nudges.
4. **Concrete Tasks:**
   - **Schema & Data (`AUD-F03`, `TD-08`, `ADR-005`, `ADR-006`):**
     - Implement `MIGRATION_5_6` (`ReclaimDatabase` `version = 6`, export `6.json`): `CREATE TABLE food_items` (indexed on `name`, `dietType`) and `CREATE TABLE meal_entries` (indexed on `epochDay, mealSlot`).
     - Author `app/src/main/assets/catalogs/foods_v1.json` (~200 QA-verified items with household serving units and approximate kcal/protein/carbs/fat) + `LocalFoodCatalogSeeder` (`OnConflictStrategy.IGNORE`).
     - Implement `NutritionDao` (`LIKE` search, yesterday's entries query, daily macro rollup) and `NutritionRepository` (atomic meal-entry insert + `DailyHealthLog` meal slot/high-protein check sync when appropriate).
   - **Domain & UI (`AUD-A04`, `AUD-E03`, `PDR-001`, `04-ui-ux-upgrade.md §3.3.2`):**
     - Implement `NutritionEstimatorEngine` (portion multiplier math, `DietPreference` filtering, `FoodEnvironment`-aware high-protein swap generator, educational `~` formatting, safe floor check avoiding sub-floor restriction messaging).
     - Upgrade `Health -> Meals` (`CoachHealthScreen`) + build `FoodDiaryScreen` / `FoodSearchBottomSheet` (`ReclaimNumericStepper` `0.5x..3.0x`, custom food dialog with inline macro validation).
     - Connect `Home` `+Meal` quick tile overflow (when all pattern slots are done) to open `FoodDiary(epochDay)` cleanly.
5. **Affected Files / Packages:**
   - Existing: `database/ReclaimDatabase.kt` (`v6`), `core/di/AppContainer.kt`, `navigation/Route.kt`, `navigation/ReclaimNavHost.kt`, `feature/health/*`, `feature/home/*`, `feature/habits/*`.
   - New: `app/schemas/.../6.json`, `app/src/main/assets/catalogs/foods_v1.json`, `core/database/entity/NutritionEntities.kt`, `core/database/dao/NutritionDao.kt`, `core/domain/NutritionEstimatorEngine.kt`, `core/data/NutritionRepository.kt`, `core/data/catalog/LocalFoodCatalogSeeder.kt`, `feature/nutrition/FoodDiaryScreen.kt`, `feature/nutrition/FoodSearchSheet.kt`, `feature/nutrition/CustomFoodDialog.kt`, `feature/nutrition/NutritionViewModel.kt`.
6. **Dependencies:** Phase 2 (`v5` schema); `ADR-005`, `ADR-006`, `PDR-001`. Zero paid nutrition/barcode APIs.
7. **Risks & Mitigations:**
   - *Risk:* Household portion calories vary across regions/cooking oil levels, potentially misleading users. *Mitigation:* Prefix all numbers with `~` (`"~420 kcal · ~22g protein"`), show `"Approximate household-portion estimate"` caption (`04-ui-ux-upgrade.md §1.3`), and make custom food editing effortless.
   - *Risk:* Calorie counting triggers obsessive/sub-floor eating behaviors. *Mitigation:* Enforce `PDR-001` rule: zero red warning badges for minor overages, zero encouragement to log under `1200`/`1500` kcal, and celebratory highlight on hitting `dailyProteinG` rather than under-eating.
8. **Acceptance Criteria:**
   - `MIGRATION_5_6` passes `MigrationTestHelper` (`1->2->3->4->5->6`) with zero loss of `v1..v5` data.
   - `foods_v1.json` seeds ~150–250 searchable foods offline, filtered by `DietPreference` (`Pure Veg` hides meat/egg items unless user toggles "Show all").
   - Logging foods into `Meal 1` / `Meal 2` under `IF_16_8` shows exactly 2 slots, updates daily `~kcal` and `~g protein` progress bars, and `"Repeat Yesterday"` duplicates prior day's slot items in 1 tap.
9. **Test Requirements:**
   - *Unit:* `NutritionEstimatorEngineTest` (portion scaling, `DietPreference` filtering, `FoodEnvironment` high-protein swaps, `MealPattern` slot mapping) and `NutritionViewModelTest`.
   - *Robolectric:* `LocalFoodCatalogSeederTest` (valid JSON schema, non-negative macros, custom item preservation) + `NutritionRepositoryTest` (`Repeat Yesterday`, daily rollup).
   - *Instrumented (`MigrationTestHelper`):* Chained `1->2->3->4->5->6`.
   - *Compose UI:* Search food, adjust stepper to `1.5x`, add custom food, verify `Meals` tab totals update.
10. **Estimated Effort:** `9–12 engineer-days` (`L`).

---

### Phase 4 — Habit Intelligence, Adaptive Streaks, Comeback Engine & Secure Backup/Restore (`P1/P2`)

#### Phase Summary (`P4`)
1. **Objectives:** Prevent Week-2/Week-3 retention collapse with resilient `6/7` streak tracking, a compassionate 48h Comeback Reset flow, user-approved adaptive target recalculation as weight changes, expanded 12-month roadmap phases, and full offline JSON restore + optional encrypted `.lifeos` backup.
2. **Priority:** `P1/P2` (`5/5` User Value & `5/5` Product Relevance in `01-product-assessment.md §3.4`).
3. **Features & User Value:**
   - **F4.1 — Room `v7` Habit Intelligence & Adaptive Recalibration (`HabitIntelligenceEngine`):** Resilient `6/7` weekly streak counter (1 built-in grace day per week), 48h missed-day gentle `"Reset Forward"` Comeback Banner on `Home`, adaptive `buildPlan` prompt when `currentWeightKg` shifts by `>= 2.0 kg` (with strict anti-compensation & `1200/1500` kcal floor rules per `PDR-004`), and rich Month `1..12` roadmap copy (`AUD-E05`).
   - **F4.2 — Complete Offline Backup Restore & Optional Encrypted `.lifeos` Export (`BackupRepository` + `BackupCrypto`):** Transactional `importBackupJson()` supporting `v3`, `v4`, `v5`, `v6`, and `v7` backup envelopes via SAF `OpenDocument`, optional passphrase encryption (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`), and `"Delete All Local Data"` wipe flow (`PrivacyBackupScreen`).
4. **Concrete Tasks:**
   - **Schema & Data (`AUD-C03`, `AUD-E05`, `AUD-F04`, `AUD-H01`, `AUD-H03`, `TD-06`, `TD-09`, `TD-14..16`, `ADR-006`, `ADR-008`):**
     - Implement `MIGRATION_6_7` (`ReclaimDatabase` `version = 7`, export `7.json`): `CREATE TABLE habit_streaks` and `CREATE TABLE weekly_reviews` (and include `coach_messages` + `daily_plan_blocks` schemas if deploying unified `v7` train per `ADR-006`).
     - Upgrade `BackupRepository` to serialize/deserialize `schemaVersion: 7` (backward-compatible import for `v3`/`v4`/`v5`/`v6`/`v7` payloads inside `database.withTransaction` with bounds validation and pre-commit preview summary).
     - Implement `core/security/BackupCrypto.kt` using standard JCA `PBKDF2WithHmacSHA256` (`120_000` iterations) + `AES/GCM/NoPadding` for optional `.lifeos` export/import.
   - **Domain & UI (`AUD-E05`, `PDR-004`, `04-ui-ux-upgrade.md §3.2`):**
     - Implement `HabitIntelligenceEngine` (porting `InsightsEngine.absenceDays` / comeback anchor concepts without v1 XP/GP clutter), expanding `HealthCoachEngine.buildMonthlyRoadmap` for Months `5..12` including maintenance transition.
     - Add conditional Comeback Banner + streak badge on `Home`, adaptive recalibration opt-in card on `Health -> Overview` when `abs(currentWeightKg - planAnchorKg) >= 2.0`, and `PrivacyBackupScreen` (reachable from `Coach -> Preferences`) with SAF Export, SAF Restore, Encrypted `.lifeos` toggle, `hideLockScreenText`, Quiet Hours, and `"Delete All Local Data"` confirmation dialog.
5. **Affected Files / Packages:**
   - Existing: `database/ReclaimDatabase.kt` (`v7`), `core/domain/HealthCoachEngine.kt`, `core/data/BackupRepository.kt`, `core/di/AppContainer.kt`, `navigation/Route.kt`, `feature/home/*`, `feature/health/*`, `feature/coach/*`.
   - New: `app/schemas/.../7.json`, `core/database/entity/HabitIntelEntities.kt`, `core/database/dao/HabitIntelDao.kt`, `core/domain/HabitIntelligenceEngine.kt`, `core/security/BackupCrypto.kt`, `feature/settings/PrivacyBackupScreen.kt`, `feature/settings/BackupViewModel.kt`.
6. **Dependencies:** Phase 3 (`v6` schema); `ADR-006`, `ADR-008`, `PDR-004`. Zero paid APIs or external crypto SDKs.
7. **Risks & Mitigations:**
   - *Risk:* Adaptive recalibration could cut calories after missed days or below safe floors. *Mitigation:* Unit-tested invariant in `HabitIntelligenceEngine`: `targetCalories` **never** lowers to "catch up" after missed days and **always** enforces `1500` (Male) / `1200` (Female) floors (`PDR-004`).
   - *Risk:* Importing a corrupt or wrong-version JSON wipes existing user data. *Mitigation:* `importBackupJson()` validates schema/bounds first, displays an import preview (`profile name`, `log count`, `weight count`), and executes inside a single `database.withTransaction` so any exception rolls back cleanly.
8. **Acceptance Criteria:**
   - Missing 1 day in a 7-day window keeps the user's `6/7` Weekly On-Plate streak intact; `>= 2` missed days triggers the gentle Comeback Banner on `Home` without shame copy or deficit increase.
   - Users can export a `.json` or passphrase-protected `.lifeos` backup, wipe all local data, and restore 100% of profile, daily logs, weights, workouts, and meals (plus legacy `v3`/`v4` files).
   - Months `5..12` in `Health -> Roadmap` show distinct progressive focus phases and final-month maintenance guidance.
9. **Test Requirements:**
   - *Unit:* `HabitIntelligenceEngineTest` (grace day math, 48h comeback trigger, anti-compensation invariant, `1200/1500` floor clamp, 12-month roadmap).
   - *Robolectric:* `BackupRepositoryTest` (`v3`->`v7`, `v4`->`v7`, malformed JSON rejection, atomic transaction rollback) + `BackupCryptoTest` (PBKDF2/AES-GCM encrypt/decrypt + wrong-passphrase failure).
   - *Instrumented (`MigrationTestHelper`):* Chained `1->2->3->4->5->6->7`.
   - *Compose UI:* Comeback reset tap, adaptive recalibration accept/dismiss, SAF backup preview & `"Delete All Local Data"` reset to Onboarding.
10. **Estimated Effort:** `7–9 engineer-days` (`M–L`).

---

### Phase 5 — Rich Offline Analytics, Expanded Deterministic Mentor Coach & Evening Lavender Mode (`P2`)

#### Phase Summary (`P5`)
1. **Objectives:** Turn collected multi-week data (`sleep`, `mood`, `water`, `steps`, `cutouts`, `meals`, `weight`) into actionable local self-knowledge (`AnalyticsEngine`), make the signature Mentor Coach continuous across restarts with smarter multi-intent NLU + medical-triage safety (`OfflineMentorNluEngine`), and ship the calming `Evening Dark Lavender` mode (`ThemeMode.EVENING_LAVENDER`).
2. **Priority:** `P2` (`4/5` User Value & `5/5` Product Relevance in `01-product-assessment.md §3.4`).
3. **Features & User Value:**
   - **F5.1 — Offline Analytics & Correlation Lab (`AnalyticsEngine` + `AnalyticsInsightsScreen`):** 7-day moving average weight smoothing (`[Raw | 7-Day Avg]` toggle on `Health -> Overview` & `AnalyticsInsightsScreen`), sleep-vs-sugar/on-plate correlations, On-Plate-vs-weight pace insights, Monthly Wellness Digest (`weekly_reviews`), and rapid-loss (`> 1.25 kg/wk`) healthcare check-in alert (`PDR-001`).
   - **F5.2 — Persisted Multi-Intent Deterministic Mentor Coach (`CoachChatRepository` + `OfflineMentorNluEngine`):** Room-persisted `coach_messages` surviving process death, weighted multi-intent + synonym NLU handling compound queries (*"tired and craving sugar"*), clickable reply action chips (`[+250ml Water]`, `[Start 15m Mobility]`, `[Open Sleep]`), and deterministic medical-symptom triage guardrails.
   - **F5.3 — Calming Evening Dark Lavender Theme (`ThemeMode.EVENING_LAVENDER`):** User-selectable `Daylight | Evening Lavender | System` appearance toggle in `Coach` preferences, comfortable for late-night Sleep & Night Check-In logging (`PDR-003`).
4. **Concrete Tasks:**
   - **Domain & Data (`AUD-A04`, `AUD-E04`, `AUD-I02`, `ADR-005`, `PDR-001`, `PDR-003`):**
     - Ensure `coach_messages` entity/DAO (`CoachMessageEntity`, `CoachMessageDao`, indexed on `createdAt`) and `CoachChatRepository` are active (bundled in `v7` schema or bumped cleanly if shipped after Phase 4).
     - Implement `AnalyticsEngine` (7-day moving average series, conditional adherence rates with minimum sample `n >= 5` guard, linear pace estimate, Monthly Digest summary) computed on `DefaultDispatcher` via `distinctUntilChanged().mapLatest()`.
     - Implement `OfflineMentorNluEngine` replacing sequential `contains()` (`HealthCoachEngine.kt:461-517`): weighted keyword/synonym scorer across intents (`MEDICAL_TRIAGE`, `SLEEP_FATIGUE`, `CRAVINGS_SUGAR`, `WORKOUT_JOINT`, `PROTEIN_FOOD`, `PLATEAU_PACE`, `COMEBACK_SLIP`, `PLAN_DAY`, `WEEKLY_REVIEW`), returning structured text (`CoachStyle`-aware) + up to 2 `CoachActionChip`s.
   - **UI (`04-ui-ux-upgrade.md §2.1, §3.2, §3.3.4`):**
     - Build `AnalyticsInsightsScreen` + `AnalyticsViewModel`, upgrade `ReclaimWeightTrendChart` with `7-Day Avg` overlay curve (`chartMovingAvg` token), and label all correlations `"Personal pattern across N logged days (not medical diagnosis)"`.
     - Upgrade `MentorCoachChatScreen` + `CoachViewModel` to load/persist `coach_messages`, render actionable `ReclaimPillChip`s and Medical Triage safety cards, and add `"Clear Chat"` confirmation.
     - Wire `ThemeMode` (`DAYLIGHT`, `EVENING_LAVENDER`, `SYSTEM`) in `PreferencesStore` + `ReclaimTheme` (`LocalReclaimTokens` dark plum tokens `#161224 -> #251B35`).
5. **Affected Files / Packages:**
   - Existing: `core/database/*` (`CoachMessageEntity`, `CoachMessageDao`), `core/data/PreferencesStore.kt`, `core/designsystem/theme/*`, `core/designsystem/components/ReclaimCharts.kt`, `core/di/AppContainer.kt`, `navigation/Route.kt`, `feature/health/*`, `feature/sleep/*`, `feature/coach/*`.
   - New: `core/domain/AnalyticsEngine.kt`, `core/domain/OfflineMentorNluEngine.kt`, `core/data/CoachChatRepository.kt`, `feature/analytics/AnalyticsInsightsScreen.kt`, `feature/analytics/AnalyticsViewModel.kt`.
6. **Dependencies:** Phase 4 (or `v7` tables); `ADR-005`, `PDR-001`, `PDR-003`. Zero remote LLMs, zero telemetry SDKs.
7. **Risks & Mitigations:**
   - *Risk:* Small-sample correlations (`n = 2` days) show noisy or misleading claims. *Mitigation:* Require minimum `n >= 5` logged days per comparison bucket before surfacing a correlation card; otherwise display `"Log a few more days to unlock sleep-habit patterns"`.
   - *Risk:* User asks Coach about chest pain, fainting, pregnancy, or disordered eating. *Mitigation:* `MEDICAL_TRIAGE` intent runs at highest priority weight, short-circuiting diet/deficit advice and displaying a calm non-diagnostic medical referral card.
8. **Acceptance Criteria:**
   - `coach_messages` persist across app force-stop and restart; compound prompt `"I couldn't sleep and now I crave sweets"` triggers combined sleep + craving guidance rather than dropping `"sleep"`.
   - `MEDICAL_TRIAGE` keywords immediately display the non-diagnostic healthcare safety card without calorie/workout suggestions.
   - `AnalyticsInsightsScreen` displays 7-day moving average weight curve, accurate `n`-day correlations, and switches smoothly between `Daylight` and `Evening Dark Lavender` themes with WCAG AA contrast (`>= 4.5:1`).
9. **Test Requirements:**
   - *Unit:* `AnalyticsEngineTest` (7d MA math, `n < 5` suppression, `> 1.25 kg/wk` rapid-loss alert), `OfflineMentorNluEngineTest` (all intent weights, compound queries, `MEDICAL_TRIAGE` priority override, `DIRECT` vs `CALM`), `CoachViewModelTest` & `AnalyticsViewModelTest`.
   - *Robolectric:* `CoachChatRepositoryTest` (persistence, prune, `"Clear Chat"`), `PreferencesStore` theme mode persistence.
   - *Compose UI:* Chart `Raw | 7-Day Avg` toggle, Coach action chip click executing `+250ml` / navigating to Workout/Sleep, Evening Dark Lavender theme switch.
10. **Estimated Effort:** `8–10 engineer-days` (`M–L`).

---

### Phase 6 — Daily Planning & Time-Blocked Execution (Deferred) + Release Hardening (`P3`)

#### Phase Summary (`P6`)
> **Health — Weight Loss Priority Note (`PDR-002`):** `F6.1` (Daily Time-Block Planner) and `F6.2` (Optional Biometric Lock) are **explicitly deferred** until the Health — Weight Loss core (`Phases 0–5`) is shipped. `F6.3` (R8 Release Minification & Regression Gate, `PR-6.2`) should execute immediately after `Phase 5` for the Weight-Loss release.

1. **Objectives:** Reclaim the strongest capacity/buffer ergonomics of `PlanEngine`/`InsightsEngine` into a calm, health-aligned Daily Time-Block Scheduler (without v1 RPG XP/GP clutter), add optional device biometric app lock, and complete R8/ProGuard & release-grade hardening.
2. **Priority:** `P3` (Holistic LifeOS expansion + final Play-ready release hardening).
3. **Features & User Value:**
   - **F6.1 — Calm Daily Time-Block Planner (`DailyPlannerEngine` + `DailyPlannerScreen`):** Users schedule 2–5 realistic blocks (`Morning Walk`, `Meal Prep`, `Focus Work`, `Sleep Wind-Down`) inside `wakeMinutes..sleepMinutes` with a 20% capacity buffer guardrail (`overload` warning) and `[Low-Energy Day?]` 50% duration shrink (`PDR-002`).
   - **F6.2 — Optional Device Biometric / Credential App Lock (`AppLockHelper`):** Zero-PIN-storage `androidx.biometric:biometric` gate (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) protecting sensitive personal weight/mood/chat logs on shared devices (`AUD-H03`).
   - **F6.3 — R8 Release Minification, Resource Shrinking & Full Regression Gate (`AUD-J03`, `TD-19`):** Tested `proguard-rules.pro` for Room, `kotlinx-serialization` routes/backups, and Compose; final APK size & StrictMode audit.
4. **Concrete Tasks:**
   - **Planner (`AUD-A04`, `PDR-002`, `04-ui-ux-upgrade.md §3.3.3`):**
     - Ensure `daily_plan_blocks` entity/DAO (`PlannerEntities.kt`, `PlannerDao.kt`, indexed on `epochDay`) and `PlannerRepository` are wired in `v7` (or `MIGRATION_7_8`/`8_9` if shipped separately).
     - Port capacity & 20% buffer math + `"Shrink 50% / Move to Tomorrow"` logic into pure-Kotlin `DailyPlannerEngine`; build `DailyPlannerScreen` & `PlannerViewModel`, plus conditional `"Today's Rhythm"` summary strip on `Home` (hidden when empty to preserve calm default).
   - **Security & Release Hardening (`AUD-H03`, `AUD-J03`, `TD-16`, `TD-19`, `TD-21`):**
     - Integrate `androidx.biometric:biometric` (`USE_BIOMETRIC` permission only, zero network) via `core/security/AppLockHelper.kt`, toggled in `PrivacyBackupScreen`.
     - Configure `buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(...) } }` in `app/build.gradle.kts` with explicit keep rules for `@Serializable` `Route` & backup DTOs, Room entities, and `BackupCrypto`.
     - Run full unit, Robolectric, `MigrationTestHelper` (`1->2..7`), Compose UI, Android Lint, `StrictMode`, and release APK smoke matrix.
5. **Affected Files / Packages:**
   - Existing: `app/build.gradle.kts`, `app/proguard-rules.pro`, `AndroidManifest.xml`, `MainActivity.kt`, `core/di/AppContainer.kt`, `navigation/Route.kt`, `feature/home/*`, `feature/settings/PrivacyBackupScreen.kt`.
   - New: `core/database/entity/PlannerEntities.kt`, `core/database/dao/PlannerDao.kt`, `core/domain/DailyPlannerEngine.kt`, `core/data/PlannerRepository.kt`, `core/security/AppLockHelper.kt`, `feature/planner/DailyPlannerScreen.kt`, `feature/planner/BlockEditorSheet.kt`, `feature/planner/PlannerViewModel.kt`.
6. **Dependencies:** Phase 5; `ADR-006`, `PDR-002`. Zero paid dependencies or cloud calendars.
7. **Risks & Mitigations:**
   - *Risk:* Daily Planner re-introduces v1 overwhelm on `Home`. *Mitigation:* Keep `"Today's Rhythm"` collapsed/hidden unless the user adds blocks or enables planner strip; strictly avoid XP/GP points or red overdue counters.
   - *Risk:* R8 strips `@Serializable` route/backup classes or Room constructors in `release` APK. *Mitigation:* Add explicit `-keep` rules in `proguard-rules.pro` and test `assembleRelease` + full backup export/import + navigation round-trip on the minified release APK.
8. **Acceptance Criteria:**
   - Adding blocks exceeding `80%` of available waking window triggers the calm 20% buffer notice; tapping `[Low-Energy Day?]` halves block durations cleanly without deleting blocks.
   - Enabling App Lock requires device biometric/PIN on cold launch (`PrivacyBackupScreen`).
   - `assembleRelease` succeeds with `isMinifyEnabled = true`, zero `INTERNET` permission in merged manifest, and verified backup/navigation/Room behavior on the release build.
9. **Test Requirements:**
   - *Unit:* `DailyPlannerEngineTest` (capacity math, 20% buffer warning, 50% low-energy shrink, move-to-tomorrow) and `PlannerViewModelTest`.
   - *Robolectric / Instrumented:* `PlannerDao` queries, full `MigrationTestHelper` chain (`1->2..7`), `assembleRelease` ProGuard smoke test on emulator/device.
   - *Compose UI:* Create/complete/shrink planner block, toggle App Lock switch, verify `Home` strip stays clean when zero blocks exist.
10. **Estimated Effort:** `7–9 engineer-days` (`M–L`).
