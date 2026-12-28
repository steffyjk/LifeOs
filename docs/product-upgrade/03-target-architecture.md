# LifeOs (`com.steffy.reclaim`) — Target Software Architecture & Non-Destructive Migration Strategy

**Prepared by:** Teams B (Android Software Architect), C (Senior Kotlin Engineer), F (Database & Data Engineer), H (Security & Privacy Engineer), I (Performance Engineer), and J (Technical Lead)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`, `namespace = "com.steffy.reclaim"`, `Room version = 4`)  
**Scope & Guardrails:** Analysis-only architecture blueprint (zero source/Gradle/schema edits in this phase). **100% offline-first, zero paid third-party APIs, zero cloud services, zero `INTERNET` permission.**

> **Verification & Build Honesty Notice:** Runtime Gradle execution in this environment is **blocked by sandbox filesystem/native-library restrictions** (`Access is denied` on `gradle-8.9-bin.zip.lck` and `Failed to load native library 'native-platform.dll'`). Pre-existing XML reports under `app/build/test-results/testDebugUnitTest/*.xml` (timestamped `2026-12-28T09:58:49Z..52Z`, prior to commit `8a14386`) record `28` unit/Robolectric tests across `7` suites (`0` failures), and static inspection confirms `10` test files (`38` `@Test` methods). This architecture specifies test targets and verification gates without fabricating test runs.

---

## 1. Architectural Vision & Guiding Principles

LifeOs currently operates as a single-module Compose + Room application (`com.steffy.reclaim`) carrying three partially coupled product generations (`AUD-J01`, `TD-01`):
1. **Active LifeOs Health Coach (`v4`)**: `HealthCoachViewModel`, `HealthCoachEngine`, `RoomHealthCoachRepository`, `feature/coach/*`, `ReclaimPastelComponents`.
2. **Dormant RECLAIM 4-Pillar (`v3`)**: `ReclaimViewModel` (still instantiated in `MainActivity.onCreate` to serve broken `schemaVersion: 3` JSON export and auto-seed `goals`/`tasks`/`xp_events`/`app_meta`, `AUD-A01`, `TD-02`), `PlanEngine`, `InsightsEngine`, `feature/v1/*`.
3. **Dormant Profile & Weight (`v1–v2`)**: `ProfileViewModel`, `WeightTrackingViewModel`, `WeightTrackingScreen`, `ProfileGoalsScreen` (`AUD-A03`).

The target architecture transforms `:app` into a **clean, layered, strictly offline-first modular monolith** that:
- **Preserves Identity & User Data**: Keeps `namespace = "com.steffy.reclaim"`, `applicationId = "com.steffy.reclaim"`, `ReclaimDatabase.DATABASE_NAME = "reclaim_database"`, and performs strictly additive Room migrations (`v4 -> v5 -> v6 -> v7`).
- **Isolates Feature Verticals**: Enforces strict unidirectional dependencies (`feature/* -> core/domain + core/designsystem <- data/*`) so no feature screen can accidentally call legacy `ReclaimViewModel` or bypass repositories.
- **Keeps Everything Deterministic & Local**: Uses pure-Kotlin deterministic engines (Mifflin-St Jeor target math, multi-intent coach NLU, habit/comeback intelligence, moving-average & correlation analytics, workout selector, local nutrition aggregator, capacity-buffered planner) paired with bundled offline JSON/Kotlin catalogs and Android Jetpack libraries (`Compose`, `Navigation Compose`, `Room`, `WorkManager`, `FileProvider`/SAF).

---

## 2. Target Architecture Diagrams

### 2.1 High-Level Layered & Reactive Architecture (ASCII)

```text
+----------------------------------------------------------------------------------------+
| PRESENTATION LAYER (Jetpack Compose + Material 3 + Lifecycle + SavedStateHandle)       |
|                                                                                        |
|  MainActivity (Thin Host)                                                              |
|   └─ ReclaimTheme (LocalReclaimTokens: Daylight Lavender-Pink / Evening Dark Lavender) |
|       └─ ReclaimNavHost (Navigation Compose Type-Safe @Serializable Routes)            |
|           ├─ OnboardingFlow (4-step wizard + Edit Profile + Wellness Disclaimer)       |
|           ├─ Top-Level Tabs: Home | Habits | Health | Coach | Sleep                    |
|           └─ Nested Detail Routes:                                                   |
|               ├─ WeightHistoryRoute (replaces unreachable WeightTrackingScreen)        |
|               ├─ WorkoutLibraryRoute & WorkoutSessionRoute (timer + swap)              |
|               ├─ FoodDiaryRoute & CustomFoodRoute (local portion estimator)            |
|               ├─ DailyPlannerRoute (wake..sleep blocks + capacity buffer)              |
|               ├─ AnalyticsInsightsRoute (7d MA chart + sleep/craving correlations)     |
|               └─ PrivacyBackupRoute (SAF/FileProvider export/import, wipe, biometric)  |
|                                                                                        |
|  Per-Feature ViewModels (HomeVM, HabitsVM, HealthVM, CoachVM, SleepVM,                 |
|                          WorkoutVM, NutritionVM, PlannerVM, AnalyticsVM, BackupVM)     |
|   • StateFlow<@Immutable UiState> (derived via distinctUntilChanged + Default disp.)    |
|   • Channel<UiEvent> -> receiveAsFlow() (Snackbars, SAF launch, Navigation)            |
|   • SavedStateHandle (drafts, filters, active workout timer state across process death)|
+-------------------------------------------+--------------------------------------------+
                                            | calls suspend / observes Flow<DomainModel>
                                            v
+----------------------------------------------------------------------------------------+
| DOMAIN LAYER (Pure Kotlin — Zero Android Framework Dependencies, 100% JVM-Testable)    |
|                                                                                        |
|  Deterministic Engines & Use Cases:                                                    |
|   ├─ HealthCoachEngine       (BMR/TDEE, safe floors 1200/1500, unified 0.75/1.0 pace,  |
|   │                           1–12 mo roadmap, PlateCheckItem typed actions)           |
|   ├─ HabitIntelligenceEngine (6/7 resilient streaks, 48h comeback reset, adaptive      |
|   │                           recalibration with anti-compensation guardrails)           |
|   ├─ WorkoutEngine           (JointFilter matching, progression, session state machine)|
|   ├─ NutritionEstimatorEngine(DietPreference + FoodEnvironment swaps, macro rollup)    |
|   ├─ DailyPlannerEngine      (Ported InsightsEngine capacity + 20% buffer + zero-day)  |
|   ├─ AnalyticsEngine         (7d moving average, conditional sleep/adherence rates)    |
|   ├─ OfflineMentorNluEngine  (Weighted multi-intent scorer + medical-triage safety)    |
|   └─ Domain Models & Guards  (AppResult<T, AppError>, ClockProvider, WeightValidation) |
+-------------------------------------------+--------------------------------------------+
                                            | Repository Interfaces (Contracts)
                                            v
+----------------------------------------------------------------------------------------+
| DATA & LOCAL PERSISTENCE LAYER (Offline-Only — Zero Network / Zero Cloud)              |
|                                                                                        |
|  Repositories (AppContainer singletons, injected IoDispatcher):                        |
|   ├─ HealthCoachRepository   (profile, daily_health_logs, atomic weight sync)          |
|   ├─ WorkoutRepository       (local asset catalog + workout_templates + workout_logs)  |
|   ├─ NutritionRepository     (local Indian/global food_items + meal_entries)           |
|   ├─ PlannerRepository       (daily_plan_blocks + capacity settings)                   |
|   ├─ CoachChatRepository     (coach_messages history + clear/prune)                    |
|   ├─ BackupRepository        (Versioned JSON v4/v5 export & transactional restore)     |
|   └─ PreferencesStore        (AppPrefs / DataStore or encrypted SharedPrefs: reminders,|
|                               hideLockScreenText, themeMode, biometric lock flag)      |
|                                                                                        |
|  Room Database: ReclaimDatabase (DATABASE_NAME = "reclaim_database", v4 -> v5 -> v6->7)|
|   ├─ Active v4 tables: health_coach_profile, daily_health_logs, weight_entries         |
|   ├─ New v5–v7 tables: coach_messages, workout_templates, workout_logs,                |
|   │                    food_items, meal_entries, daily_plan_blocks, habit_streaks,     |
|   │                    weekly_reviews                                                  |
|   └─ Preserved legacy v1–v3 tables (read-only/export-preserved, no auto-seeding):      |
|      profile_configuration, goals, tasks, xp_events, mirror_entries, app_meta          |
|                                                                                        |
|  Bundled Assets (app/src/main/assets/catalogs/*.json) + SAF / FileProvider             |
+-------------------------------------------+--------------------------------------------+
                                            ^
                                            | reads wake/sleep/submission status
+-------------------------------------------+--------------------------------------------+
| PLATFORM & BACKGROUND LAYER (AndroidX WorkManager + AlarmManager + Security)           |
|                                                                                        |
|   ├─ ReminderOrchestrator (onboardingCompleted gate, wakeTime/sleepTime, CoachStyle)   |
|   ├─ AlarmManager (setWindow / optional exact) + ReminderSyncWorker (WorkManager)      |
|   ├─ ReminderReceiver (BOOT_COMPLETED, TIMEZONE_CHANGED, TIME_SET, MY_PACKAGE_REPLACED)|
|   ├─ BackupCrypto (Optional PBKDF2WithHmacSHA256 + AES/GCM/NoPadding, 100% stdlib/JCE) |
|   └─ AppLockHelper (Optional androidx.biometric:biometric device-credential gate)      |
+----------------------------------------------------------------------------------------+
```

### 2.2 Target Component & Data-Flow Diagram (Mermaid)

```mermaid
flowchart LR
    subgraph UI["Presentation (Compose + Material 3)"]
        MA["MainActivity\n(Thin Host)"]
        NAV["ReclaimNavHost\n(Type-Safe Routes)"]
        SCR["Feature Screens\n(Home, Habits, Health, Coach, Sleep,\nWorkouts, Food, Planner, Analytics, Backup)"]
        VM["Feature ViewModels\nStateFlow + Channel + SavedStateHandle"]
        MA --> NAV --> SCR --> VM
    end

    subgraph DOM["Domain (Pure Kotlin, DefaultDispatcher)"]
        HCE["HealthCoachEngine"]
        HIE["HabitIntelligenceEngine"]
        WKE["WorkoutEngine"]
        NUE["NutritionEstimatorEngine"]
        PLE["DailyPlannerEngine"]
        ANE["AnalyticsEngine"]
        NLU["OfflineMentorNluEngine"]
    end

    subgraph DATA["Data & Persistence (IoDispatcher)"]
        REPO["Domain Repositories\n(HealthCoach, Workout, Nutrition,\nPlanner, CoachChat, Backup)"]
        ROOM["ReclaimDatabase (Room v4 -> v5+)\nreclaim_database"]
        ASSETS["Bundled Catalogs\n(foods_v1.json, workouts_v1.json)"]
        SAF["SAF / FileProvider\n(+ Optional AES-GCM)"]
        REPO --> ROOM
        REPO --> ASSETS
        REPO --> SAF
    end

    subgraph BG["Background & Platform"]
        WM["WorkManager\n(ReminderSyncWorker\nWeeklyDigestWorker)"]
        AM["AlarmManager\n+ ReminderReceiver"]
        NOTIF["NotificationManagerCompat\n(hideLockScreenText, CoachStyle)"]
        WM --> AM --> NOTIF
    end

    VM -->|intents & queries| DOM
    VM -->|observe Flow / mutate| REPO
    DOM -->|AppResult| VM
    BG -->|reads profile & today log| REPO
    NOTIF -->|deep-link route| MA
```

---

## 3. Package & Single- vs. Multi-Module Structure

### 3.1 Single `:app` With Strict Package Boundaries vs. Gradle Multi-Module

| Criterion | Single `:app` With Strict Feature/Core Packages **(Recommended Now: Phases 0–5)** | Gradle Multi-Module (`:core:*`, `:feature:*`) **(Optional Later: Phase 6+)** |
|---|---|---|
| **Build & Tooling Overhead** | Minimal. Single `app/build.gradle.kts`, single KSP pass for Room/Serialization, zero inter-module Gradle configuration friction. | Adds 8–12 `build.gradle.kts` files, convention plugins (`build-logic/`), and slower Gradle configuration time for a ~50–100 file app. |
| **Refactoring Velocity (Phases 0–3)** | High. Retiring 20+ legacy files (`TD-01`), splitting `HealthCoachViewModel`, and adding 5 new domains happens rapidly without cross-module API churn. | High friction during schema/domain stabilization when models move between `:core:model`, `:core:database`, and `:feature:*`. |
| **Boundary Enforcement** | Enforced by package conventions + `detekt`/ArchUnit-style import rules (e.g., `feature/*` cannot import `database/*` or `reclaim/*`). | Enforced by Gradle `implementation(project(...))` visibility at compile time. |
| **Incremental Build Scaling** | Fast enough up to ~150–200 Kotlin files with KSP incremental processing. | Beneficial once codebase exceeds ~250+ files or multiple parallel feature teams work simultaneously. |
| **Recommendation** | **Adopt Single `:app` with strict `core/` + `feature/` package boundaries immediately** (`AUD-B03`, `TD-10`), aligning packages 1:1 with future Gradle modules so a Phase 6+ split is mechanical if ever needed. | Defer Gradle module extraction until Phase 6+ (or never, if the team remains small and builds stay under 30s). |

### 3.2 Recommended `:app` Directory Tree (Existing + New Domains)

```text
app/src/main/java/com/steffy/reclaim/
├── ReclaimApplication.kt                  # Hosts offline AppContainer
├── MainActivity.kt                        # Thin edge-to-edge host + SAF/Permission launchers + AppLock gate
│
├── core/
│   ├── di/
│   │   ├── AppContainer.kt                # Manual DI root + ViewModel factory registry
│   │   └── DispatcherProvider.kt          # Main / IO / Default dispatchers + ClockProvider
│   ├── common/
│   │   ├── AppResult.kt                   # Sealed AppResult<T, AppError> + safeSuspendCall
│   │   └── DateTimeUtils.kt               # Locale-aware weekday formatters, HH:mm <-> minutes, EpochDay
│   ├── database/
│   │   ├── ReclaimDatabase.kt             # DATABASE_NAME = "reclaim_database", v4 -> v5 -> v6 -> v7
│   │   ├── Migrations.kt                  # MIGRATION_1_2 .. MIGRATION_6_7 (all additive, non-destructive)
│   │   ├── Converters.kt                  # Room @TypeConverters (enums/sets if needed)
│   │   ├── entity/
│   │   │   ├── HealthCoachEntities.kt     # HealthCoachProfileEntity, DailyHealthLogEntity (+v5 cols)
│   │   │   ├── WeightEntryEntity.kt       # weight_entries (v2+)
│   │   │   ├── CoachMessageEntity.kt      # coach_messages (v7)
│   │   │   ├── WorkoutEntities.kt         # workout_templates, workout_logs (v5)
│   │   │   ├── NutritionEntities.kt       # food_items, meal_entries (v6)
│   │   │   ├── PlannerEntities.kt         # daily_plan_blocks (v7)
│   │   │   ├── HabitIntelEntities.kt      # habit_streaks, weekly_reviews (v7)
│   │   │   └── LegacyEntities.kt          # ProfileEntity, GoalEntity, TaskEntity, XpEventEntity,
│   │   │                                  # MirrorEntryEntity, AppMetaEntity (preserved schema-only)
│   │   └── dao/
│   │       ├── HealthCoachDao.kt
│   │       ├── WeightDao.kt
│   │       ├── CoachMessageDao.kt
│   │       ├── WorkoutDao.kt
│   │       ├── NutritionDao.kt
│   │       ├── PlannerDao.kt
│   │       ├── HabitIntelDao.kt
│   │       └── LegacyReadDao.kt           # Read-only export/audit access to legacy tables (no seeding)
│   ├── designsystem/
│   │   ├── theme/
│   │   │   ├── Color.kt                   # WCAG-verified pastel tokens + Evening Dark Lavender tokens
│   │   │   ├── ReclaimTokens.kt           # LocalReclaimTokens (surface, glass, status, spacing, radius)
│   │   │   ├── Type.kt                    # Material 3 typography scale
│   │   │   └── Theme.kt                   # ReclaimTheme(themeMode = DAYLIGHT | EVENING_DARK)
│   │   └── components/
│   │       ├── ReclaimPastelComponents.kt # GlassCard, GradientButton, PillChip, MascotSprite, ProgressBar
│   │       ├── ReclaimCharts.kt           # Cached Canvas WeightTrendChart (axes, 7d MA, target) & SleepBars
│   │       └── WellnessDisclaimerBanner.kt# Reusable non-medical wellness framing banner
│   ├── domain/
│   │   ├── HealthCoachEngine.kt           # Unified 0.75/1.0 pace, PlateCheckItem, 1–12mo roadmap
│   │   ├── HabitIntelligenceEngine.kt     # 6/7 resilient streaks, 48h comeback, adaptive recalibration
│   │   ├── WorkoutEngine.kt               # JointFilter selection, timer state, progression rules
│   │   ├── NutritionEstimatorEngine.kt    # Local food portion math, DietPreference/FoodEnvironment swaps
│   │   ├── DailyPlannerEngine.kt          # Ported capacity/buffer/Zero-Day engine (from PlanEngine/InsightsEngine)
│   │   ├── AnalyticsEngine.kt             # 7-day moving average, sleep-vs-adherence correlations
│   │   └── OfflineMentorNluEngine.kt      # Weighted multi-intent NLU + medical triage guardrails
│   ├── data/
│   │   ├── HealthCoachRepository.kt
│   │   ├── WorkoutRepository.kt
│   │   ├── NutritionRepository.kt
│   │   ├── PlannerRepository.kt
│   │   ├── CoachChatRepository.kt
│   │   ├── BackupRepository.kt            # Schema-versioned JSON v4..v7 export + validated import
│   │   ├── PreferencesStore.kt            # Reminder config, hideLockScreenText, themeMode, appLockEnabled
│   │   └── catalog/
│   │       ├── LocalFoodCatalogSeeder.kt  # Loads assets/catalogs/foods_v1.json on first open
│   │       └── LocalWorkoutCatalogSeeder.kt# Loads assets/catalogs/workouts_v1.json on first open
│   ├── notifications/
│   │   ├── ReclaimReminderScheduler.kt    # Background-offloaded scheduler, onboarding gate, wake/sleep times
│   │   ├── ReminderSchedule.kt            # Pure Kotlin trigger/quiet-hours/CoachStyle copy logic
│   │   ├── ReminderReceiver.kt            # BOOT_COMPLETED, TIMEZONE_CHANGED, TIME_SET, MY_PACKAGE_REPLACED
│   │   └── ReminderSyncWorker.kt          # WorkManager periodic alarm-integrity & weekly digest worker
│   └── security/
│       ├── BackupCrypto.kt                # Optional PBKDF2WithHmacSHA256 + AES/GCM/NoPadding
│       └── AppLockHelper.kt               # Optional androidx.biometric:biometric device-credential lock
│
├── navigation/
│   ├── Route.kt                           # @Serializable typed routes (Tabs + Nested Detail routes)
│   └── ReclaimNavHost.kt                  # NavHost + BottomBar visibility + BackHandler + deep links
│
└── feature/
    ├── onboarding/                        # HealthOnboardingScreens + OnboardingViewModel
    ├── home/                              # CoachHomeScreen + HomeViewModel (comeback banner, focus fix)
    ├── habits/                            # CoachHabitsScreen + HabitsViewModel (HIGH_PROTEIN, undo, validation)
    ├── health/                            # CoachHealthScreen + WeightHistoryScreen + HealthViewModel
    ├── workouts/                          # WorkoutLibraryScreen + WorkoutSessionScreen + WorkoutViewModel
    ├── nutrition/                         # FoodDiaryScreen + FoodSearchSheet + CustomFoodDialog + NutritionViewModel
    ├── planner/                           # DailyPlannerScreen + BlockEditorSheet + PlannerViewModel
    ├── analytics/                         # AnalyticsInsightsScreen + AnalyticsViewModel
    ├── coach/                             # MentorCoachChatScreen + CoachViewModel (persisted chat + action chips)
    ├── sleep/                             # CoachSleepAndCheckInScreen + SleepViewModel (custom stepper + lock)
    └── settings/                          # PrivacyBackupScreen + BackupViewModel (SAF export/import, wipe)
```

*(Note on legacy retirement: During Phase 0–1, `ReclaimViewModel`, `ProfileViewModel`, `WeightTrackingViewModel`, `feature/v1/*`, `ProfileGoalsScreen`, `ReclaimComponents.kt`, and `ReclaimV1Components.kt` are phased out after extracting `WeightTrackingScreen`'s history/edit UI into `feature/health/WeightHistoryScreen` and `InsightsEngine`'s capacity/comeback math into `DailyPlannerEngine` / `HabitIntelligenceEngine` (`TD-01`, `TD-03`, `TD-05`).)*

---

## 4. Layer & Module Responsibilities

| Layer | Allowed Dependencies | Forbidden Dependencies | Key Responsibilities |
|---|---|---|---|
| **Presentation (`feature/*`, `navigation/*`)** | `core/domain` (models/use-cases), `core/designsystem`, `core/common`, AndroidX Compose/Lifecycle | `core/database` (`Entity`, `Dao`, `SupportSQLiteDatabase`), `android.content.SharedPreferences` directly, legacy `reclaim/*` | Render `@Immutable` state, emit user intents, observe `Channel` one-off events, host `SavedStateHandle` drafts, enforce inline input validation & TalkBack semantics. |
| **Domain (`core/domain/*`)** | Kotlin stdlib, `kotlinx.coroutines` (`Flow` if use-cases), `@Immutable` annotation (or pure Kotlin data classes mapped in UI) | `android.*` (`Context`, `Intent`, `SharedPreferences`), `androidx.room.*`, `org.json.*` | Pure deterministic calculations, clinical-boundary guardrails, validation rules (`WeightValidation`, `HH:mm` parser), NLU intent scoring, streak/correlation algorithms. |
| **Data (`core/data/*`, `core/database/*`)** | `core/domain`, `core/common`, `core/security`, `androidx.room`, Android `AssetManager`/`ContentResolver` | `androidx.compose.*`, `ViewModel`, `Activity` | Room DAOs & transactions (`withTransaction`), domain-to-entity mapping, catalog seeding from bundled assets, atomic `weight_entries` + `health_coach_profile` updates, SAF/FileProvider backup I/O. |
| **Design System (`core/designsystem/*`)** | Compose UI/Material 3, `core/common` | `core/database`, `core/data`, feature ViewModels | Canonical pastel gradient/glass cards, `LocalReclaimTokens`, WCAG AA colors, `ReclaimSpace`/`ReclaimRadius`, `drawWithCache` charts, `WellnessDisclaimerBanner`. |
| **Platform / Background (`core/notifications/*`, `core/security/*`)** | `core/data` (read-only/repository interfaces), `core/domain` (`ReminderSchedule`), AndroidX `WorkManager`, `Biometric` | Direct Compose UI imports | `AlarmManager` + `WorkManager` hybrid scheduling, `BOOT_COMPLETED` / timezone recovery, `POST_NOTIFICATIONS` checks, `FileProvider` URI sharing, optional AES-GCM & `BiometricPrompt`. |

---

## 5. Unidirectional Data Flow (UDF) & State Management

### 5.1 Solving Current State & Performance Bottlenecks (`AUD-B04`, `AUD-C05`, `AUD-E04`, `AUD-I01`, `TD-12`, `TD-13`, `TD-14`, `TD-18`)

Currently, `HealthCoachViewModel` (`HealthCoachViewModel.kt:94-135`) combines **7** upstream flows into a single `HealthCoachUiState`, recomputing `HealthCoachEngine.buildPlan(it.toOnboardingInput())` on every tap (`+250ml` water, `+1k` steps, onboarding typing, chat prompt), holding `chatMessages` in volatile memory (`line 72`), offering zero `try/catch` or error event channel, and relying on `MainActivity.onResume()` for `todayFlow` rollover.

The target UDF pattern fixes all five defects:

1. **Feature-Scoped ViewModels (No God-ViewModel):**
   Instead of one `HealthCoachViewModel` owning onboarding, home, habits, health, workouts, food diary, planner, sleep, coach chat, and backups, each top-level tab/feature owns a focused ViewModel (`HomeViewModel`, `HabitsViewModel`, `HealthViewModel`, `CoachViewModel`, `SleepViewModel`, `WorkoutViewModel`, `NutritionViewModel`, `PlannerViewModel`, `AnalyticsViewModel`, `OnboardingViewModel`, `BackupViewModel`).
   - Shared read streams (`profileFlow`, `todayLogFlow`) are exposed by `HealthCoachRepository` as hot/shared cold-to-state flows or observed independently by each active screen's ViewModel while it is on the back stack.

2. **Memoized Plan & Analytics Pipelines (Fixing `AUD-I01` / `TD-18`):**
   Heavy deterministic calculations never execute inside a multi-flow `combine` on the main thread:
   ```kotlin
   // Derived independently; only recalculates when profile fields actually change, on DefaultDispatcher
   private val planFlow: Flow<GeneratedHealthPlan?> =
       coachRepository.observeProfile()
           .distinctUntilChanged()
           .mapLatest { profile ->
               profile?.let { HealthCoachEngine.buildPlan(it.toAdaptiveInput()) }
           }
           .flowOn(dispatchers.default)
   ```
   Similarly, 7-day moving averages and habit correlations in `AnalyticsViewModel` use `distinctUntilChanged().mapLatest { ... }.flowOn(dispatchers.default)`.

3. **Process-Death Survival via `SavedStateHandle` + Room:**
   - **Persisted State in Room**: `coach_messages` (`AUD-E04`), active workout logs, food diary entries, and planner blocks live in Room—never in-memory `MutableStateFlow`s.
   - **Transient Drafts in `SavedStateHandle`**: `OnboardingViewModel` stores `OnboardingStep`, `isEditing`, and `HealthOnboardingDraft` keys in `SavedStateHandle` (using `@Parcelize` or `kotlinx-serialization` JSON string) so rotating or backgrounding mid-onboarding never loses user input. `WorkoutViewModel` persists `activeSessionId` and `timerStartedAtElapsedMs` in `SavedStateHandle` / `workout_logs` so an ongoing workout timer survives process kill.

4. **One-Off UI Events via `Channel<UiEvent>` (`AUD-B04`, `TD-12`):**
   Replace optimistic Snackbars in `MainActivity.kt:154-165` with a buffered `Channel<UiEvent>(Channel.BUFFERED)` exposed as `events: Flow<UiEvent> = _events.receiveAsFlow()`:
   - Every repository write runs inside `safeSuspendCall { ... }` catching non-cancellation `Throwable`s (`if (e is CancellationException) throw e`), emitting `UiEvent.ShowSnackbar(messageRes)` **only after Room transaction commit succeeds**, or `UiEvent.ShowError(AppError)` on failure.

5. **Automatic Midnight Rollover (`AUD-C05`, `TD-13`):**
   Replace manual `MainActivity.onResume()`-only `refreshToday()` with a shared `EpochDayTicker` in `AppContainer`:
   - Emits `ProfileDates.todayEpochDay()` on launch, on `ProcessLifecycleOwner` `ON_START`, on `Intent.ACTION_DATE_CHANGED` / `ACTION_TIME_CHANGED` broadcast, and checks `currentEpochDay()` before every mutating repository action so late-night foreground sessions never log post-midnight taps onto yesterday's `epochDay`.

6. **Strict `@Immutable` UI Models:**
   Every `*UiState` and nested UI item (`PlateCheckUiItem`, `MealSlotUiItem`, `WeightChartPoint`, `CoachMessageUiItem`) is annotated `@Immutable` using `List` / `Set` / `Map` read-only snapshots (no `MutableList` or `ArrayList` mutations exposed to Compose) so the Compose compiler skips unchanged subtrees.

---

## 6. Type-Safe Navigation Architecture

### 6.1 Migrating From `Screen` Enum + 28-Parameter Prop Drilling (`AUD-B02`, `TD-11`)

`Screen.kt` (5 flat enum entries) and `ReclaimNavGraph.kt` (receiving **28** parameters/lambdas at `ReclaimNavGraph.kt:42–69`, passed as **27** arguments from `MainActivity.kt:99–167`) cannot support detail screens (`WeightHistoryRoute`, `WorkoutSessionRoute`, `FoodDiaryRoute`, `PlannerRoute`, `AnalyticsInsightsRoute`, `PrivacyBackupRoute`) or nested back stacks.

**Target Solution:** Adopt **Jetpack Navigation Compose (`androidx.navigation:navigation-compose`) with Kotlin Serialization (`kotlinx-serialization-json`)** — 100% free, official AndroidX, zero reflection, and offline-safe.

### 6.2 Typed Route Hierarchy

```kotlin
package com.steffy.reclaim.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    // Gate / Modal Wizard
    @Serializable data class Onboarding(val isEditMode: Boolean = false) : Route

    // 5 Primary Bottom-Bar Destinations (preserving existing bottom-bar ergonomics)
    @Serializable data object Home : Route
    @Serializable data object Habits : Route
    @Serializable data object Health : Route
    @Serializable data object Coach : Route
    @Serializable data object Sleep : Route

    // Nested Detail / Expansion Routes (Bottom Bar hidden; standard system Back pops stack)
    @Serializable data object WeightHistory : Route
    @Serializable data object WorkoutLibrary : Route
    @Serializable data class WorkoutSession(val templateId: String, val epochDay: Long) : Route
    @Serializable data class FoodDiary(val epochDay: Long, val initialSlot: Int? = null) : Route
    @Serializable data class DailyPlanner(val epochDay: Long) : Route
    @Serializable data object AnalyticsInsights : Route
    @Serializable data object PrivacyBackup : Route
}
```

### 6.3 Preserving Bottom Bar, Single-Top Tab Behavior & `BackHandler` Semantics
- **Top-Level Tabs (`Home`, `Habits`, `Health`, `Coach`, `Sleep`)**:
  - Bottom `NavigationBar` renders **only** when `currentDestination` matches one of the 5 top-level `Route`s and `!isOnboardingOpen` (preserving `ReclaimNavGraph.kt:71`).
  - Tapping a bottom tab uses `navController.navigate(tabRoute) { popUpTo<Route.Home> { saveState = true }; launchSingleTop = true; restoreState = true }`, preserving scroll position per tab and returning to `Home` before exiting on system Back (`MainActivity.kt:89-97`).
- **Onboarding & Edit Gate**:
  - When `profile == null || !profile.onboardingCompleted`, start destination / redirect locks onto `Route.Onboarding(isEditMode = false)` with back stack cleared.
  - When `isEditMode = true`, system Back pops back to `Route.Coach` (or `Route.PrivacyBackup`) cleanly without needing custom `MainActivity` `BackHandler` state flags.
- **Zero 28-Parameter Prop Drilling**:
  - Each `composable<Route.*>` block retrieves its own feature ViewModel via `viewModel(factory = appContainer.viewModelFactory)` and passes only `(state, onAction)` + `onNavigate(Route)` lambdas—cutting `MainActivity.kt` from 171 lines of callback plumbing to ~60 lines.

---

## 7. Room Database Architecture & Non-Destructive Migration Strategy (`v4 -> v5 -> v6 -> v7`)

### 7.1 Continuity Guarantees (Non-Negotiable)
- **Package & Application ID:** `namespace = "com.steffy.reclaim"`, `applicationId = "com.steffy.reclaim"`.
- **Database Name:** `ReclaimDatabase.DATABASE_NAME = "reclaim_database"`.
- **Zero `fallbackToDestructiveMigration()`**: Never enabled. Every version bump ships an explicit `Migration(from, to)` verified against exported `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/*.json`.
- **Preservation of Existing `v1–v4` Tables:**
  - **Active Core Tables (`v4`)**: `health_coach_profile`, `daily_health_logs`, `weight_entries`.
  - **Synced/Shared Table (`v1+`)**: `profile_configuration` — kept intact in schema; dual-writes from `RoomHealthCoachRepository` (`AUD-F01`, `TD-07`) are **stopped** once no active screen reads `profile_configuration` (data remains readable for any user backup audit).
  - **Legacy `v3` Tables (`goals`, `tasks`, `xp_events`, `mirror_entries`, `app_meta`)**: Preserved intact in SQLite (`CREATE TABLE` untouched, **no `DROP TABLE`**) so existing users who used v1 RECLAIM never lose historical rows; however, eager cold-start `seedStarterWorkspace()` (`AUD-A01`, `TD-02`) is removed immediately in Phase 0 so new installs keep those tables empty, and a read-only `LegacyReadDao` allows `BackupRepository` to preserve any non-empty legacy rows in backups.

### 7.2 Phased Additive Room Schema Evolution

Splitting schema growth into clean incremental versions matches the phased delivery roadmap and keeps each `Migration` small, testable, and reversible at code review before release:

| Version | Target Phase | Additive Schema Changes (`MIGRATION_x_y`) | Solves Audit / Debt IDs |
|---|---|---|---|
| **`v4` (Current)** | Phase 0 (Code-only fixes, no DB bump needed) | Fix `Today's Focus` dispatch, bound `IF_16_8` `nextMealSlot`, fix `editProfile` `currentWeightKg` overwrite, fix JSON export (`v4` payload), stop `ReclaimViewModel` seeding. | `AUD-A01`, `AUD-C01`, `AUD-C02`, `AUD-C03`, `TD-02`, `TD-06`, `TD-09` |
| **`v5`** | Phase 2 (`MIGRATION_4_5`: Core Schema Hygiene + Workouts) | **1. `ALTER TABLE daily_health_logs ADD COLUMN highProteinDone INTEGER NOT NULL DEFAULT 0`** (`AUD-A02`)<br>**2. `ALTER TABLE daily_health_logs ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0`** (makes `"Submit Day & Lock Score"` real, `AUD-D03`)<br>**3. `ALTER TABLE health_coach_profile ADD COLUMN wakeMinutes INTEGER NOT NULL DEFAULT 420`** (`07:00`) & **`ADD COLUMN sleepMinutes INTEGER NOT NULL DEFAULT 1380`** (`23:00`) backfilled cleanly (`AUD-F02`)<br>**4. `CREATE TABLE workout_templates`** (`id TEXT PK`, `title TEXT`, `category TEXT`, `jointFilter TEXT`, `activityLevel TEXT`, `durationMin INTEGER`, `stepsJson TEXT`, `isCustom INTEGER`)<br>**5. `CREATE TABLE workout_logs`** (`id TEXT PK`, `epochDay INTEGER`, `templateId TEXT`, `title TEXT`, `durationMin INTEGER`, `completedSets INTEGER`, `jointFilter TEXT`, `perceivedEffort INTEGER`, `completedAt INTEGER`; index on `epochDay`) | `AUD-A02`, `AUD-A04`, `AUD-D03`, `AUD-E03`, `AUD-F02`, `AUD-F03`, `TD-07`, `TD-08`, `TD-23` |
| **`v6`** | Phase 3 (`MIGRATION_5_6`: Meal & Food Diary) | **1. `CREATE TABLE food_items`** (`id TEXT PK`, `name TEXT`, `dietType TEXT`, `environmentTag TEXT`, `servingLabel TEXT`, `caloriesKcal INTEGER`, `proteinG REAL`, `carbsG REAL`, `fatG REAL`, `isCustom INTEGER`; index on `name`, `dietType`)<br>**2. `CREATE TABLE meal_entries`** (`id TEXT PK`, `epochDay INTEGER`, `mealSlot INTEGER`, `slotLabel TEXT`, `foodItemId TEXT`, `foodName TEXT`, `servings REAL`, `caloriesKcal INTEGER`, `proteinG REAL`, `loggedAt INTEGER`; index on `(epochDay, mealSlot)`) | `AUD-A04`, `AUD-E03`, `AUD-F03`, `TD-08`, `TD-23` |
| **`v7`** | Phases 4–6 (`MIGRATION_6_7`: Habit Intelligence, Analytics, Offline Coach & Daily Planner) | **1. `CREATE TABLE habit_streaks`** (`id INTEGER PK`, `currentStreakDays INTEGER`, `bestStreakDays INTEGER`, `currentWeekOnPlate INTEGER`, `lastActiveEpochDay INTEGER`, `comebackActive INTEGER`, `lastRecalibratedWeightKg REAL`)<br>**2. `CREATE TABLE weekly_reviews`** (`weekStartEpochDay INTEGER PK`, `onPlateDays INTEGER`, `avgSleepHours REAL`, `avgSteps INTEGER`, `weightDeltaKg REAL`, `sleepCravingCorrelation TEXT`, `generatedAt INTEGER`)<br>**3. `CREATE TABLE coach_messages`** (`id TEXT PK`, `epochDay INTEGER`, `fromCoach INTEGER`, `text TEXT`, `intentTag TEXT`, `actionRoute TEXT`, `createdAt INTEGER`; index on `createdAt`) (`AUD-E04`)<br>**4. `CREATE TABLE daily_plan_blocks`** (`id TEXT PK`, `epochDay INTEGER`, `title TEXT`, `category TEXT`, `startMinutes INTEGER`, `durationMin INTEGER`, `status TEXT`, `linkedHabitKey TEXT`, `sortOrder INTEGER`; index on `epochDay`) | `AUD-A04`, `AUD-E04`, `AUD-E05`, `AUD-F03`, `TD-14`, `TD-23` |

### 7.3 SQLite Migration Safety Rules & Backfill Details
- **`NOT NULL` Columns on Existing Tables**: Every `ALTER TABLE ... ADD COLUMN` specifies an explicit SQL `DEFAULT` (`0`, `420`, `1380`) so existing `v4` rows migrate instantaneously without table rebuilds.
- **Validating `wakeTime` / `sleepTime` During `MIGRATION_4_5`**: Because legacy `health_coach_profile.wakeTime` (`TEXT`) may contain arbitrary user input (`AUD-C04`, `AUD-F02`), `MIGRATION_4_5` adds `wakeMinutes INTEGER NOT NULL DEFAULT 420` and `sleepMinutes INTEGER NOT NULL DEFAULT 1380`, then runs a safe cursor read in `migrate()` to parse valid `HH:mm` rows (`0..23:0..59`) into exact minute integers and normalize `wakeTime`/`sleepTime` strings back to `"HH:mm"` (preserving `420`/`1380` if unparseable).
- **Pre-Packaged Seed Catalogs (Workouts & Foods)**: Bundled JSON files in `app/src/main/assets/catalogs/foods_v1.json` (~200 Indian/global items) and `workouts_v1.json` (~50 joint-safe & standard routines) are seeded idempotently via `OnConflictStrategy.IGNORE` inside `RoomDatabase.Callback` / repository `ensureSeeded()` with a catalog version key in `PreferencesStore`—allowing future app updates to insert new catalog items without touching user-created custom foods/templates (`isCustom = 1`).

### 7.4 Versioned Local JSON Backup & Validated Restore (`v4` -> `v5`–`v7`)
Replacing the broken `schemaVersion: 3` exporter (`AUD-A01`, `AUD-F04`, `TD-06`):
- **Backup Envelope (`schemaVersion: 4` in Phase 0, stepping to `5..7` as `v5..v7` tables land; backward-compatible reader for `v3..v7`)**:
  ```json
  {
    "schemaVersion": 7,
    "appId": "com.steffy.reclaim",
    "exportedAtEpochMs": 1735382400000,
    "healthCoachProfile": { ... },
    "dailyHealthLogs": [ ... ],
    "weightEntries": [ ... ],
    "workoutTemplatesCustom": [ ... ],
    "workoutLogs": [ ... ],
    "foodItemsCustom": [ ... ],
    "mealEntries": [ ... ],
    "habitStreaks": { ... },
    "weeklyReviews": [ ... ],
    "coachMessages": [ ... ],
    "dailyPlanBlocks": [ ... ],
    "legacyPreserved": { "goals": [], "tasks": [], "mirrorEntries": [] }
  }
  ```
- **Validated Transactional Import (`BackupRepository.importBackupJson`)**:
  1. Parse JSON with `kotlinx-serialization-json` (strict size cap, e.g., `<= 25 MB`, unknown keys ignored safely).
  2. Validate `appId == "com.steffy.reclaim"`, `schemaVersion in 3..7`, numeric bounds (`age in 16..80`, `heightCm in 120.0..230.0`, `weightKg in 30.0..300.0`, `epochDay > 0`).
  3. Execute inside `database.withTransaction { ... }`: either all validated tables restore atomically (creating an automatic rollback snapshot in memory/transaction if any insert fails) or zero rows change.
  4. Re-sync `ReminderOrchestrator` after restore completes.

---

## 8. Dependency Injection Recommendation

Evaluating strictly **100% free, offline-compatible** DI options to resolve `AUD-B01` and `TD-10`:

| Criterion | Manual `AppContainer` (`ReclaimApplication`) **(Recommended)** | Hilt (`dagger-hilt-android`) | Koin (`koin-android`) |
|---|---|---|---|
| **Cost / Offline / Open-Source** | 100% free, zero external dependencies | Free (Google/Apache 2.0), KSP plugin required | Free (Apache 2.0), extra runtime lib |
| **Build-Time & KSP Overhead** | **Zero** added annotation processing; instant incremental builds | Significant KSP code-gen overhead + Kotlin/AGP version coupling | Minimal build impact (runtime DSL) |
| **Runtime Safety** | **Compile-time safe** constructor wiring inside `DefaultAppContainer` | Compile-time safe via Dagger graph | Runtime graph resolution (errors surface at runtime unless `checkModules` test runs) |
| **Testability** | Inject `FakeAppContainer` / `TestDispatcherProvider` / `FakeClock` directly into ViewModels & Repositories | Requires `@HiltAndroidTest` / test rules in Robolectric & instrumented tests | Requires `startKoin` / `stopKoin` test lifecycle discipline |
| **Scale Fit for `:app`** | Ideal for ~10–15 repositories & ~10 ViewModels in a single `:app` module | Over-engineered for a single-module offline app with ~10 ViewModels | Unnecessary indirection when constructor injection is explicit in 1 file |

**Concrete Recommendation:** Use **Manual Constructor Injection via `AppContainer` + `DispatcherProvider` + a single `ReclaimViewModelFactory` (using Compose `viewModel(factory = ...)` / `CreationExtras` for `SavedStateHandle`)**.
- `ReclaimApplication` initializes `val container: AppContainer by lazy { DefaultAppContainer(this) }` (lazy avoids blocking `Application.onCreate()` before first frame).
- `DefaultAppContainer` exposes `DispatcherProvider`, `ClockProvider`, `ReclaimDatabase`, `PreferencesStore`, `ReminderOrchestrator`, all repository interfaces, and `viewModelFactory: ViewModelProvider.Factory` (mapping `ViewModel` classes cleanly with `createSavedStateHandle()`).
- Zero new annotation processors, zero reflection, zero build-speed regression, and trivial constructor mocking in JVM unit tests.

---

## 9. Background Processing & Notifications

Solving `AUD-E04`, `AUD-H02`, `AUD-I03`, `AUD-J02`, `TD-14`, `TD-16`, and `TD-19`:

### 9.1 Hybrid `WorkManager` + `AlarmManager` Architecture

| Component | Role | Why Hybrid? |
|---|---|---|
| **`AlarmManager` (`setWindow` default; optional exact)** | Fires user-facing Morning Check-In, Evening Check-In, and 48h Comeback nudges at user-configured `wakeMinutes` / `sleepMinutes` offsets (`ReminderSchedule`). | Provides responsive wall-clock delivery without forcing `SCHEDULE_EXACT_ALARM` permission on Android 12+ (`API 31+`) or `USE_EXACT_ALARM` (Play Store restricted to alarm/calendar apps). Uses `setWindow(RTC_WAKEUP, triggerMillis, 15 * 60_000L, pi)` by default, or `setExactAndAllowWhileIdle` only if user explicitly opts in and `canScheduleExactAlarms()` is true. |
| **`WorkManager` (`androidx.work:work-runtime-ktx`)** | Runs (1) **`ReminderSyncWorker`** every 24h (`PeriodicWorkRequest` + `ExistingPeriodicWorkPolicy.KEEP`) to heal cancelled alarms on aggressive OEMs (Xiaomi/Samsung/OnePlus) and (2) **`WeeklyDigestWorker`** offline rollup for `weekly_reviews` & streak checks. | `WorkManager` persists across app kills and reboots via `JobScheduler`, guaranteeing alarms are re-armed even if `AlarmManager` pending intents were cleared by OEM battery savers. |
| **`ReminderReceiver` (BroadcastReceiver)** | Listens for `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`, `MY_PACKAGE_REPLACED`, and the 3 `REMINDER_*` actions. Uses `goAsync()` + coroutine on `IoDispatcher` before calling `finish()`. | Ensures schedule shifts immediately on timezone travel or app update without blocking the main broadcast thread. |

### 9.2 Behavioral, Privacy & Performance Fixes in Scheduling
1. **Onboarding Completion Gate (`AUD-H02`, `TD-16`)**: `ReminderOrchestrator.syncOnAppForeground()` checks `profile?.onboardingCompleted == true` before arming any alarm. First-time users who have not finished onboarding receive zero background alarms.
2. **Honoring `wakeTime` / `sleepTime` & `CoachStyle` (`AUD-E04`, `AUD-J02`)**:
   - Morning nudge fires at `wakeMinutes + 30 min` (clamped out of quiet hours); Evening nudge fires at `sleepMinutes - 60 min` (defaulting to `07:30` / `22:00` for `07:00`/`23:00`).
   - Notification copy maps directly from `CoachStyle` (`DIRECT` vs. `CALM`) rather than legacy `MentorTone`, and `MentorCoachChatScreen` displays the exact computed reminder times.
3. **Already-Submitted Suppression**: Before posting `EVENING_MIRROR`, `ReminderReceiver` (via `goAsync()`) queries `HealthCoachDao.loadLogForDay(today)` and skips the notification if `log?.submittedAt != null`.
4. **Lock-Screen Privacy (`AUD-H02`)**: Restore `"Hide sensitive text on lock screen"` (`hideLockScreenText`, default `true`) and `"Quiet Hours"` toggles in `Coach` / `PrivacyBackupScreen`.
5. **Main-Thread IPC Offload (`AUD-I03`, `TD-19`)**: Remove synchronous `ReclaimReminderScheduler.recordAppOpened()` calls from `MainActivity.onCreate` and `onResume`; run once per foreground session on `IoDispatcher`.

---

## 10. Error Handling, Security/Privacy & Performance Architecture

### 10.1 Typed Error Handling (`AUD-B04`, `TD-12`)
```kotlin
sealed interface AppError {
    data class Validation(val field: String, val messageRes: Int) : AppError
    data class StorageWrite(val cause: Throwable) : AppError
    data class BackupCorrupt(val reason: String) : AppError
    data class BackupDecryptionFailed(val reason: String) : AppError
    data object NotFound : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}
```
- All repository write/import/export methods return `AppResult<T>` (or run inside `safeSuspendCall` that rethrows `CancellationException` and wraps `SQLiteException`/`IOException`).
- ViewModels never swallow failures or emit pre-commit success Snackbars.

### 10.2 Security & Privacy Architecture (`AUD-H01..H04`, `TD-15..17`)
- **Zero `INTERNET` Permission**: `AndroidManifest.xml` continues to declare only `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, and optional `USE_BIOMETRIC` (if Phase 6 app-lock is enabled).
- **Android 12+ Extraction Rules (`AUD-H04`, `TD-16`)**: Add `res/xml/data_extraction_rules.xml` (`<cloud-backup>` disabling all domains, `<device-transfer>` explicitly excluded for local-only sovereignty) and `res/xml/backup_rules.xml`, referenced in `AndroidManifest.xml`.
- **Safe File Export (`AUD-H01`, `TD-15`)**:
  - Primary export: `ActivityResultContracts.CreateDocument("application/json")` (Storage Access Framework) writing directly to user-chosen storage—zero `TransactionTooLargeException`, zero clipboard exposure, zero extra permissions.
  - Secondary share: `FileProvider` (`androidx.core.content.FileProvider` + `res/xml/file_paths.xml` scoped to `cache-path` `backups/`) sharing a `.json` or `.lifeos` file URI via `Intent.EXTRA_STREAM` + `FLAG_GRANT_READ_URI_PERMISSION`, deleting temp cache files afterward.
- **Optional Passphrase-Encrypted Local Backup (Phase 4 `PR-4.3`, 100% Free, Standard JCA)**:
  - Uses standard Android/Java crypto (`SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")`, `120_000` iterations, `16`-byte `SecureRandom` salt, `256`-bit key, `Cipher.getInstance("AES/GCM/NoPadding")`, `12`-byte IV) packaged into a versioned `.lifeos` JSON/binary envelope—zero external crypto SDKs or paid libraries.
- **Full Data Wipe & Optional App Lock (`AUD-H03`, `TD-16`)**:
  - `"Delete All Local Data"` inside `PrivacyBackupScreen` executes `database.clearAllTables()`, clears `PreferencesStore`, cancels all `AlarmManager`/`WorkManager` jobs, and resets navigation to `Route.Onboarding()`.
  - Optional Phase 6 `"App Lock"` uses `androidx.biometric:biometric` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) gated in `MainActivity` without storing custom PINs.
- **Medical vs. Wellness Guardrail Enforcement (`AUD-E01`, `AUD-E02`, `TD-17`)**:
  - Non-medical disclaimer component (`WellnessDisclaimerBanner`) enforced in `TargetPreviewStep`, `CoachHealthScreen`, `WorkoutLibraryScreen`, `FoodDiaryScreen`, `AnalyticsInsightsScreen`, and `MentorCoachChatScreen`.
  - `HealthCoachEngine` & `HabitIntelligenceEngine` enforce `1500 kcal` (Male) / `1200 kcal` (Female) floors, unified `> 0.75 kg/wk` caution + `> 1.0 kg/wk` warning, anti-compensation rule (never cut calories further to "make up" for missed days), and deterministic medical-symptom triage in `OfflineMentorNluEngine`.

### 10.3 Performance & Compose Stability Discipline (`AUD-I01..I03`, `TD-18`, `TD-19`)
- **Coroutine Dispatchers**: All Room queries, file/SAF I/O, JSON serialization, crypto, and `AlarmManager`/`SharedPreferences` IPC execute on `IoDispatcher`; all plan generation, NLU scoring, moving averages, and correlation statistics execute on `DefaultDispatcher`.
- **Compose Recomposition Hygiene**:
  - Compute derived UI lists (`plateChecks`, `weekOnPlate`, `weekSteps`) inside `remember(log, profile)` or in the ViewModel (`@Immutable` UI models)—never 5x per recomposition (`CoachHomeScreen` `AUD-I02`).
  - Cache `Path` and `Brush` inside `Modifier.drawWithCache { ... }` in `ReclaimWeightTrendChart` and sleep/macro charts (`AUD-I02`).
  - Provide stable `key = { it.id }` / `contentType = { ... }` on every `LazyColumn` / `LazyRow`.
  - Hoist static color lists (`moodBgs`) and `Regex`/`DateTimeFormatter` instances to `private val` / `companion object`.
- **Release Optimization (`AUD-J03`, `TD-19`)**: Enable `isMinifyEnabled = true`, `isShrinkResources = true`, and tested `proguard-rules.pro` (keeping `@Serializable` routes, Room entities, and `Backup` models) in `release` buildType.

---

## 11. Testing Architecture & Engineering Standards

### 11.1 Multi-Tier Offline Verification Pyramid

| Test Tier | Frameworks (100% Free / Open Source) | Location & Scope | Mandatory Gate Rules |
|---|---|---|---|
| **1. Pure JVM Unit Tests** | `junit:4.13.2`, `kotlinx-coroutines-test`, `app.cash.turbine:turbine` | `app/src/test/.../domain/`, `feature/*/*ViewModelTest` | Cover 100% of deterministic engines (`HealthCoachEngine` male/female/gain/loss/1–12mo, `HabitIntelligenceEngine`, `WorkoutEngine`, `NutritionEstimatorEngine`, `DailyPlannerEngine`, `AnalyticsEngine`, `OfflineMentorNluEngine` triage & intents) + every ViewModel using `FakeRepository` + `TestDispatcherProvider`. |
| **2. Robolectric Platform & Receiver Tests** | `org.robolectric:robolectric:4.14.1`, `androidx.work:work-testing` | `app/src/test/.../notifications/`, `data/`, `security/` | Verify `ReminderReceiver` (`BOOT_COMPLETED`, timezone change, quiet hours, submitted-day suppression), `ReminderSyncWorker`, `BackupRepository` (`v3`/`v4`/`v5` round-trip + malformed JSON rejection), and `BackupCrypto` PBKDF2/AES-GCM round-trip. |
| **3. Room Schema & Chained Migration Tests** | `androidx.room:room-testing:2.6.1` (`MigrationTestHelper`), `androidx.test.ext:junit` | `app/src/androidTest/.../database/ReclaimMigrationTest.kt` | **Mandatory (`AUD-G01`, `TD-20`):** Validate `1 -> 2 -> 3 -> 4 -> 5 -> 6 -> 7` using `runMigrationsAndValidate(..., validateDroppedTables = true, ...)` against `app/schemas/com.steffy.reclaim.database.ReclaimDatabase/*.json`, inserting realistic pre-migration rows and asserting zero data loss. |
| **4. Compose UI & Accessibility Tests** | `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` | `app/src/androidTest/.../ui/` (or Robolectric Compose tests) | Cover Onboarding Steps 1–4, `IF_16_8` 2-meal cap, `HIGH_PROTEIN` cutout toggle, `Today's Focus` action accuracy, `WeightHistory` edit, Workout session timer, Food diary logging, and `BackHandler` navigation (`AUD-G02`, `TD-21`). |

### 11.2 Kotlin, Compose, Room & Build Standards (`AUD-J03`, `TD-19`)
- **Gradle Version Catalog (`gradle/libs.versions.toml`)**: Centralize all dependencies (`compose-bom`, `navigation-compose`, `kotlinx-serialization-json`, `room`, `work-runtime-ktx`, `coroutines-test`, `turbine`, `ui-test-junit4`).
- **Static Quality Gates**: Configure `ktlint` / `detekt` + Android Lint (`abortOnError = true` for `NewApi`, `MissingTranslation`, `HardcodedText` warnings on `feature/`).
- **Compose Coding Rules**:
  - Zero raw `Color(0x...)` or hardcoded English strings in `feature/*` composables (`AUD-D01`, `TD-22`); read `LocalReclaimTokens.current` and `stringResource(R.string.*)`.
  - Minimum `48.dp` touch target (`Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)`) and `semantics(mergeDescendants = true)` on all custom interactive surfaces (`AUD-D02`, `TD-23`).
  - No `ViewModel` instances passed below route-level screen composables (stateless inner composables accept `(state, onAction)` for `@Preview` and UI testing).
- **Room Coding Rules**:
  - Every new table requires a schema export (`exportSchema = true`), an explicit `Migration`, and an index on query keys (`epochDay`, `recordedAt`, `createdAt`).
  - Multi-table writes must execute inside `database.withTransaction { ... }`.
  - Never expose raw `Entity` classes outside `core/database` and `core/data`.
