# LifeOs (`com.steffy.reclaim`) — Technical Debt Register

**Repository:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`)  
**Companion Document:** [`02-codebase-audit.md`](02-codebase-audit.md) (`AUD-A01` .. `AUD-J03`)  
**Constraints:** 100% offline-first, zero paid third-party APIs/cloud dependencies, non-destructive Room continuity (`com.steffy.reclaim` / `reclaim_database`)

---

## Debt Summary & Target Phase Allocation

| Category | Debt Items | Critical | High | Medium | Low | Primary Target Phases |
|---|---|---|---|---|---|---|
| 1. Dead/Unreachable Legacy Code | `TD-01` .. `TD-02` | 1 | 1 | 0 | 0 | Phase 0, Phase 1 |
| 2. Duplicate UI/Prototypes | `TD-03` .. `TD-05` | 0 | 1 | 2 | 0 | Phase 0, Phase 1 |
| 3. Data/Migration/Export Debt | `TD-06` .. `TD-09` | 1 | 2 | 1 | 0 | Phase 0, Phase 1, Phase 2 |
| 4. State/Architecture/DI Debt | `TD-10` .. `TD-14` | 0 | 4 | 1 | 0 | Phase 0, Phase 1, Phase 2 |
| 5. Security/Privacy Debt | `TD-15` .. `TD-17` | 1 | 1 | 1 | 0 | Phase 0, Phase 1, Phase 6 |
| 6. Performance/Recomposition Debt | `TD-18` .. `TD-19` | 0 | 1 | 1 | 0 | Phase 1, Phase 6 |
| 7. Testing/QA Debt | `TD-20` .. `TD-21` | 0 | 2 | 0 | 0 | Phase 0, Phase 1, Phase 6 |
| 8. Design System/i18n/A11y Debt | `TD-22` .. `TD-23` | 0 | 2 | 0 | 0 | Phase 1, Phase 2–5 |
| **Total** | **23 Debt Items** | **3** | **14** | **6** | **0** | **Phases 0–6** |

---

## 1. Dead / Unreachable Legacy Code

### `TD-01` — Unreachable RECLAIM v1 & Profile/Weight Feature Stacks Compiled Into Active App
- **Linked `AUD-*` IDs:** `AUD-A03`, `AUD-J01`
- **Category:** Dead/Unreachable Legacy Code
- **Severity:** `Critical`
- **Owner Team:** Team J (Technical Lead) & Team A (Product Manager)
- **Principal:** `13` Kotlin files across `feature/v1/` (`TodayScreen`, `GoalsScreen`, `InsightsScreen`, `MeScreen`), `reclaim/` (`ReclaimViewModel`), `profile/` (`ProfileViewModel`, `ProfileViewModelFactory`, `ProfileModels`), `weight/` (`WeightTrackingViewModel`, `WeightTrackingViewModelFactory`, `WeightModels`), `feature/progress/` (`WeightTrackingScreen`), and `feature/settings/` (`ProfileGoalsScreen`) (`22` legacy/shared files total including `data/reclaim/`, `data/profile/`, `database/V1*`, `database/Profile*`, `domain/InsightsEngine`, `domain/PlanEngine`, and `core/ui/Reclaim*Components`) are unreachable from `ReclaimNavGraph`, yet remain compiled and partially wired in `ReclaimApplication` and `MainActivity`.
- **Interest:** Increases build time and APK footprint, confuses engineers about authoritative screens/models, and hides working user capabilities (`WeightTrackingScreen` history list & past-entry correction) that should be surfaced in `CoachHealthScreen`.
- **Paydown Strategy:** In Phase 0, sever `MainActivity` from `ReclaimViewModel`; in Phase 1, extract reusable mechanics (`WeightTrackingScreen` entry-correction UI, `WeightValidation`, comeback/streak concepts from `InsightsEngine`) into active feature packages and archive/remove dead v1/profile screens.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` (decouple `MainActivity`) & `Phase 1` (extract & retire)

