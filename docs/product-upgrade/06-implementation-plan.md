# LifeOs (`com.steffy.reclaim`) — Execution & Implementation Plan (Phases 0–6)

**Prepared by:** Teams B (Android Software Architect), C (Senior Kotlin Engineer), F (Database & Data Engineer), G (QA & Automation Engineer), and J (Technical Lead)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`, `applicationId = "com.steffy.reclaim"`, `Room version = 4`)  
**Aligned Specifications:** [`02-codebase-audit.md`](02-codebase-audit.md), [`03-target-architecture.md`](03-target-architecture.md), [`04-ui-ux-upgrade.md`](04-ui-ux-upgrade.md), [`05-feature-roadmap.md`](05-feature-roadmap.md), [`07-technical-debt.md`](07-technical-debt.md), [`DECISIONS.md`](DECISIONS.md)  
**Scope & Guardrails:** Analysis-only execution blueprint (zero application code modified now). **100% offline-first, zero paid APIs/cloud services, zero `INTERNET` permission, and non-destructive Room continuity (`com.steffy.reclaim` / `reclaim_database`).**

---

## 1. Incremental PR & Milestone Slicing Plan (Phases 0–6)

Every phase is sliced into **small, independently reviewable, mergeable PRs** with explicit file boundaries, low blast radius, and safe rollback strategies. No PR mixes schema migrations with large UI rewrites.

### Phase 0 PRs — Immediate Trust, Bug Fixes & Safety Baseline (`P0`, `Room v4`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-0.1: Real `v4` JSON Export & Stop Legacy Seeding** | Replace `ReclaimViewModel.exportJson()` (`v3`) with `BackupSerializer` (`v4`: `health_coach_profile`, `daily_health_logs`, `weight_entries`); switch `EXTRA_TEXT` to SAF `CreateDocument` + `FileProvider` (`res/xml/file_paths.xml`); remove `ReclaimViewModel` init from `MainActivity.onCreate()`. (`AUD-A01`, `AUD-F04`, `AUD-H01`, `AUD-I03`, `AUD-J01`, `TD-02`, `TD-06`, `TD-15`) | `MainActivity.kt`, `AndroidManifest.xml`, `res/xml/file_paths.xml` *(new)*, `data/coach/BackupSerializer.kt` *(new)*, `data/coach/HealthCoachRepository.kt` | **Low-Med:** Touches only export path and `MainActivity` initialization. *Rollback:* Revert single PR; zero schema change (`v4`). |
| **PR-0.2: Daily Loop Fixes (`Today's Focus`, `IF_16_8`, `HIGH_PROTEIN`, Undo & Validation)** | Typed `PlateCheckItem` action dispatch on `Today's Focus`; bound `nextMealSlot` to `1..mealPattern.mealCount` + dynamic slot labels; re-enable `HIGH_PROTEIN` (bridged per-epochDay in `PreferencesStore` until `v5` col); add `-250ml` / Snackbar `Undo`, inline `Set` steps (`0..50_000`), `WeightValidation` in Health dialog, and `0/240` / `0/280` note counters. (`AUD-A02`, `AUD-C01`, `AUD-C02`, `AUD-C04`, `AUD-D03`, `TD-08`, `TD-12`, `TD-13`) | `domain/HealthCoachEngine.kt`, `feature/coach/HealthHomeAndHabitsScreens.kt`, `feature/coach/HealthMetricsSleepCoachScreens.kt`, `data/coach/HealthCoachRepository.kt`, `coach/HealthCoachViewModel.kt` | **Low:** Isolated to active daily UI + `HealthCoachEngine.plateChecks()`. *Rollback:* Pure logic/UI PR; safe revert. |
| **PR-0.3: `Edit Profile` Weight Sync, Unified Guardrails, Disclaimers & Weight History** | Persist edited `currentWeightKg` in `saveGeneratedPlan()`; unify `round1` BMI & `0.75/1.0 kg/wk` pace guardrails (`PDR-001`); add `WellnessDisclaimerBanner` in Onboarding/Health/Coach; surface reachable Weight History & entry correction sheet (reusing `WeightTrackingScreen` logic). (`AUD-A03`, `AUD-C03`, `AUD-E01`, `AUD-E02`, `TD-01`, `TD-05`, `TD-09`, `TD-17`) | `domain/HealthCoachEngine.kt`, `data/coach/HealthCoachRepository.kt`, `feature/coach/HealthOnboardingScreens.kt`, `feature/coach/HealthMetricsSleepCoachScreens.kt`, `core/ui/WellnessDisclaimerBanner.kt` *(new)*, `navigation/ReclaimNavGraph.kt` | **Low:** No schema changes; purely additive disclaimer/weight-history UI + repository bugfix. |
| **PR-0.4: Honest `wakeTime`/`sleepTime` & `CoachStyle` Reminders + Privacy Toggle** | Add Material 3 `TimePickerDialog` + `HH:mm` parser; wire `ReclaimReminderScheduler` & `ReminderSchedule` to `wakeTime + 30m` / `sleepTime - 60m` & `CoachStyle` (replacing `MentorTone`); gate alarms on `onboardingCompleted == true`; suppress evening alert if `submittedAt != null`; offload `recordAppOpened()` off main thread; restore `hideLockScreenText` toggle in `Coach`. (`AUD-E04`, `AUD-H02`, `AUD-I03`, `AUD-J02`, `TD-14`, `TD-16`, `TD-19`) | `notifications/ReclaimReminderScheduler.kt`, `notifications/ReminderSchedule.kt`, `notifications/ReminderReceiver.kt`, `feature/coach/HealthOnboardingScreens.kt`, `feature/coach/HealthMetricsSleepCoachScreens.kt`, `MainActivity.kt` | **Low-Med:** Affects `AlarmManager` scheduling. *Rollback:* Revert PR; existing `SharedPreferences` keys remain backward-compatible. |

### Phase 1 PRs — Architecture Foundation, Design System & Test Safety Net (`P0/P1`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-1.1: `libs.versions.toml`, Static Lint & Chained `MigrationTestHelper` (`1->2->3->4`)** | Introduce `gradle/libs.versions.toml`, `ktlint`/`detekt`, `kotlinx-coroutines-test`, `turbine`, `ui-test-junit4`, and `ReclaimMigrationTest` validating `1->2->3->4` against `1..4.json`. (`AUD-G01`, `AUD-J03`, `TD-19`, `TD-20`) | `gradle/libs.versions.toml` *(new)*, `build.gradle.kts`, `app/build.gradle.kts`, `app/src/androidTest/.../database/ReclaimMigrationTest.kt` *(new)* | **Zero runtime risk:** Build/test tooling only; guarantees `v1..v4` migration baseline before any code refactor. |
| **PR-1.2: `AppContainer` DI, `EpochDayTicker`, `AppResult` & Feature ViewModels** | Introduce `AppContainer`, `DispatcherProvider`, `ClockProvider`, `EpochDayTicker`, `AppResult`/`Channel<UiEvent>`, and split `HealthCoachViewModel` with memoized `planFlow`. (`AUD-B01`, `AUD-B04`, `AUD-C05`, `AUD-I01`, `TD-10`, `TD-12`, `TD-13`, `TD-18`, `ADR-003`, `ADR-009`) | `ReclaimApplication.kt`, `core/di/*` *(new)*, `core/common/*` *(new)*, `feature/*/*ViewModel.kt` *(new)*, `app/src/test/.../*ViewModelTest.kt` *(new)* | **Med:** Core state wiring refactor. *Mitigation:* Land feature VMs + unit tests (`TestDispatcherProvider` + `Turbine`) before deleting old `HealthCoachViewModel`. |
| **PR-1.3: Type-Safe Navigation Compose & Package Reorganization** | Migrate `Screen` enum + 28-parameter `ReclaimNavGraph` (`27` arguments passed from `MainActivity.kt:99–167`) to `@Serializable Route` + `NavHost`; reorganize packages into `core/*` + `feature/*` while keeping `ReclaimDatabase` in `com.steffy.reclaim.database` (`schemaLocation` continuity). (`AUD-B02`, `AUD-B03`, `TD-10`, `TD-11`, `ADR-002`, `ADR-004`) | `MainActivity.kt`, `navigation/Route.kt` *(new)*, `navigation/ReclaimNavHost.kt`, `feature/*` packages | **Med:** Touches navigation & imports; keep `Screen.kt` temporarily deprecated during single-PR swap, then delete cleanly. |
| **PR-1.4: `LocalReclaimTokens`, WCAG AA, TalkBack, `strings.xml` & Chart/Sleep UX** | Implement `ReclaimDesignTokens` + `LocalReclaimTokens`, calibrate WCAG AA colors (`#226F45`, `#584A70`, `#9E4257`), externalize strings to `strings.xml`, fix `48.dp` targets & TalkBack semantics, upgrade `ReclaimWeightTrendChart` (`drawWithCache`, axes, target line), add `0.5h` sleep stepper & Lock/Unlock UI state, add `WorkManager` `ReminderSyncWorker`, and add `data_extraction_rules.xml`. (`AUD-D01..D04`, `AUD-H04`, `AUD-I02`, `AUD-J02`, `TD-16`, `TD-18`, `TD-22`, `TD-23`, `ADR-007`, `PDR-003`) | `core/designsystem/*`, `res/values/strings.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `core/notifications/ReminderSyncWorker.kt`, `feature/*` screens, `app/src/androidTest/.../ui/CoreFlowsUiTest.kt` | **Med:** Visual & a11y overhaul across all 5 tabs; guarded by Compose UI tests (`CoreFlowsUiTest`). |
| **PR-1.5: Legacy v1 / Duplicate UI Retirement** | Remove unreachable `feature/v1/*`, `reclaim/ReclaimViewModel`, `profile/*`, `weight/*`, `ProfileGoalsScreen`, `WeightTrackingScreen` (capability already in `WeightHistoryScreen`), `ReclaimComponents.kt`, `ReclaimV1Components.kt`, `PlanEngine`, and `docs/vercel-prototype/index.html`; stop dual-writing `profile_configuration`. Keep `LegacyEntities.kt` + `LegacyReadDao` schema-only (`ADR-006`). (`AUD-F01`, `AUD-J01`, `TD-01..05`, `TD-07`) | Delete retired legacy UI/VM files; keep `core/database/entity/LegacyEntities.kt`, `core/database/dao/LegacyReadDao.kt`, `core/data/HealthCoachRepository.kt` | **Low:** Dead-code cleanup verified by zero remaining imports and passing test suite. |

### Phase 2 PRs — Workout Planning & Joint-Safe Exercise Library (`P1`, `Room v5`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-2.1: Room `v5` Migration (`MIGRATION_4_5`) & Bundled `workouts_v1.json`** | Bump `ReclaimDatabase` `4 -> 5`, export `5.json`, add `highProteinDone`, `isLocked`, `wakeMinutes`/`sleepMinutes`, `workout_templates`, `workout_logs`; verify `1->2->3->4->5` via `MigrationTestHelper`; seed ~50 joint-safe & standard routines. (`AUD-A02`, `AUD-D03`, `AUD-F02`, `AUD-F03`, `TD-07`, `TD-08`, `ADR-006`) | `database/ReclaimDatabase.kt`, `database/Migrations.kt`, `core/database/entity/WorkoutEntities.kt`, `core/database/dao/WorkoutDao.kt`, `app/schemas/.../5.json`, `assets/catalogs/workouts_v1.json`, `core/data/catalog/LocalWorkoutCatalogSeeder.kt`, `ReclaimMigrationTest.kt` | **Med (Schema PR):** Purely additive SQL; `MigrationTestHelper` `1->2..5` must pass before merge. |
| **PR-2.2: `WorkoutEngine`, `WorkoutLibraryScreen` & `WorkoutSessionScreen`** | Implement `WorkoutEngine` (filtering by `JointFilter` + `CoachActivityLevel`, exercise swap, timer state machine), `WorkoutRepository`, `WorkoutViewModel`, and `Home` / `Habits` entry points + pain-stop safety banner. (`AUD-A04`, `AUD-E03`, `ADR-005`, `PDR-001`) | `core/domain/WorkoutEngine.kt`, `core/data/WorkoutRepository.kt`, `feature/workouts/*`, `feature/home/*`, `feature/habits/*`, `navigation/Route.kt` | **Low-Med:** Self-contained feature package; guarded by `WorkoutEngineTest` & Compose UI test. |

### Phase 3 PRs — Meal & Food Diary + Local Nutrition Estimator (`P1`, `Room v6`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-3.1: Room `v6` Migration (`MIGRATION_5_6`) & Bundled `foods_v1.json`** | Bump `ReclaimDatabase` `5 -> 6`, export `6.json`, add `food_items` + `meal_entries`; verify `1->2..6`; seed ~200 Indian/global household foods. (`AUD-F03`, `TD-08`, `ADR-005`, `ADR-006`) | `database/ReclaimDatabase.kt`, `database/Migrations.kt`, `core/database/entity/NutritionEntities.kt`, `core/database/dao/NutritionDao.kt`, `app/schemas/.../6.json`, `assets/catalogs/foods_v1.json`, `core/data/catalog/LocalFoodCatalogSeeder.kt`, `ReclaimMigrationTest.kt` | **Med (Schema PR):** Additive tables only; gated by `MigrationTestHelper` `1->2..6`. |
| **PR-3.2: `NutritionEstimatorEngine`, `FoodDiaryScreen` & `Health -> Meals` Upgrade** | Build `NutritionEstimatorEngine`, `NutritionRepository`, `FoodDiaryScreen`, `FoodSearchSheet`, `CustomFoodDialog`, `"Repeat Yesterday"`, `FoodEnvironment` high-protein swaps, and educational `~kcal`/`~g protein` progress bars. (`AUD-A04`, `AUD-E03`, `PDR-001`) | `core/domain/NutritionEstimatorEngine.kt`, `core/data/NutritionRepository.kt`, `feature/nutrition/*`, `feature/health/*`, `feature/home/*` | **Low-Med:** Isolated behind `Route.FoodDiary`; zero changes to `v1..v5` tables. |

### Phase 4 PRs — Habit Intelligence, Comeback Engine & Secure Backup/Restore (`P1/P2`, `Room v7`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-4.1: Room `v7` Schema (`MIGRATION_6_7`)** | Bump `ReclaimDatabase` `6 -> 7`, export `7.json`, add `habit_streaks`, `weekly_reviews`, `coach_messages`, and `daily_plan_blocks` (unified `v7` schema train per `ADR-006`, or `v7` for `habit_streaks`/`weekly_reviews` only if Phases 5–6 ship independently). | `database/ReclaimDatabase.kt`, `database/Migrations.kt`, `core/database/entity/*`, `app/schemas/.../7.json`, `ReclaimMigrationTest.kt` | **Med (Schema PR):** Additive tables only; gated by `MigrationTestHelper` `1->2..7`. |
| **PR-4.2: `HabitIntelligenceEngine`, Comeback Banner, Adaptive Pacing & 12-Mo Roadmap** | Implement `6/7` resilient streaks, 48h Comeback Reset Banner on `Home`, user-approved adaptive target recalibration (`currentWeightKg`, anti-compensation invariant), and Month `1..12` roadmap copy. (`AUD-C03`, `AUD-E05`, `TD-09`, `TD-14`, `PDR-004`) | `core/domain/HabitIntelligenceEngine.kt`, `core/domain/HealthCoachEngine.kt`, `feature/home/*`, `feature/health/*` | **Low:** Pure deterministic rules + additive cards; tested by `HabitIntelligenceEngineTest`. |
| **PR-4.3: Transactional SAF JSON Restore, Optional `.lifeos` Crypto & Data Wipe** | Upgrade `BackupRepository` to `v7` export + backward-compatible `v3..v7` transactional restore; add `BackupCrypto` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) and `PrivacyBackupScreen` with `"Delete All Local Data"`. (`AUD-F04`, `AUD-H01`, `AUD-H03`, `TD-06`, `TD-15`, `TD-16`, `ADR-008`) | `core/data/BackupRepository.kt`, `core/security/BackupCrypto.kt`, `feature/settings/PrivacyBackupScreen.kt`, `feature/settings/BackupViewModel.kt`, `feature/coach/*` | **Med (Data Safety PR):** Transactional `withTransaction` guarantees zero partial restore on failure; round-trip tested in Robolectric. |

### Phase 5 PRs — Rich Offline Analytics, Persisted Mentor Coach & Evening Lavender Mode (`P2`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-5.1: `AnalyticsEngine`, 7-Day Moving Avg & `AnalyticsInsightsScreen`** | Implement `AnalyticsEngine` (7d MA, `n >= 5` sleep/adherence correlations, Monthly Digest, `> 1.25 kg/wk` alert), `AnalyticsInsightsScreen`, and `Raw | 7-Day Avg` toggle on `ReclaimWeightTrendChart`. (`AUD-A04`, `PDR-001`) | `core/domain/AnalyticsEngine.kt`, `core/designsystem/components/ReclaimCharts.kt`, `feature/analytics/*`, `feature/health/*`, `feature/sleep/*` | **Low:** Read-only analytics over existing logs; safe feature flag/route rollback. |
| **PR-5.2: Persisted `coach_messages`, `OfflineMentorNluEngine` & Evening Dark Lavender** | Implement `CoachChatRepository`, weighted multi-intent `OfflineMentorNluEngine` + `MEDICAL_TRIAGE` guardrails + actionable chips, and expose `Daylight | Evening Lavender | System` theme selector in `Coach` / `PrivacyBackupScreen`. (`AUD-D01`, `AUD-D04`, `AUD-E04`, `TD-14`, `TD-22`, `ADR-005`, `PDR-003`) | `core/data/CoachChatRepository.kt`, `core/domain/OfflineMentorNluEngine.kt`, `feature/coach/*`, `core/data/PreferencesStore.kt`, `core/designsystem/theme/*` | **Low:** Self-contained NLU + chat persistence + existing `LocalReclaimTokens` dark palette. |

### Phase 6 PRs — Daily Planning, Optional Biometric Lock & R8 Hardening (`P3`)
| PR | Scope & Linked IDs | Exact Target Files | Blast Radius & Rollback Strategy |
|---|---|---|---|
| **PR-6.1: `DailyPlannerEngine`, `DailyPlannerScreen` & `Home` Rhythm Strip** | Port capacity/20% buffer/50% Low-Energy shrink into `DailyPlannerEngine`; build `PlannerRepository`, `DailyPlannerScreen`, and conditional `Home` rhythm summary. (`AUD-A04`, `PDR-002`) | `core/domain/DailyPlannerEngine.kt`, `core/data/PlannerRepository.kt`, `feature/planner/*`, `feature/home/*` | **Low:** Opt-in/empty-hidden strip on `Home`; zero regression to core tracker. |
| **PR-6.2: Optional Biometric App Lock & R8 Release Hardening** | Add `androidx.biometric:biometric` `AppLockHelper` (`USE_BIOMETRIC`), configure `release { isMinifyEnabled = true; isShrinkResources = true }`, add `proguard-rules.pro` keep rules, and complete release QA gate. (`AUD-H03`, `AUD-J03`, `TD-16`, `TD-19`, `TD-21`) | `app/build.gradle.kts`, `app/proguard-rules.pro`, `AndroidManifest.xml`, `MainActivity.kt`, `core/security/AppLockHelper.kt`, `feature/settings/PrivacyBackupScreen.kt` | **Med (Build PR):** R8 shrinking must be verified with `assembleRelease` + release APK instrumentation/smoke before shipping. |

---

## 2. Engineering Standards & Definition of Done (DoD)

Every PR across Phases 0–6 must satisfy **all** items below before merge:

1. **Static Analysis & Formatting (`ktlint` / `detekt` / Android Lint):**
   - Zero `ktlint` formatting violations and zero `detekt` rule violations (including forbidden cross-layer import rules: `feature/*` must never import `core/database/*` or legacy `reclaim/*`).
   - Android Lint runs with `abortOnError = true` on `NewApi`, `MissingTranslation`, and `HardcodedText` in `feature/*` and `core/designsystem/*`.
2. **Compose Stability & Performance Rules:**
   - Every `*UiState` and nested collection model is annotated `@Immutable` with read-only `List`/`Set`/`Map` (no mutable collections exposed to Compose).
   - No `ViewModel` instances passed below route-level screen composables; inner composables accept `(state, onAction)`.
   - Heavy calculations (`buildPlan`, moving averages, correlations) execute via `distinctUntilChanged().mapLatest().flowOn(DefaultDispatcher)` — never inside unmemoized `combine` lambdas or Compose draw scopes.
   - All `LazyColumn`/`LazyRow` items use stable `key`s; custom `Canvas` charts use `Modifier.drawWithCache`.
3. **Localization & Accessibility (`strings.xml` + WCAG AA + TalkBack):**
   - Zero hardcoded user-facing English strings or inline `Color(0x...)` hex literals in `feature/*` (all copy in `strings.xml` with `<plurals>` where needed; all colors/radii/spacing via `ReclaimTheme.tokens`, `ReclaimSpace`, `ReclaimRadius`).
   - Contrast >= `4.5:1` for normal text and >= `3.0:1` for large text/icons across both `Daylight Pastel` and `Evening Dark Lavender`.
   - Minimum `48.dp` touch target (`minimumInteractiveComponentSize()` / `defaultMinSize(48.dp)`) and `semantics(mergeDescendants = true)` + `stateDescription`/`contentDescription` on all custom check circles, mood radio chips, and charts; `tnum` enabled on numeric metrics; `LocalReducedMotion` honored.
4. **Offline-First & Zero-Paid-API Gate:**
   - Merged `AndroidManifest.xml` check confirms **zero `INTERNET` permission**, zero `ACCESS_NETWORK_STATE`, and zero ad/analytics/LLM/paid SDKs in `app/build.gradle.kts` / `libs.versions.toml`.
5. **Wellness-vs-Medical Safety Gate (`PDR-001`, `PDR-004`):**
   - Any PR touching calorie/protein/pace/workout/food/analytics/coach surfaces preserves `WellnessDisclaimerBanner`, `1500` (Male) / `1200` (Female) kcal floors, pain-stop guidance, and zero catch-up deficit acceleration.
6. **Testing Gate:**
   - Every new/modified domain rule has JVM unit tests; every new/modified ViewModel has `kotlinx-coroutines-test` + `Turbine` tests; every Room schema bump has chained `MigrationTestHelper` verification; every new user flow has Compose UI test coverage.

---

## 3. Non-Destructive Room `v4 -> v5 -> v6 -> v7` Rollout Protocol

### 3.1 Continuity & Packaging Rules (`ADR-001`, `ADR-006`)
1. **Immutable Identity:** Never alter `namespace = "com.steffy.reclaim"`, `applicationId = "com.steffy.reclaim"`, or `ReclaimDatabase.DATABASE_NAME = "reclaim_database"`.
2. **Schema Package Pinning:** Keep `ReclaimDatabase` in package `com.steffy.reclaim.database` (matching `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/1.json..4.json`) and `exportSchema = true` in `ReclaimDatabase` (`ksp { arg("room.schemaLocation", "$projectDir/schemas") }`).
3. **Never Call `fallbackToDestructiveMigration()`:** Not in production, not in debug builders.
4. **Preserve `v1–v4` Legacy Tables Without `DROP TABLE`:** Keep `profile_configuration`, `goals`, `tasks`, `xp_events`, `mirror_entries`, and `app_meta` entity definitions intact in `LegacyEntities.kt` so SQLite schema hashes stay non-destructive while eager `seedStarterWorkspace()` and redundant `profile_configuration` dual-writes stay disabled.

### 3.2 Schema Version Ladder & Release Train Options
- **Baseline (`v4`, Phase 0):** Zero DB schema changes while P0 bug fixes ship.
- **`v5` (`MIGRATION_4_5`, Phase 2):**
  - `ALTER TABLE daily_health_logs ADD COLUMN highProteinDone INTEGER NOT NULL DEFAULT 0`
  - `ALTER TABLE daily_health_logs ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0`
  - `ALTER TABLE health_coach_profile ADD COLUMN wakeMinutes INTEGER NOT NULL DEFAULT 420`
  - `ALTER TABLE health_coach_profile ADD COLUMN sleepMinutes INTEGER NOT NULL DEFAULT 1380` *(followed inside `MIGRATION_4_5.migrate()` by safe `HH:mm` cursor parsing of existing `wakeTime`/`sleepTime` rows, plus migrating Phase 0 `PreferencesStore` `highProteinDone` flags if present)*
  - `CREATE TABLE workout_templates (...)` + `CREATE TABLE workout_logs (...)` + `CREATE INDEX index_workout_logs_epochDay`
- **`v6` (`MIGRATION_5_6`, Phase 3):**
  - `CREATE TABLE food_items (...)` + indexes on `name`, `dietType`
  - `CREATE TABLE meal_entries (...)` + composite index on `(epochDay, mealSlot)`
- **`v7` (`MIGRATION_6_7`, Phase 4–6):**
  - `CREATE TABLE habit_streaks (...)`
  - `CREATE TABLE weekly_reviews (...)`
  - `CREATE TABLE coach_messages (...)` + index on `createdAt`
  - `CREATE TABLE daily_plan_blocks (...)` + index on `epochDay`
  - *(Release-Train Flexibility: If Phases 4, 5, and 6 ship as three separate public releases rather than one combined train, split `MIGRATION_6_7` [`habit_streaks`, `weekly_reviews`], `MIGRATION_7_8` [`coach_messages`], and `MIGRATION_8_9` [`daily_plan_blocks`] using the exact same additive rules and chained `MigrationTestHelper` verification.)*

### 3.3 Mandatory `MigrationTestHelper` Matrix (`1 -> 2 -> ... -> N`)
Before any PR bumping `ReclaimDatabase.version` can merge:
1. Exported `<N>.json` is committed under `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/`.
2. `ReclaimMigrationTest` in `app/src/androidTest/` executes:
   - **Step-by-step tests:** `1->2`, `2->3`, `3->4`, `4->5`, `5->6`, `6->7` via `helper.runMigrationsAndValidate(TEST_DB, targetVersion, true, migration)`.
   - **Full chained upgrade test (`1 -> 2 -> 3 -> 4 -> ... -> N`):** Creates DB at `v1`, inserts representative rows at each intermediate version (`weight_entries` at `v2`, `goals`/`tasks` at `v3`, `health_coach_profile` with valid & malformed `wakeTime` + `daily_health_logs` at `v4`, `workout_logs` at `v5`, `meal_entries` at `v6`), runs all migrations sequentially, and asserts 100% row survival and normalized defaults (`wakeMinutes`, `sleepMinutes`, `highProteinDone`).

---

## 4. `FileProvider` / SAF Backup & Restore Migration Protocol

Replacing the broken `v3` `EXTRA_TEXT` export (`AUD-A01`, `AUD-F04`, `AUD-H01`, `TD-06`, `TD-15`, `ADR-008`):

### 4.1 Export Delivery Protocol
1. **Primary Export (`SAF` — Zero Permissions, Zero Binder Limit):**
   - Launch `ActivityResultContracts.CreateDocument("application/json")` with default filename `lifeos-backup-YYYY-MM-DD.json` (or `.lifeos` when optional passphrase encryption is toggled on in Phase 4).
   - Stream serialized JSON directly to `contentResolver.openOutputStream(uri)` on `IoDispatcher`.
2. **Optional Share Sheet (`FileProvider` `EXTRA_STREAM`):**
   - Declare `<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.fileprovider" android:exported="false" android:grantUriPermissions="true">` with `res/xml/file_paths.xml` exposing `<cache-path name="backups" path="backups/" />`.
   - Write file into `cacheDir/backups/`, generate URI via `FileProvider.getUriForFile(...)`, share via `Intent.ACTION_SEND` + `EXTRA_STREAM` + `FLAG_GRANT_READ_URI_PERMISSION`, and clean stale files in `cacheDir/backups/` on next app start.

### 4.2 Cross-Version Backup Envelope & Backward-Compatible Restore (`v3` / `v4` / `v5` / `v6` / `v7`)
`BackupRepository.importBackupJson(rawJson)` guarantees **any historical export (`v3`, `v4`, `v5`, `v6`, or `v7`)** imports cleanly into the current Room version:

| Incoming Backup Version | Detection & Compatibility Rules | Atomic Restore Mapping (`database.withTransaction`) |
|---|---|---|
| **`schemaVersion: 3` (Legacy `RoomReclaimRepository` export)** | Validated by presence of `goals` / `tasks` / `weightEntries` / `meta` arrays (`appId` optional on legacy v3). | Restores `weight_entries` + legacy `goals`/`tasks`/`xp_events`/`mirror_entries`/`app_meta` into `v4+` tables; warns user in preview that legacy v3 files contain no Health Coach profile (`Coach` onboarding stays available). |
| **`schemaVersion: 4` (Phase 0 `LifeOs` export)** | Requires `appId == "com.steffy.reclaim"`, `healthCoachProfile` (optional if pre-onboarding), `dailyHealthLogs`, `weightEntries`. | Restores `health_coach_profile` (parsing `wakeTime`/`sleepTime` into `wakeMinutes`/`sleepMinutes` defaults if importing into `v5+`), `daily_health_logs` (`highProteinDone = false`, `isLocked = false` defaults), and `weight_entries`; preserves optional `legacyPreserved` block. |
| **`schemaVersion: 5..7` (Phase 2–6 exports)** | Strict `kotlinx-serialization-json` decode with `ignoreUnknownKeys = true` and `25 MB` stream cap. | Restores all active tables up to current DB version (`workout_logs`, custom `workout_templates`, custom `food_items`, `meal_entries`, `habit_streaks`, `weekly_reviews`, `coach_messages`, `daily_plan_blocks`), re-seeds missing bundled catalog items idempotently (`OnConflictStrategy.IGNORE`), and calls `ReminderOrchestrator.sync()` after commit. |

**Encryption Envelope (Phase 4 `.lifeos`):** Wraps the UTF-8 JSON payload in `{ "format": "lifeos-encrypted-v1", "kdf": "PBKDF2WithHmacSHA256", "iterations": 120000, "saltB64": "...", "ivB64": "...", "cipherB64": "..." }` using `AES/GCM/NoPadding` (`256`-bit key). Incorrect passphrase fails cleanly with `AppError.BackupDecryptionFailed` before touching Room.

---

## 5. Verification & Release Gates

### 5.1 Sandbox Status Honesty & Required Local/CI Commands
- **Current Sandbox Status:** Runtime Gradle execution in this sandbox is **blocked** (`Access is denied` on `C:\Users\ADMIN\.gradle\wrapper\dists\gradle-8.9-bin\...\gradle-8.9-bin.zip.lck` and `Failed to load native library 'native-platform.dll'`). Pre-existing XML artifacts (`28` unit/Robolectric tests across `7` suites, timestamped `2026-12-28T09:58:49Z..52Z` prior to `8a14386`) and static file inspection (`10` test files / `38` `@Test` methods) form the verified baseline.
- **Required Commands Before Any Phase PR Merge (Run in Local Android Studio / CI Runner):**
  ```powershell
  # 1. Static formatting, lint & domain/ViewModel/Robolectric tests
  .\gradlew.bat ktlintCheck detekt lintDebug testDebugUnitTest

  # 2. Chained Room MigrationTestHelper + Compose UI tests (Emulator / Connected Device)
  .\gradlew.bat connectedDebugAndroidTest

  # 3. Release R8 minification & manifest verification
  .\gradlew.bat assembleRelease
  ```

### 5.2 Per-Release QA & Hardening Checklist
| Gate | Verification Check | Pass Criterion |
|---|---|---|
| **G1. Manifest & Dependency Privacy Audit** | Inspect `app/build/intermediates/merged_manifest/release/AndroidManifest.xml` & Gradle dependency tree | Zero `INTERNET`, zero `ACCESS_NETWORK_STATE`, zero `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`, zero paid/cloud/analytics SDKs. |
| **G2. Database Upgrade Continuity** | Run `ReclaimMigrationTest` (`1->2->...->N`) + manual install of commit `8a14386` debug APK followed by in-place upgrade APK | Zero `IllegalStateException` migration crashes; all profile, daily log, and weight rows preserved intact. |
| **G3. Backup & Restore Round-Trip** | Export `.json` and `.lifeos` via SAF -> `"Delete All Local Data"` -> Restore via SAF (plus import a `v3` & `v4` fixture) | 100% restored profile, logs, weights, workouts, meals, and chat; wrong passphrase rejected gracefully without data loss. |
| **G4. R8 / ProGuard Release Smoke** | Install `app-release.apk` (`isMinifyEnabled = true`, `isShrinkResources = true`) on physical/emulator device | Onboarding, `@Serializable` navigation args, Room queries, `WorkoutSession` timer, and JSON serialization run crash-free. |
| **G5. Accessibility & Theme Matrix** | TalkBack enabled + Font Scale `2.0x` + Reduced Motion (`animator_duration_scale = 0`) across `Daylight` & `Evening Dark Lavender` | Zero clipped text, zero `< 48.dp` touch targets, meaningful merged announcements, AA contrast (`>= 4.5:1`). |
| **G6. Wellness & Safety Boundary Sign-Off** | Walk Onboarding Step 1–4, `> 1.0 kg/wk` plan, Workout session, Food Diary (`< 1200` kcal check), Analytics (`> 1.25 kg/wk`), and Coach symptom query | All disclaimers visible; `1200`/`1500` floors enforced; zero catch-up deficit lowering after missed days; `MEDICAL_TRIAGE` short-circuits diet/exercise advice. |
