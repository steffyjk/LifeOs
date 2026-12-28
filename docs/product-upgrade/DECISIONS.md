# LifeOs (`com.steffy.reclaim`) — Architecture & Product Decision Records (`DECISIONS.md`)

**Prepared by:** Teams A (Product Manager), B (Android Software Architect), F (Database & Data Engineer), H (Security & Privacy Engineer), and J (Technical Lead)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`)  
**Companion Documents:** [`01-product-assessment.md`](01-product-assessment.md), [`02-codebase-audit.md`](02-codebase-audit.md), [`03-target-architecture.md`](03-target-architecture.md), [`07-technical-debt.md`](07-technical-debt.md)

> **Compliance Mandate:** Every decision recorded below strictly enforces **100% offline-first operation**, **zero paid third-party APIs or cloud services**, **non-destructive Room continuity** (`com.steffy.reclaim` / `reclaim_database`), and **explicit general-wellness vs. medical-advice boundaries**.

---

## Decision Index

| ID | Title | Type | Status |
|---|---|---|---|
| `ADR-001` | Preserve Android Namespace (`com.steffy.reclaim`) and Room Database (`reclaim_database`) | Architecture | Accepted |
| `ADR-002` | Single `:app` Module With Strict Package-by-Feature Boundaries Over Early Gradle Multi-Module Split | Architecture | Accepted |
| `ADR-003` | Manual Offline `AppContainer` + `DispatcherProvider` Over Hilt or Koin | Architecture | Accepted |
| `ADR-004` | Type-Safe Navigation Compose (`kotlinx-serialization-json`) Over Manual `Screen` Enum + Prop Drilling | Architecture | Accepted |
| `ADR-005` | 100% Offline Deterministic Domain Engines & Local Asset Catalogs Over Any Cloud / LLM / Nutrition API | Architecture | Accepted |
| `ADR-006` | Non-Destructive Additive Room Migrations (`v4 -> v5 -> v6 -> v7`) & Legacy Table Preservation | Architecture | Accepted |
| `ADR-007` | Hybrid `WorkManager` + `AlarmManager` (`setWindow`) Scheduling Without Mandatory `SCHEDULE_EXACT_ALARM` | Architecture | Accepted |
| `ADR-008` | SAF / `FileProvider` + Versioned JSON Backup/Restore (+ Optional PBKDF2/AES-GCM) Replacing `EXTRA_TEXT` | Architecture | Accepted |
| `ADR-009` | Feature-Scoped ViewModels, Memoized Plan Flows, `@Immutable` State & `Channel` Events | Architecture | Accepted |
| `PDR-001` | Medical-vs-General-Wellness Boundary, Unified Pace Guardrails (`0.75 / 1.0 kg/wk`) & Calorie Floors | Product | Accepted |
| `PDR-002` | Major Domain Expansion Prioritization (P0 Core Fixes -> P1 Core Health -> P2 Intelligence -> P3 Planner) | Product | Accepted |
| `PDR-003` | Preserve Lavender-Pink + 5-Expression Mascot Identity With Semantic Tokens & Optional Dark Lavender Mode | Product | Accepted |
| `PDR-004` | Resilient `6/7` Consistency & Anti-Punishment Comeback Rules (No Catch-Up Deficit Compensation) | Product | Accepted |

---

## Architecture Decision Records (ADRs)

### `ADR-001` — Preserve Android Namespace (`com.steffy.reclaim`) and Room Database (`reclaim_database`)
- **Status:** Accepted
- **Context:** Although the user-facing app name is **LifeOs** (`app/src/main/res/values/strings.xml:2`), the Android package, Gradle config (`app/build.gradle.kts:9,13`), Room database (`ReclaimDatabase.DATABASE_NAME = "reclaim_database"`), and exported schema history (`app/schemas/com.steffy.reclaim.database.ReclaimDatabase/1.json..4.json`) all use `com.steffy.reclaim`. Changing `applicationId` or `DATABASE_NAME` would break in-place app updates and orphan existing users' local health data.
- **Options Considered:**
  1. Rename `namespace`, `applicationId`, and `DATABASE_NAME` to `com.steffy.lifeos` / `lifeos_database`.
  2. Keep `namespace = "com.steffy.reclaim"`, `applicationId = "com.steffy.reclaim"`, and `DATABASE_NAME = "reclaim_database"`, while keeping user-facing branding as `LifeOs`.
- **Decision:** Adopt **Option 2**. Preserve `com.steffy.reclaim` (`namespace` and `applicationId`) and `reclaim_database` permanently across all future upgrades.
- **Trade-offs / Consequences:**
  - *Pros:* Seamless in-place APK upgrades (`versionCode` continuity), zero orphaned SQLite files, and intact Room schema history (`1.json..4.json`).
  - *Cons:* Internal Kotlin package names retain `com.steffy.reclaim` despite the `LifeOs` display name (purely internal developer ergonomics, zero user impact).
- **Cross-References:** `AUD-F01`, `AUD-G01`, `AUD-J01`, `TD-20`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — purely local Android/Room packaging decision with zero external services.

---

### `ADR-002` — Single `:app` Module With Strict Package-by-Feature Boundaries Over Early Gradle Multi-Module Split
- **Status:** Accepted
- **Context:** Currently `settings.gradle.kts` has a single `:app` module whose flat packages mix 3 product generations (`reclaim/`, `profile/`, `weight/`, `coach/`, `feature/v1/`, `feature/coach/`), allowing `MainActivity` to accidentally invoke legacy `ReclaimViewModel.exportJson()` (`AUD-A01`, `AUD-B03`, `AUD-J01`).
- **Options Considered:**
  1. Immediately split `:app` into 10+ Gradle subprojects (`:core:database`, `:core:domain`, `:feature:home`, `:feature:workouts`, etc.) with `build-logic` convention plugins.
  2. Keep single `:app` module now and reorganize into strict internal package boundaries (`core/*`, `feature/*`, `navigation/*`) enforced via code review and `detekt` import rules, deferring Gradle module split to Phase 6+ only if scale demands it.
- **Decision:** Adopt **Option 2**. Maintain single `:app` with strict package-by-feature isolation aligned 1:1 with potential future Gradle modules.
- **Trade-offs / Consequences:**
  - *Pros:* Faster refactoring velocity during Phases 0–3 (retiring legacy files, splitting ViewModels, adding 5 domains) without multi-module KSP/Gradle configuration overhead.
  - *Cons:* Package boundaries rely on static lint/`detekt` rules and PR discipline rather than Gradle compile-time `implementation` encapsulation until a later split.
- **Cross-References:** `AUD-B03`, `AUD-J01`, `AUD-J03`, `TD-01`, `TD-10`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — uses standard Gradle + free open-source static rules (`detekt`/`ktlint`).

---

### `ADR-003` — Manual Offline `AppContainer` + `DispatcherProvider` Over Hilt or Koin
- **Status:** Accepted
- **Context:** `ReclaimApplication.kt` currently exposes 4 `lateinit var` repositories wired manually in `MainActivity.kt` across 4 separate `ViewModelProvider.Factory` classes (`AUD-B01`, `TD-10`), with no `DispatcherProvider` or `Clock` injection. Adding 5+ new domain repositories and ViewModels would amplify factory boilerplate.
- **Options Considered:**
  1. **Manual `AppContainer`**: Lazy `DefaultAppContainer` in `ReclaimApplication`, exposing `DispatcherProvider`, `ClockProvider`, repositories, and a single `ReclaimViewModelFactory` (`CreationExtras` / `SavedStateHandle`).
  2. **Hilt (`dagger-hilt-android`)**: Compile-time Dagger code generation via KSP.
  3. **Koin (`koin-android`)**: Runtime service-locator DSL.
- **Decision:** Adopt **Option 1 (Manual `AppContainer`)**.
- **Trade-offs / Consequences:**
  - *Pros:* Zero added annotation-processing overhead, zero Kotlin/AGP version lock-in, compile-time checked wiring in one explicit file, trivial `FakeAppContainer` swapping in JVM unit tests.
  - *Cons:* Adding a new ViewModel requires adding one `when` branch in `ReclaimViewModelFactory` (~3 lines per feature).
- **Cross-References:** `AUD-B01`, `AUD-I01`, `AUD-I03`, `TD-10`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — 100% pure Kotlin, zero external DI framework licenses or build plugins.

---

### `ADR-004` — Type-Safe Navigation Compose (`kotlinx-serialization-json`) Over Manual `Screen` Enum + Prop Drilling
- **Status:** Accepted
- **Context:** `Screen.kt` is a 5-value flat enum and `ReclaimNavGraph.kt` accepts 28 parameters/lambdas (`ReclaimNavGraph.kt:42–69`, passed as 27 arguments in `MainActivity.kt:99–167`) (`AUD-B02`, `TD-11`). There is no back-stack for nested screens (`WeightHistory`, `WorkoutSession`, `FoodDiary`, `DailyPlanner`, `AnalyticsInsights`, `PrivacyBackup`), leaving `WeightTrackingScreen` unreachable (`AUD-A03`).
- **Options Considered:**
  1. Keep manual `Screen` enum + custom `List<Screen>` back-stack state in `MainActivity`.
  2. Adopt **Jetpack Navigation Compose (`navigation-compose`)** with `@Serializable` `Route` classes (`kotlinx-serialization-json`) and per-destination ViewModel scoping.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Eliminates 28-parameter prop drilling, gives native Android back-stack/state-saving per bottom tab (`popUpTo<Route.Home> { saveState = true }`), supports typed route arguments (`epochDay`, `templateId`), and reuses `kotlinx-serialization-json` for Versioned JSON Backup (`ADR-008`) as well!
  - *Cons:* Adds two free official JetBrains/AndroidX dependencies (`navigation-compose`, `kotlinx-serialization-json` + Kotlin serialization plugin).
- **Cross-References:** `AUD-A03`, `AUD-B02`, `TD-01`, `TD-11`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — both `androidx.navigation:navigation-compose` and `org.jetbrains.kotlinx:kotlinx-serialization-json` are free, Apache-2.0, and 100% offline.

---

### `ADR-005` — 100% Offline Deterministic Domain Engines & Local Asset Catalogs Over Any Cloud / LLM / Nutrition API
- **Status:** Accepted
- **Context:** LifeOs's core value proposition and project mandate require zero `INTERNET` permission, zero paid APIs, zero remote LLMs, and zero cloud accounts (`AndroidManifest.xml`, `app/build.gradle.kts`). At the same time, users need smarter coaching (`AUD-E04`), household food calorie/protein estimation (`AUD-A04`), and joint-safe workout routines (`AUD-E03`).
- **Options Considered:**
  1. Integrate third-party nutrition/fitness APIs or cloud LLM chat endpoints (violates project guardrails and offline sovereignty).
  2. Bundle an on-device multi-GB LLM weight file (excessive APK/RAM footprint for `minSdk 24` devices).
  3. Build **pure-Kotlin deterministic engines** (`OfflineMentorNluEngine` weighted multi-intent scorer, `NutritionEstimatorEngine`, `WorkoutEngine`, `AnalyticsEngine`, `HabitIntelligenceEngine`, `DailyPlannerEngine`) backed by **bundled offline JSON catalogs** (`foods_v1.json`, `workouts_v1.json`) in `app/src/main/assets/catalogs/` + user custom entries in Room.
- **Decision:** Adopt **Option 3**.
- **Trade-offs / Consequences:**
  - *Pros:* Sub-millisecond response times, zero API keys or recurring server costs, 100% deterministic & JVM-testable outputs, zero hallucinated medical/dietary advice, and < 500 KB APK size impact for curated JSON catalogs.
  - *Cons:* Food and workout catalogs reflect curated common dishes/exercises rather than an exhaustive barcode database; mitigated by clean user `"Add Custom Food / Routine"` Room creation.
- **Cross-References:** `AUD-A04`, `AUD-E03`, `AUD-E04`, `AUD-E05`, `TD-14`, `TD-23`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — zero network permission, zero external APIs, zero paid SDKs.

---

### `ADR-006` — Non-Destructive Additive Room Migrations (`v4 -> v5 -> v6 -> v7`) & Legacy Table Preservation
- **Status:** Accepted
- **Context:** `ReclaimDatabase` (`version = 4`) contains active tables (`health_coach_profile`, `daily_health_logs`, `weight_entries`), dual-written `profile_configuration`, and 5 unused v3 tables (`goals`, `tasks`, `xp_events`, `mirror_entries`, `app_meta`) currently seeded eagerly by `ReclaimViewModel` (`AUD-F01`, `TD-02`). Furthermore, `HIGH_PROTEIN` lacks a log column (`AUD-A02`), `wakeTime`/`sleepTime` are unvalidated strings (`AUD-F02`), `coach_messages` are unpersisted (`AUD-E04`), and `MigrationTestHelper` currently stops at `v1 -> v2` (`AUD-G01`, `TD-20`).
- **Options Considered:**
  1. Drop legacy `v1–v3` tables immediately via table rebuilds or enable `fallbackToDestructiveMigration()`.
  2. Keep `v1–v4` tables intact without `DROP TABLE`, stop eager seeding of `v3` tables and dual-writes to `profile_configuration`, execute purely additive `Migration`s (`4->5`, `5->6`, `6->7`) with explicit SQL `DEFAULT`s and normalized child tables (`coach_messages`, `habit_streaks`, `workout_templates`, `workout_logs`, `food_items`, `meal_entries`, `daily_plan_blocks`, `weekly_reviews`), and gate every bump on chained `MigrationTestHelper` (`1->2->3->4->5+`) validation.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Zero data loss across any user upgrade path (`v1`..`v4` -> `v7`), no fragile SQLite table-rebuild scripts on legacy tables, and clean relational isolation for new domains (`AUD-F03`).
  - *Cons:* Legacy `v3` table definitions remain in `ReclaimDatabase` (`LegacyEntities.kt`), adding negligible schema footprint (~5 KB) while keeping upgrades risk-free.
- **Cross-References:** `AUD-A02`, `AUD-E04`, `AUD-F01`, `AUD-F02`, `AUD-F03`, `AUD-G01`, `TD-02`, `TD-07`, `TD-08`, `TD-20`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — standard AndroidX Room (`2.6.1`) local SQLite migrations only.

---

### `ADR-007` — Hybrid `WorkManager` + `AlarmManager` (`setWindow`) Scheduling Without Mandatory `SCHEDULE_EXACT_ALARM`
- **Status:** Accepted
- **Context:** `ReclaimReminderScheduler` uses `AlarmManager.setAndAllowWhileIdle` at hardcoded `08:00` and `21:30` (ignoring user `wakeTime`/`sleepTime`), arms alarms before onboarding finishes, uses legacy `MentorTone` instead of `CoachStyle`, does not check if today's check-in was already submitted, lacks `WorkManager` healing on OEM Doze/battery kills, and runs synchronously on `MainActivity.onCreate`/`onResume` (`AUD-E04`, `AUD-H02`, `AUD-I03`, `AUD-J02`, `TD-14`, `TD-16`, `TD-19`).
- **Options Considered:**
  1. Require `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` for exact minute-level `AlarmManager` firing.
  2. Combine `AlarmManager.setWindow` (15-minute window, zero special Play Store permission needed) with a periodic `WorkManager` `ReminderSyncWorker` (alarm health-check + weekly digest), gated on `onboardingCompleted == true`, wired to `wakeMinutes + 30` / `sleepMinutes - 60`, `CoachStyle`, submitted-day suppression, `TIMEZONE_CHANGED` / `TIME_SET` / `MY_PACKAGE_REPLACED` recovery, and background `IoDispatcher` execution.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Full Google Play `targetSdk 35` policy compliance without invasive exact-alarm permission dialogs, reliable OEM survival via `WorkManager`, zero main-thread Binder IPC (`StrictMode` clean), and no nagging evening reminders after check-in submission.
  - *Cons:* Notifications under `setWindow` may deliver within a ±15-minute window under Doze (appropriate for wellness check-ins; optional opt-in exact toggle remains easy to add if desired).
- **Cross-References:** `AUD-E04`, `AUD-H02`, `AUD-I03`, `AUD-J02`, `TD-14`, `TD-16`, `TD-19`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — standard AndroidX `WorkManager` (`androidx.work:work-runtime-ktx`) + OS `AlarmManager`, zero push servers (no FCM).

---

### `ADR-008` — SAF / `FileProvider` + Versioned JSON Backup/Restore (+ Optional PBKDF2/AES-GCM) Replacing `EXTRA_TEXT`
- **Status:** Accepted
- **Context:** Currently `"Export Local Backup JSON"` calls `ReclaimViewModel.exportJson()` (`schemaVersion: 3`), omitting `health_coach_profile` and `daily_health_logs`, and passes raw text via `Intent.EXTRA_TEXT` (`MainActivity.kt:127-137`), risking Android's ~1 MB `TransactionTooLargeException` Binder crash and exposing plaintext health notes to clipboards/text apps, with zero restore/import capability (`AUD-A01`, `AUD-F04`, `AUD-H01`, `TD-06`, `TD-15`).
- **Options Considered:**
  1. Keep `Intent.ACTION_SEND` + `EXTRA_TEXT` with updated v4 JSON.
  2. Build a dedicated `BackupRepository` producing versioned `v4`–`v7` JSON (and backward-compatible `v3`–`v7` transactional `importBackupJson()`), delivered primarily via Android Storage Access Framework (`ActivityResultContracts.CreateDocument` / `OpenDocument`), with `FileProvider` (`EXTRA_STREAM` + `FLAG_GRANT_READ_URI_PERMISSION`) for explicit file share, plus optional Phase 4 (`PR-4.3`) passphrase-encrypted `.lifeos` export (`BackupCrypto`: `PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`).
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Completely eliminates `TransactionTooLargeException`, keeps backups off cloud/clipboard surfaces unless explicitly shared, enables true device-to-device offline migration via validated restore, and uses zero paid/external crypto dependencies.
  - *Cons:* Requires `res/xml/file_paths.xml` + `FileProvider` manifest entry and user awareness that forgotten optional passphrases cannot be recovered offline.
- **Cross-References:** `AUD-A01`, `AUD-F04`, `AUD-H01`, `TD-06`, `TD-15`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — AndroidX `FileProvider`, OS Storage Access Framework, and standard JCA cryptography (`javax.crypto`).

---

### `ADR-009` — Feature-Scoped ViewModels, Memoized Plan Flows, `@Immutable` State & `Channel` Events
- **Status:** Accepted
- **Context:** `HealthCoachViewModel` combines 7 flows in a single `combine` that re-runs `HealthCoachEngine.buildPlan()` on every tap (`AUD-I01`, `TD-18`), keeps `chatMessages` in volatile memory (`AUD-E04`), lacks `try/catch` and error channels (`AUD-B04`, `TD-12`), and relies on `MainActivity.onResume()` for midnight rollover (`AUD-C05`, `TD-13`).
- **Options Considered:**
  1. Retain a single monolithic `HealthCoachViewModel` with added caching fields.
  2. Split into feature-scoped ViewModels (`HomeViewModel`, `HabitsViewModel`, `HealthViewModel`, `CoachViewModel`, `SleepViewModel`, plus new domain ViewModels) sharing `AppContainer` repositories, memoizing `planFlow` (`distinctUntilChanged().mapLatest().flowOn(Default)`), exposing `@Immutable` UI states, using `Channel<UiEvent>` for post-commit Snackbars/errors, and observing `EpochDayTicker` for automatic midnight rollover.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Eliminates main-thread plan recomputation on quick taps, prevents optimistic-Snackbar lies on storage errors, cleanly isolates process-death `SavedStateHandle` per flow, and avoids a 1,500-line god ViewModel as 5 new domains ship.
  - *Cons:* Requires clean repository flow sharing (`shareIn` or Room `Flow` queries) so multiple tabs stay synchronized immediately on mutations.
- **Cross-References:** `AUD-B04`, `AUD-C05`, `AUD-E04`, `AUD-I01`, `AUD-I02`, `TD-12`, `TD-13`, `TD-18`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — standard Kotlin Coroutines/Flow + Jetpack Lifecycle.

---

## Product Decision Records (PDRs)

### `PDR-001` — Medical-vs-General-Wellness Boundary, Unified Pace Guardrails (`0.75 / 1.0 kg/wk`) & Calorie Floors
- **Status:** Accepted
- **Context:** Active LifeOs calculates BMR/TDEE, calorie deficits, protein targets, BMI, and pace warnings with **zero non-medical wellness disclaimer** (unlike legacy `PlanEngine.kt:119`), while `HealthCoachEngine` (`1.0 kg/wk`) and `RoomHealthCoachRepository`/`PlanEngine` (`0.75 kg/wk`) use conflicting safe-pace thresholds (`AUD-E01`, `AUD-E02`, `TD-05`, `TD-17`). New domains (Workouts, Food Diary, Analytics, Coach) expand this surface further.
- **Options Considered:**
  1. Leave disclaimers out to keep onboarding minimal and keep `1.0 kg/wk` as sole warning threshold.
  2. Enforce a persistent, calm **General Wellness & Habit Planning Disclaimer** across `TargetPreviewStep`, `CoachHealthScreen`, `WorkoutLibraryScreen`, `FoodDiaryScreen`, `AnalyticsInsightsScreen`, and `MentorCoachChatScreen`; unify tiered pace guardrails (`> 0.75 kg/wk` amber caution, `> 1.0 kg/wk` strong horizon/safety notice); enforce `1500` (Male) / `1200` (Female) kcal floors; add pain-stop guidance in Workouts; add symptom/medical-triage rules in Coach NLU; and avoid sub-floor red shame badges in Food Diary.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Protects user physiological and psychological safety, resolves conflicting pace labels (`AUD-E02`), and aligns with Google Play Health/Medical app policy requirements.
  - *Cons:* Adds one concise educational card/footer on target, workout, nutrition, and coach screens (designed cleanly within pastel glass tokens so it never feels clinical or cluttered).
- **Cross-References:** `AUD-E01`, `AUD-E02`, `TD-05`, `TD-17`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — deterministic domain rules and local copy only.

---

### `PDR-002` — Health — Weight Loss First Prioritization (P0 Core Fixes -> P1/P2 Weight-Loss Core -> Deferred Lifestyle Planner)
- **Status:** Accepted (Updated for Health — Weight Loss Priority)
- **Context:** LifeOs needs core reliability repairs (`AUD-A01`, `AUD-A02`, `AUD-C01`, `AUD-C02`, `AUD-E01`) alongside domain expansion. Per the latest product direction, the **active focus is strictly Health — Weight Loss** (calorie/protein deficit adherence, joint-safe fat-loss movement, 7-day moving-average weight tracking, adaptive weight-loss recalibration, and weight-loss mentor coaching). Attempting to build general lifestyle domains (like a Daily Time-Block Planner) before perfecting the weight-loss loop would dilute focus and delay user impact.
- **Options Considered:**
  1. Build Daily Planner and general lifestyle features alongside Health — Weight Loss.
  2. Sequence delivery strictly around **Health — Weight Loss** impact & trust:
     - **P0 (Phases 0–1) — Weight-Loss Loop Reliability & Foundations:** Fix JSON backup (`v4` + SAF), fix daily weight-loss tracking bugs (`Today's Focus`, `IF_16_8` `3/2`, `HIGH_PROTEIN`, `editProfile` `currentWeightKg` sync, input validation), wire `wakeTime`/`sleepTime` reminders + `hideLockScreenText`, surface `WeightHistory`, add wellness disclaimers (`PDR-001`), and ship Architecture/A11y foundations (`AppContainer`, typed Nav, semantic tokens, `MigrationTestHelper` `1->4`).
     - **P1 (Phases 2–4) — Core Weight-Loss Execution:** **Phase 2 (`v5`)** Joint-Safe Fat-Loss & Step/Mobility Workouts; **Phase 3 (`v6`)** Meal & Food Diary / Local Indian & Global Calorie-Protein Estimator; **Phase 4 (`v7` part 1)** Weight-Loss Habit Intelligence, Resilient `6/7` Streaks, 48h Comeback Engine, Adaptive Weight Recalibration (`currentWeightKg`), & Full Transactional Backup/Restore (`PR-4.3`).
     - **P2 (Phase 5) — Weight-Loss Intelligence & Coaching:** **7-Day Moving-Average Weight Analytics & Correlations** (`weekly_reviews`) and **Persisted Weight-Loss Mentor Coach** (`coach_messages` + multi-intent NLU + action chips + Evening Dark Lavender mode).
     - **Deferred / Optional Post-Weight-Loss (`P3`, Phase 6):** **Daily Time-Block Planner** (`daily_plan_blocks`) and optional Biometric App Lock remain explicitly deferred until the Health — Weight Loss experience (`Phases 0–5`) is shipped and validated; **R8 Release Hardening** (`PR-6.2`) can execute immediately after Phase 5 for the Weight-Loss release.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Concentrates 100% of engineering effort on the Health — Weight Loss transformation loop (`5/5` user value in `01-product-assessment.md`), eliminates data-loss and daily-trust bugs before adding new tables, and avoids general-productivity scope creep.
  - *Cons:* General Daily Time-Block Planning is deferred beyond the Weight-Loss release (reversible anytime after Phase 5).
- **Cross-References:** `AUD-A01..A04`, `AUD-C01..C04`, `AUD-E01..E05`, `AUD-J01`, `TD-01..TD-23`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — all 6 domains operate 100% offline with local assets and deterministic Kotlin engines.

---

### `PDR-003` — Preserve Lavender-Pink + 5-Expression Mascot Identity With Semantic Tokens & Optional Dark Lavender Mode
- **Status:** Accepted
- **Context:** LifeOs's emotional warmth comes from its 3-stop lavender-pink gradient (`#E8D5FA -> #F5E6F6 -> #FCE3EE`), frosted glass cards (`ReclaimGlassCard`), and 5 transparent `640x739` mascot PNGs (`HAPPY`, `FOCUSED`, `PROUD`, `SLEEPY`, `COACH`), yet `feature/coach/` screens bypass `MaterialTheme.colorScheme`/`strings.xml` with inline hex colors (`AUD-D01`, `TD-22`), `PastelSuccessGreen` (`#35925E`) fails WCAG AA on glass (`AUD-D02`, `TD-23`), and `MainActivity` locks `ThemeMode.DAYLIGHT` (`AUD-D04`).
- **Options Considered:**
  1. Replace the pastel visual system with standard Material 3 dynamic color / dark gray surfaces.
  2. Preserve the lavender-pink + 5-mascot identity as the flagship **Daylight Pastel** theme, formalize `LocalReclaimTokens` (`ReclaimSpace`, `ReclaimRadius`, semantic status/surface tokens), fix WCAG AA contrast (`#226F45` green, `#584A70` muted text) & `48.dp` touch targets + TalkBack semantics, externalize strings to `strings.xml`, and offer an optional **Evening Dark Lavender** theme mode for night check-ins.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Preserves brand differentiation and user familiarity while unlocking accessibility compliance, localization readiness, and comfortable nighttime use.
  - *Cons:* Requires auditing and migrating inline `Color(0x...)` and hardcoded English strings out of `feature/coach/*.kt` in Phase 1.
- **Cross-References:** `AUD-D01`, `AUD-D02`, `AUD-D04`, `TD-03`, `TD-22`, `TD-23`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — local Compose theme tokens and bundled `drawable-nodpi` mascot PNGs only.

---

### `PDR-004` — Resilient `6/7` Consistency & Anti-Punishment Comeback Rules (No Catch-Up Deficit Compensation)
- **Status:** Accepted
- **Context:** `DailyHealthLog.isOnPlateDay` (`>= 75%`) and `weeklyOnPlateDays = 6` establish a forgiving accountability standard, yet active Coach lacks resilient streak/comeback tracking (`AUD-E05`) and `HealthCoachProfile.toOnboardingInput()` freezes targets on `startingWeightKg` (`AUD-C03`, `TD-09`). When adding Habit Intelligence & Adaptive Pacing, there is a behavioral risk of encouraging unhealthy "make-up" calorie restriction after missed days.
- **Options Considered:**
  1. Use strict 100%-every-day streaks and automatically lower calories to compensate for missed days so the original end date is met.
  2. Implement **Resilient `6/7` Weekly Streaks**, a **48h Comeback Reset Flow** (one small 1-step anchor adapted from `InsightsEngine`), and **User-Approved Adaptive Target Recalibration** based on `currentWeightKg` that **explicitly forbids catch-up deficit acceleration** and always respects `1200`/`1500 kcal` floors.
- **Decision:** Adopt **Option 2**.
- **Trade-offs / Consequences:**
  - *Pros:* Reduces guilt-driven Week-2/Week-3 abandonment, keeps hydration/calorie targets accurate after 10–25 kg weight loss, and prevents binge-restrict compensation loops.
  - *Cons:* When a user misses several days, projected finish date shifts slightly rather than compressing daily calories—communicated transparently as sustainable progress.
- **Cross-References:** `AUD-C03`, `AUD-E01`, `AUD-E02`, `AUD-E05`, `TD-09`, `TD-14`, `TD-17`
- **Offline / Zero-Paid-API Compliance Check:** Compliant — pure Kotlin deterministic domain logic on local Room logs.