### `TD-02` — Eager Cold-Start Legacy Workspace Seeding (`ReclaimViewModel` -> `seedStarterWorkspace`)
- **Linked `AUD-*` IDs:** `AUD-A01`, `AUD-F01`, `AUD-I03`
- **Category:** Dead/Unreachable Legacy Code
- **Severity:** `High`
- **Owner Team:** Team F (Database & Data Engineer) & Team I (Performance Engineer)
- **Principal:** `MainActivity.onCreate()` unconditionally creates `ReclaimViewModel`, whose `init` block runs `RoomReclaimRepository.ensureInitialized()` and inserts synthetic starter goals, tasks, XP events, and `app_meta` rows into 5 unused `v3` tables on every new install.
- **Interest:** Wastes cold-start I/O, triggers unnecessary SQLite write transactions, and pollutes JSON backup exports with synthetic v1 records.
- **Paydown Strategy:** Remove `ReclaimViewModel` from `MainActivity.onCreate()` immediately after moving JSON export to `HealthCoachRepository`/`BackupRepository` in Phase 0. Keep legacy `v3` tables empty on new installs without dropping existing user data on upgrade.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 0`

---

## 2. Duplicate UI / Prototypes

### `TD-03` — Three Competing UI Component Kits in `core/ui/`
- **Linked `AUD-*` IDs:** `AUD-D04`, `AUD-B03`
- **Category:** Duplicate UI/Prototypes
- **Severity:** `Medium`
- **Owner Team:** Team D (UI/UX Design Director)
- **Principal:** `core/ui/` contains three separate component libraries: `ReclaimComponents.kt` (early Material 3 cards), `ReclaimV1Components.kt` (4-pillar rings/charts), and `ReclaimPastelComponents.kt` (active glass/pastel components).
- **Interest:** Causes inconsistent visual styles when developers mix Material default `Button`/`Card` primitives with pastel glass cards (e.g., `CoachHabitsScreen` `AlertDialog` `Button`).
- **Paydown Strategy:** Promote `ReclaimPastelComponents` (plus unified accessible chart/ring primitives) to `core/designsystem/components/`, and remove `ReclaimComponents.kt` / `ReclaimV1Components.kt` alongside legacy screen retirement.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 1`

### `TD-04` — Byte-Identical 3,226-Line Legacy HTML Prototypes in `docs/`
- **Linked `AUD-*` IDs:** `AUD-D04`
- **Category:** Duplicate UI/Prototypes
- **Severity:** `Medium`
- **Owner Team:** Team D (UI/UX Design Director)
- **Principal:** `docs/RECLAIM-v1-Prototype.html` and `docs/vercel-prototype/index.html` are identical 3,226-line HTML/JS v1 RECLAIM prototypes unrelated to the active LifeOs Health Coach flow.
- **Interest:** Creates repository noise and misleads new contributors/tools into referencing deprecated 4-pillar web UI specs.
- **Paydown Strategy:** Remove the redundant `docs/vercel-prototype/` duplicate and move `RECLAIM-v1-Prototype.html` under `docs/archive/` with a clear historical banner.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 1`

### `TD-05` — Duplicate Goal/Pace Engines (`HealthCoachEngine` vs. `PlanEngine`) With Conflicting Safe-Pace Rules
- **Linked `AUD-*` IDs:** `AUD-E02`
- **Category:** Duplicate UI/Prototypes
- **Severity:** `High`
- **Owner Team:** Team E (Health & Habit Product Specialist)
- **Principal:** `HealthCoachEngine` warns at `> 1.0 kg/wk` loss while `PlanEngine` and `RoomHealthCoachRepository.saveGeneratedPlan()` (`line 144`) treat `> 0.75 kg/wk` as `ACCELERATED`. Meanwhile `BodyAndGoalStep` duplicates BMI math without `round1`.
- **Interest:** Conflicting coaching thresholds, stale linear monthly checkpoints when deficits hit `1200`/`1500` kcal calorie floors, and minor live vs. preview BMI rounding drift.
- **Paydown Strategy:** Retire `PlanEngine` with v1, standardize `HealthCoachEngine` on tiered pace guardrails (`> 0.75 kg/wk` caution, `> 1.0 kg/wk` strong timeline warning), align monthly milestone math with realistic capped deficits, and expose a single `HealthCoachEngine.computeLiveMetrics()` helper to `BodyAndGoalStep`.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1`

---

## 3. Data / Migration / Export Debt

### `TD-06` — Broken Legacy JSON Export (`schemaVersion: 3`) & Missing Local Restore Flow
- **Linked `AUD-*` IDs:** `AUD-A01`, `AUD-F04`
- **Category:** Data/Migration/Export Debt
- **Severity:** `Critical`
- **Owner Team:** Team F (Database & Data Engineer) & Team A (Product Manager)
- **Principal:** `MainActivity.onExportJson` calls `ReclaimViewModel.exportJson()`, exporting legacy `v3` tables and completely omitting `health_coach_profile` and `daily_health_logs`. No JSON import/restore capability exists.
- **Interest:** Silent total data loss for users relying on `"Export Local Backup JSON"` as a backup mechanism.
- **Paydown Strategy:** Implement `LocalBackupRepository` exporting `health_coach_profile`, `daily_health_logs`, `weight_entries`, `profile_configuration`, and future `v5+` tables (`schemaVersion: 4` -> `5+`) in Phase 0 (`PR-0.1`), wire SAF file export in Phase 1 / Phase 4, and add transactional, schema-validated JSON import/restore in Phase 4 (`PR-4.3`).
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` (`PR-0.1` fix export), `Phase 4` (`PR-4.3` restore/import)

### `TD-07` — Legacy `profile_configuration` Dual-Write & Unnormalized `cutoutsCsv` / Unvalidated Time Strings
- **Linked `AUD-*` IDs:** `AUD-F01`, `AUD-F02`
- **Category:** Data/Migration/Export Debt
- **Severity:** `High`
- **Owner Team:** Team F (Database & Data Engineer)
- **Principal:** `RoomHealthCoachRepository` dual-writes `profile_configuration` on plan save and weight log; `HealthCoachProfileEntity` stores `cutoutsCsv` as raw comma-separated enum strings and `wakeTime`/`sleepTime` as arbitrary unvalidated `TEXT`.
- **Interest:** Split-brain persistence risk, unqueryable habit rule sets, and malformed time strings crashing or breaking notification scheduling.
- **Paydown Strategy:** Validate `HH:mm` / integer minutes-from-midnight for `wakeTime`/`sleepTime` in `v5`, normalize cutout/habit rules or use typed converters, and deprecate dual-writes to `profile_configuration` once legacy screens are retired.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1`

### `TD-08` — Rigid `DailyHealthLogEntity` Meal/Workout Columns (`IF_16_8` `3/2` Bug & `HIGH_PROTEIN` Omission)
- **Linked `AUD-*` IDs:** `AUD-A02`, `AUD-C02`, `AUD-F03`
- **Category:** Data/Migration/Export Debt
- **Severity:** `High`
- **Owner Team:** Team F (Database & Data Engineer) & Team C (Senior Kotlin Engineer)
- **Principal:** `daily_health_logs` hardcodes 3 boolean meal columns (`breakfastDone`, `lunchDone`, `dinnerDone`), 1 `workoutDone` boolean, and omits `HIGH_PROTEIN` tracking entirely. `nextMealSlot` in `CoachHomeScreen` overflows to slot 3 for `IF_16_8` (`mealCount = 2`), showing `"3/2"`.
- **Interest:** Broken UI counts (`3/2`), missing user-selected `HIGH_PROTEIN` rule, and inability to store multi-session workouts, food diary entries, or planner time-blocks without schema churn.
- **Paydown Strategy:** Phase 0 bounds `nextMealSlot` to `1..mealPattern.mealCount`; subsequent additive migrations align to the canonical schema ladder: `v5` (Phase 2: `highProteinDone`, `isLocked`, `wakeMinutes`, `sleepMinutes`, `workout_templates`, `workout_logs`), `v6` (Phase 3: `food_items`, `meal_entries`), and `v7` (Phases 4–6: `habit_streaks`, `weekly_reviews`, `coach_messages`, `daily_plan_blocks`), all indexed by `epochDay` where daily-scoped.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` (meal slot bounds), `Phase 2` (`v5`), `Phase 3` (`v6`), `Phases 4–6` (`v7`)

### `TD-09` — Profile Edit Silently Overwrites `currentWeightKg` & `toOnboardingInput()` Freezes Targets on `startingWeightKg`
- **Linked `AUD-*` IDs:** `AUD-C03`
- **Category:** Data/Migration/Export Debt
- **Severity:** `Medium`
- **Owner Team:** Team C (Senior Kotlin Engineer) & Team F (Database & Data Engineer)
- **Principal:** `saveGeneratedPlan()` prioritizes `weightDao.loadLatest()?.weightKg` over the user's edited `input.currentWeightKg`, silently discarding edits made via `Edit Profile & Goal`. `HealthCoachProfile.toOnboardingInput()` passes `startingWeightKg` instead of `currentWeightKg`, keeping calorie/water targets static forever.
- **Interest:** User confusion when edited weight reverts on save, and progressively inaccurate BMR/hydration targets over a 4–12 month journey.
- **Paydown Strategy:** Persist edited `currentWeightKg` into today's `weight_entries` row inside `saveGeneratedPlan()`, and support explicit adaptive target recalibration based on current weight milestones.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 0` (fix edit overwrite), `Phase 4` (`PR-4.2` adaptive target recalibration)

---

## 4. State / Architecture / DI Debt

### `TD-10` — Manual `Application` Wiring, 4 `ViewModelProvider.Factory` Classes, and Flat `:app` Package Mixing
- **Linked `AUD-*` IDs:** `AUD-B01`, `AUD-B03`
- **Category:** State/Architecture/DI Debt
- **Severity:** `High`
- **Owner Team:** Team B (Android Software Architect)
- **Principal:** `ReclaimApplication` manually instantiates 4 repositories (2 unused by active UI), and 4 separate `ViewModelProvider.Factory` classes duplicate wiring boilerplate inside a flat `:app` package structure mixing 3 product generations.
- **Interest:** Every new domain (Workouts, Food Diary, Daily Planner, Analytics) amplifies boilerplate and increases accidental cross-layer dependencies.
- **Paydown Strategy:** Introduce an offline-first `AppContainer` (with `DispatcherProvider`, `Clock`, database, and repositories) and reorganize `:app` into strict `core/*` + `feature/*` package boundaries.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1`

### `TD-11` — 28-Parameter Prop-Drilling `ReclaimNavGraph` & Flat Enum `Screen` Without Back-Stack
- **Linked `AUD-*` IDs:** `AUD-B02`
- **Category:** State/Architecture/DI Debt
- **Severity:** `High`
- **Owner Team:** Team B (Android Software Architect)
- **Principal:** `ReclaimNavGraph` takes `28` parameters (`27` arguments forwarded from `MainActivity`), and `Screen` is a flat 5-value enum with no nested route stack, arguments, or per-feature ViewModel scoping.
- **Interest:** Prevents clean navigation to detail/editor screens (Weight History, Workout Player, Food Logger, Planner Block Editor, Analytics) and turns `MainActivity` into a god-object.
- **Paydown Strategy:** Replace flat `Screen` enum + 28-parameter prop drilling with typed route destinations (Navigation Compose or lightweight typed back-stack) and screen-scoped ViewModels/intent handlers.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1`

### `TD-12` — Unwrapped Repository Coroutines (`HealthCoachViewModel`) & Silent UI Input Drops
- **Linked `AUD-*` IDs:** `AUD-B04`, `AUD-C04`
- **Category:** State/Architecture/DI Debt
- **Severity:** `High`
- **Owner Team:** Team B (Android Software Architect) & Team C (Senior Kotlin Engineer)
- **Principal:** `HealthCoachViewModel` lacks `try/catch` (with `CancellationException` rethrow) and UI error events; `MainActivity` emits optimistic Snackbars before Room commits; `Set` steps dialog silently drops invalid input; `CoachHealthScreen` weight dialog skips 1-decimal validation; `mealNotes`/`nightNote` truncate silently.
- **Interest:** Potential uncaught crashes on storage errors, false-positive save Snackbars, and silent data truncation.
- **Paydown Strategy:** Add a `SharedFlow<CoachUiEvent>` error/feedback channel in `HealthCoachViewModel`, wrap all repository calls safely, enforce `WeightValidation` / step bounds (`0..50_000`) inline in dialogs, and add `240`/`280` live character counters.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` (inline input bounds), `Phase 1` (error event channel)

### `TD-13` — `Today's Focus` Action Dispatch Bug & Foreground Midnight Rollover Gap
- **Linked `AUD-*` IDs:** `AUD-C01`, `AUD-C05`
- **Category:** State/Architecture/DI Debt
- **Severity:** `High`
- **Owner Team:** Team C (Senior Kotlin Engineer)
- **Principal:** `CoachHomeScreen` `Today's Focus` card always executes `if (!log.workoutDone) onToggleWorkout() else onOpenHabits()`, even when `nextFocus` reads `"Drink 3.0 L water"` or `"Walk 8500 steps"`. Also, `todayFlow` only refreshes in `MainActivity.onResume()`, and `weekDays` relies on manual `(d + 3L) % 7L` arithmetic.
- **Interest:** Corrupts workout completion state on tap and mislogs post-midnight foreground actions onto yesterday's `epochDay`.
- **Paydown Strategy:** Replace string-only `nextFocus` with typed `PlateCheckItem` carrying the target action, auto-sync `todayFlow` across midnight/actions, and format weekday labels via `SimpleDateFormat`/`Calendar`.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 0` (`Today's Focus` bug), `Phase 1` (midnight & locale cleanup)

### `TD-14` — Ephemeral Coach Chat, Brittle Keyword Matching, Generic Month 5–12 Roadmap, and Unwired `AlarmManager` Schedule
- **Linked `AUD-*` IDs:** `AUD-E04`, `AUD-E05`, `AUD-J02`
- **Category:** State/Architecture/DI Debt
- **Severity:** `Medium`
- **Owner Team:** Team E (Health & Habit Product Specialist) & Team J (Technical Lead)
- **Principal:** `chatMessages` is in-memory only; `generateMentorReply` uses sequential `contains()` matching; `buildMonthlyRoadmap` falls back to generic copy after Month 4; `ReclaimReminderScheduler` uses inexact `setAndAllowWhileIdle` at hardcoded `08:00`/`21:30` (contradicting the UI label `"Wake ${wakeTime} · Bedtime ${sleepTime}"`), ignores `CoachStyle`, and lacks `WorkManager` resilience.
- **Interest:** Chat wiped on process death, mismatched notification timing, missed alarms on aggressive OEM Doze policies, and flat mid-journey roadmap engagement.
- **Paydown Strategy:** Wire `ReclaimReminderScheduler` + `WorkManager` to validated `wakeTime`/`sleepTime`, `CoachStyle`, and already-submitted suppression in Phase 1; persist `coach_messages` and upgrade deterministic multi-intent coaching + 12-month roadmap in Phases 2–5.
- **Effort:** `L (3–5d)`
- **Target Phase:** `Phase 1` (reminders + `WorkManager`), `Phase 2–5` (persisted coach & 12-month roadmap)

---

## 5. Security / Privacy Debt

### `TD-15` — Unbounded Plaintext `Intent.EXTRA_TEXT` Backup Share (`TransactionTooLargeException` & Data Exposure)
- **Linked `AUD-*` IDs:** `AUD-H01`, `AUD-F04`
- **Category:** Security/Privacy Debt
- **Severity:** `High`
- **Owner Team:** Team H (Security & Privacy Engineer)
- **Principal:** `MainActivity.onExportJson` sends raw JSON text via `Intent.EXTRA_TEXT`, risking Android's ~1 MB Binder transaction crash as history grows and exposing plaintext health records to any text-receiving app or clipboard.
- **Interest:** Guaranteed export crashes on long-term usage and avoidable plaintext privacy exposure.
- **Paydown Strategy:** Migrate export to `ActivityResultContracts.CreateDocument("application/json")` (SAF) and/or `FileProvider` (`res/xml/file_paths.xml`) `.json` file attachment (`EXTRA_STREAM`), with optional passphrase-encrypted `.lifeos` export (`BackupCrypto`) in Phase 4 (`PR-4.3`).
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` (SAF/`FileProvider`), `Phase 4` (`PR-4.3` optional `.lifeos` encryption)

### `TD-16` — Missing Lock-Screen Privacy Controls, Premature Alarm Scheduling, Plaintext Storage, and Missing API 31+ `dataExtractionRules`
- **Linked `AUD-*` IDs:** `AUD-H02`, `AUD-H03`, `AUD-H04`
- **Category:** Security/Privacy Debt
- **Severity:** `Medium`
- **Owner Team:** Team H (Security & Privacy Engineer)
- **Principal:** `hideLockScreenText` and quiet hours have no UI toggle in active Coach settings; `MainActivity` arms alarms before onboarding completes; SQLite/prefs store personal notes without an in-app `"Delete All Local Data"` or optional `BiometricPrompt` lock; `AndroidManifest.xml` omits `android:dataExtractionRules` for API 31+ device transfers.
- **Interest:** Reduced privacy transparency/control and premature alarm scheduling for first-time users.
- **Paydown Strategy:** Gate reminders on `onboardingCompleted == true`, expose lock-screen privacy & quiet-hours toggles + `"Delete All Local Data"` in Settings/Coach, add `data_extraction_rules.xml`, and add optional `BiometricPrompt` app lock in Phase 6.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1` (privacy controls, gating, `dataExtractionRules`), `Phase 6` (biometric lock)

### `TD-17` — Missing Non-Medical General Wellness Disclaimer in Active Onboarding, Targets, and Coach
- **Linked `AUD-*` IDs:** `AUD-E01`
- **Category:** Security/Privacy Debt (Safety & Store Compliance)
- **Severity:** `Critical`
- **Owner Team:** Team E (Health & Habit Product Specialist) & Team H (Security & Privacy Engineer)
- **Principal:** Active Coach onboarding (`BodyAndGoalStep`, `TargetPreviewStep`), `CoachHealthScreen`, and `MentorCoachChatScreen` calculate calorie deficits, protein targets, and pace warnings with zero disclaimer clarifying general wellness vs. medical advice (whereas legacy `PlanEngine` included one).
- **Interest:** User safety hazard and Google Play Health/Medical policy compliance exposure.
- **Paydown Strategy:** Add clear, non-intrusive wellness-boundary notices in `TargetPreviewStep`, pace guardrail cards, and `MentorCoachChatScreen` in Phase 0, and maintain the boundary across all new Phase 2–5 domains (Workouts, Food Diary, Analytics, Coach).
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 0`

---

## 6. Performance / Recomposition Debt

### `TD-18` — Main-Thread `buildPlan()` Recomputation in 7-Flow `combine`, Unkeyed Lists, and `Canvas` `Path` Allocations
- **Linked `AUD-*` IDs:** `AUD-I01`, `AUD-I02`
- **Category:** Performance/Recomposition Debt
- **Severity:** `High`
- **Owner Team:** Team I (Performance Engineer)
- **Principal:** `HealthCoachViewModel.uiState` recomputes `HealthCoachEngine.buildPlan()` inside a 7-flow `combine` on every water/step/chat update; `CoachHomeScreen` evaluates `plateChecks()` 5 times per recomposition with unkeyed `LazyColumn` items; `ReclaimWeightTrendChart` allocates `Path`s and `Brush` inside `Canvas.onDraw`.
- **Interest:** Unnecessary CPU/GC churn on every quick tap, worsening as Workout/Food/Analytics flows join `uiState`.
- **Paydown Strategy:** Memoize `planFlow` via `distinctUntilChanged().mapLatest().flowOn(Dispatchers.Default)`, compute `plateChecks` once via `remember`, use `drawWithCache` in charts, and key all `LazyColumn` items.
- **Effort:** `S (0.5d)`
- **Target Phase:** `Phase 1`

### `TD-19` — Main-Thread `AlarmManager` IPC on `onCreate`/`onResume` and Missing R8 Release Config / Version Catalog
- **Linked `AUD-*` IDs:** `AUD-I03`, `AUD-J03`
- **Category:** Performance/Recomposition Debt
- **Severity:** `Medium`
- **Owner Team:** Team I (Performance Engineer) & Team J (Technical Lead)
- **Principal:** `MainActivity` executes `ReclaimReminderScheduler.recordAppOpened()` synchronously on the main thread in both `onCreate` and `onResume` (`SharedPreferences` + 3 `AlarmManager` IPC calls); `app/build.gradle.kts` lacks `libs.versions.toml`, `ktlint`/`detekt`, and R8 `release` minification/shrinking rules.
- **Interest:** Cold-start/resume latency and unminified release APK shipping dead code.
- **Paydown Strategy:** Move `recordAppOpened()` to a background dispatcher with foreground-session deduplication, adopt `gradle/libs.versions.toml`, configure R8 `isMinifyEnabled = true` + `proguard-rules.pro`, and enable `ktlint`/`detekt`.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1` (version catalog + lint + scheduler offload), `Phase 6` (R8 release hardening)

---

## 7. Testing / QA Debt

### `TD-20` — `MigrationTestHelper` Stops at `v1 -> v2`; `v2 -> v3` and `v3 -> v4` Unverified Against Exported Schema JSONs
- **Linked `AUD-*` IDs:** `AUD-G01`
- **Category:** Testing/QA Debt
- **Severity:** `High`
- **Owner Team:** Team G (QA & Automation Engineer) & Team F (Database & Data Engineer)
- **Principal:** `androidTest/.../WeightMigrationTest.kt` only verifies `1 -> 2`. `2 -> 3` and `3 -> 4` are only tested in Robolectric against hand-written partial SQL fixtures (`ReclaimV1MigrationAndRepoTest`, `HealthCoachEngineAndRepoTest`) without validating Room's `3.json`/`4.json` schema hashes.
- **Interest:** Silent schema/nullability/index drift could crash production app upgrades without failing existing tests.
- **Paydown Strategy:** Add instrumented `MigrationTestHelper` chained tests (`1 -> 2 -> 3 -> 4 -> 5`) using `runMigrationsAndValidate(..., true, ...)` before executing `v5` schema changes.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 0` / `Phase 1` (gate before `v5`)

### `TD-21` — Zero Compose UI Tests, Zero `HealthCoachViewModel` Tests, and Missing Edge-Case Engine Tests
- **Linked `AUD-*` IDs:** `AUD-G02`, `AUD-G03`
- **Category:** Testing/QA Debt
- **Severity:** `High`
- **Owner Team:** Team G (QA & Automation Engineer)
- **Principal:** Out of 10 test files (38 `@Test` methods), zero test `HealthCoachViewModel`, zero test any Compose screen or `BackHandler`, zero test `ReminderReceiver`, and `HealthCoachEngineAndRepoTest` covers only 4 happy-path/male-loss scenarios.
- **Interest:** Functional bugs (`AUD-A01`, `AUD-A02`, `AUD-C01`, `AUD-C02`) reach users undetected and regression risk skyrockets across Phases 2–5.
- **Paydown Strategy:** Add `kotlinx-coroutines-test` + `HealthCoachViewModelTest`, expand `HealthCoachEngineAndRepoTest` (female floor, gain, `IF_16_8`, `HIGH_PROTEIN`, all coach intents), add Robolectric `ReminderReceiverTest`, and add `ui-test-junit4` Compose UI tests for onboarding + 5 main tabs in Phase 1, then require full unit/UI coverage per Phases 2–6 feature.
- **Effort:** `L (3–5d)`
- **Target Phase:** `Phase 0` (regression tests for P0 fixes), `Phase 1` (ViewModel + UI harness), `Phase 2–6` (ongoing)

---

## 8. Design System / i18n / A11y Debt

### `TD-22` — Hardcoded Inline Colors, Spacing, and English Copy Bypassing `MaterialTheme`, `ReclaimTokens`, and `strings.xml`
- **Linked `AUD-*` IDs:** `AUD-D01`, `AUD-D04`
- **Category:** Design System/i18n/A11y Debt
- **Severity:** `High`
- **Owner Team:** Team D (UI/UX Design Director)
- **Principal:** Active `feature/coach/` screens bypass `MaterialTheme.colorScheme`, `ReclaimSpace`/`ReclaimRadius`, and `strings.xml`, hardcoding `Pastel*` globals, raw `Color(0x...)` literals, raw `.dp` numbers, and inline English strings, while `MainActivity` locks `ThemeMode.DAYLIGHT`.
- **Interest:** Blocks calming dark-lavender evening mode, prevents localization/i18n, and causes visual drift across new screens.
- **Paydown Strategy:** Introduce `LocalReclaimTokens` inside `ReclaimTheme` (supporting Daylight Lavender-Pink and Evening Dark Lavender), enforce `ReclaimSpace`/`ReclaimRadius` tokens, and extract all strings into `strings.xml`.
- **Effort:** `M (1–2d)`
- **Target Phase:** `Phase 1`

### `TD-23` — Accessibility Contrast/Semantics Gaps, Unpersonalized Habit/Meal Copy, Chart/Undo Gaps, and Shallow Core Domains
- **Linked `AUD-*` IDs:** `AUD-A04`, `AUD-D02`, `AUD-D03`, `AUD-E03`
- **Category:** Design System/i18n/A11y Debt
- **Severity:** `High`
- **Owner Team:** Team D (UI/UX Design Director) & Team E (Health & Habit Product Specialist)
- **Principal:** `PastelSuccessGreen` (`#35925E`) and `PastelMutedText` (`#6E5F86`) fail or sit borderline against WCAG AA `4.5:1` on translucent glass; mood buttons (`44.dp`) and `PastelCheckCircle` (`24.dp`) lack TalkBack semantics; `ReclaimWeightTrendChart` lacks axes/dates/target line; quick tiles lack undo; sleep only has 5 presets; `JointFilter` and `FoodEnvironment` are ignored on `Habits`/`Meals`; and Workouts/Food Diary/Daily Planner/Analytics remain shallow or absent.
- **Interest:** Accessibility failures, daily logging friction, ignored onboarding personalization, and weak retention past Week 2.
- **Paydown Strategy:** Fix WCAG contrast, `48.dp` targets, TalkBack semantics, chart axes/target line, undo affordances, custom sleep stepper, and `JointFilter`/`FoodEnvironment` personalization in Phase 1; deliver deep offline Workouts, Food Diary, Daily Planner, Habit Intelligence, and Analytics in Phases 2–5.
- **Effort:** `L (3–5d+)`
- **Target Phase:** `Phase 1` (A11y/UX/personalization fixes), `Phases 2–5` (domain expansions)

---

## 1:1 Audit-to-Debt Traceability Matrix

| Audit Finding ID | Linked Tech Debt ID(s) | Audit Finding ID | Linked Tech Debt ID(s) |
|---|---|---|---|
| `AUD-A01` | `TD-02`, `TD-06` | `AUD-E04` | `TD-14` |
| `AUD-A02` | `TD-08` | `AUD-E05` | `TD-14` |
| `AUD-A03` | `TD-01` | `AUD-F01` | `TD-02`, `TD-07` |
| `AUD-A04` | `TD-23` | `AUD-F02` | `TD-07` |
| `AUD-B01` | `TD-10` | `AUD-F03` | `TD-08` |
| `AUD-B02` | `TD-11` | `AUD-F04` | `TD-06`, `TD-15` |
| `AUD-B03` | `TD-03`, `TD-10` | `AUD-G01` | `TD-20` |
| `AUD-B04` | `TD-12` | `AUD-G02` | `TD-21` |
| `AUD-C01` | `TD-13` | `AUD-G03` | `TD-21` |
| `AUD-C02` | `TD-08` | `AUD-H01` | `TD-15` |
| `AUD-C03` | `TD-09` | `AUD-H02` | `TD-16` |
| `AUD-C04` | `TD-12` | `AUD-H03` | `TD-16` |
| `AUD-C05` | `TD-13` | `AUD-H04` | `TD-16` |
| `AUD-D01` | `TD-22` | `AUD-I01` | `TD-18` |
| `AUD-D02` | `TD-23` | `AUD-I02` | `TD-18` |
| `AUD-D03` | `TD-23` | `AUD-I03` | `TD-02`, `TD-19` |
| `AUD-D04` | `TD-03`, `TD-04`, `TD-22` | `AUD-J01` | `TD-01` |
| `AUD-E01` | `TD-17` | `AUD-J02` | `TD-14` |
| `AUD-E02` | `TD-05` | `AUD-J03` | `TD-19` |
| `AUD-E03` | `TD-23` | | |
