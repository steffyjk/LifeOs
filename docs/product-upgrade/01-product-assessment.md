# LifeOs — Product Assessment & Next-Generation Domain Evaluation

**Prepared by:** Team A (Product Manager) & Team E (Health & Habit Product Specialist)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`, Android namespace `com.steffy.reclaim`, Room `version = 4`)  
**Scope & Guardrails:** Analysis-only assessment. Zero paid third-party APIs, cloud services, remote LLMs, or paid dependencies are proposed. Every file path, class, method, and line reference below is directly verified against commit `8a14386`.

---

## Verification & Build Honesty Notice

- **Sandbox Runtime Gradle Execution:** **BLOCKED / NOT RUN.** Attempting `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --offline` exited with code `1` (`Access is denied` on `C:\Users\ADMIN\.gradle\wrapper\dists\gradle-8.9-bin\90cnw93cvbtalezasaz0blq0a\gradle-8.9-bin.zip.lck`, and `gradle.bat --version` failed with `Failed to load native library 'native-platform.dll'`). Instrumented tests were likewise not executed in this sandbox.
- **Pre-Existing Build Artifacts:** Pre-existing XML reports in `app/build/test-results/testDebugUnitTest/*.xml` (timestamped `2026-12-28T09:58:52Z`, prior to `8a14386` handoff) record **28 unit/Robolectric tests across 7 suites** (`0` failures, `0` errors, `0` skipped), matching `README.md:60` and `docs/SRS.md:145`.
- **Static Test Inventory Verified:** **10 test files / 38 `@Test` methods total** — `7` unit/Robolectric files (`28` `@Test` methods in `app/src/test/`) and `3` instrumented Android test files (`10` `@Test` methods in `app/src/androidTest/`).

---

## 1. Executive Product Assessment (Teams A & E)

### 1.1 Product Positioning & Evolution
**LifeOs** (`strings.xml:2`, evolved from the 4-pillar **RECLAIM** task/goal platform) currently ships as a **Health-Only Personal Transformation & Daily Accountability Coach** (`README.md:5`, `docs/SRS.md:5`). Rather than presenting the multi-pillar `Today | Goals | Insights | Me` workspace (`feature/v1/*.kt`, `PlanEngine.kt`, `InsightsEngine.kt`), the active launcher routes straight into a focused two-phase health experience (`ReclaimNavGraph.kt:104-182`):
1. **Phase 1 — Guided 4-Step Onboarding & Deterministic Target Engine** (`HealthOnboardingScreens.kt`, `HealthCoachEngine.kt`), turning body metrics and kitchen/joint preferences into a Daily Plate, Weekly Consistency target (`6/7` On-Plate days), and Monthly Weight Roadmap.
2. **Phase 2 — Live 5-Tab Daily Tracker & Offline Mentor Coach** (`Home`, `Habits`, `Health`, `Coach`, `Sleep` in `Screen.kt:13-22`), backed by Room `v4` (`health_coach_profile`, `daily_health_logs`, `weight_entries`).

### 1.2 Target Persona
LifeOs serves **self-directed, privacy-conscious Android users** (especially in India and South Asia, evidenced by `PURE_VEG` / `EGGETARIAN` / `OUTSIDE_TIFFIN` presets, `"Dal + 2 rotis + curd, 120g paneer"` meal hints in `HealthMetricsSleepCoachScreens.kt:231`, and `"₹"` currency defaults in `PlanEngine.kt:14`) who are committing to a concrete 1–12 month body-recomposition or weight goal (e.g., `95.0 kg -> 70.0 kg` in `4` months, `HealthOnboardingDraft` defaults at `HealthCoachEngine.kt:74-91`) and want structured daily accountability without subscriptions, cloud accounts, or calorie-spreadsheet fatigue.

### 1.3 Core Product Strengths
| Strength | Evidence in Codebase | Product Value |
|---|---|---|
| **Calming Pastel & Mascot Identity** | 5 HD `640x739` transparent mascot PNGs (`mascot_happy.png`, `mascot_focused.png`, `mascot_proud.png`, `mascot_sleepy.png`, `mascot_coach.png`) + `432x432` `mascot_launcher_fg.png`; lavender-pink gradient (`PastelLavenderBg` `#E8D5FA` -> `PastelMidBg` `#F5E6F6` -> `PastelPinkBg` `#FCE3EE`, `Color.kt:56-58`); frosted cards (`ReclaimGlassCard`, `ReclaimPastelComponents.kt:97-126`). | Strong emotional warmth and zero "clinical spreadsheet" intimidation; differentiates LifeOs from sterile trackers. |
| **Deterministic Mifflin-St Jeor Target Engine** | `HealthCoachEngine.buildPlan` (`HealthCoachEngine.kt:334-416`) computes BMR (`+5` Male / `-161` Female), TDEE (`1.2x` / `1.375x` / `1.55x`), calorie floors (`1500` Male / `1200` Female), protein (`1.4 g/kg` target, `55–190 g`), hydration (`35 ml/kg`, `2.5–4.0 L` rounded to `250 ml`), and front-loaded Month-1 water-drop roadmap (`buildMonthlyRoadmap`, `418-459`). | Immediate, transparent, zero-network target synthesis that feels personalized without LLM hallucination risk. |
| **100% Free, Offline-First Privacy** | `AndroidManifest.xml` declares only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (no `INTERNET` permission, `allowBackup="false"`). `app/build.gradle.kts` contains zero analytics, ad, billing, or network SDKs. | Complete data sovereignty, zero recurring server cost, and instant responsiveness offline. |
| **Resilient Consistency Framing** | `DailyHealthLog.isOnPlateDay` (`HealthCoachEngine.kt:277`) awards an On-Plate day at `>= 75%` completion and sets `weeklyOnPlateDays = 6` (`411`), avoiding brittle all-or-nothing perfectionism. | Reduces guilt-driven churn when a user misses one item on a busy day. |
| **Rich Dormant Domain Heritage** | Preserved v1/v3 architecture (`PlanEngine.kt`, `InsightsEngine.kt`, `ReclaimRepository.kt`, `WeightTrackingScreen.kt`) already models daily time capacity, buffers, GP/XP, comeback anchors, and full weight history correction. | Provides tested domain concepts for next-gen Daily Planning and Comeback Intelligence without inventing from scratch. |

### 1.4 Critical Product-Experience & Trust Gaps
1. **Broken Backup Promise (Data Loss Risk):** `Coach` tab's `"Export Local Backup JSON"` (`HealthMetricsSleepCoachScreens.kt:678-680` -> `MainActivity.kt:127-137` -> `ReclaimViewModel.exportJson()` -> `RoomReclaimRepository.exportAsJson()` in `ReclaimRepository.kt:564-647`) exports legacy `schemaVersion: 3` tables (`goals`, `tasks`, `xpEvents`, `mirrorEntries`, `weightEntries`, `meta`) and **completely omits `health_coach_profile` and `daily_health_logs`**. Worse, `MainActivity.kt:55-58` instantiates `ReclaimViewModel`, whose `init` (`ReclaimViewModel.kt:70-74`) runs `ensureInitialized` on every launch, seeding starter rows into legacy v3 tables (`seedStarterWorkspace`, `ReclaimRepository.kt:100-124`) on first launch when `app_meta` `"seeded"` is absent. There is also **no JSON import/restore flow**.
2. **Silent Interactive Bugs Eroding Daily Trust:**
   - Tapping `Today's Focus` on Home always toggles `workoutDone` (`HealthHomeAndHabitsScreens.kt:233-235`), even when `nextFocus` says `"Drink 3.2 L water"` or `"Walk 8500 steps"`.
   - Selecting `CutoutRule.HIGH_PROTEIN` during onboarding saves to `cutoutsCsv`, yet `CoachHabitsScreen:442` filters it out, `plateChecks()` (`HealthCoachEngine.kt:250-268`) ignores it, and `toggleCutout()` (`HealthCoachRepository.kt:200`) is a no-op.
   - Selecting `MealPattern.IF_16_8` (`mealCount = 2`) with `Breakfast` & `Lunch` checked causes Home's `+Meal` tile (`nextMealSlot = 3`, `HealthHomeAndHabitsScreens.kt:88-92, 224`) to toggle `dinnerDone`, showing **`3/2` meals**.
3. **Hollow Personalization Promises:** `JointFilter.LOW_IMPACT` only changes a single onboarding string and `"plan"` chat reply; `CoachHabitsScreen:415` still shows `"30m brisk walk or joint-safe session"` with no workout library. `wakeTime`/`sleepTime` are unvalidated strings (`HealthOnboardingScreens.kt:457-469`) that `MentorCoachChatScreen:666` claims drive reminders, while `ReclaimReminderScheduler` actually schedules hardcoded `08:00` / `21:30` alarms (`ReminderSchedule.kt:15-18`). `FoodEnvironment` (`Home-Cooked`, `Hostel / Tiffin`, `Mixed`) is stored and displayed once in `Health > Meals` (`HealthMetricsSleepCoachScreens.kt:196`) without tailoring food suggestions.
4. **Shallow Mid-Journey Retention & Analytics:** `CoachChatMessage` list lives only in `MutableStateFlow` (`HealthCoachViewModel.kt:72`) and vanishes on process death. Weight history editing/deletion (`WeightTrackingScreen.kt`) is unreachable, `ReclaimWeightTrendChart` (`ReclaimPastelComponents.kt:256-328`) renders no axis labels, dates, or target line, and `Submit Day & Lock Score` (`HealthMetricsSleepCoachScreens.kt:527`) does not actually lock the day or summarize insights.
5. **Missing Medical / General-Wellness Boundary in Active UI:** Legacy `PlanEngine.kt:119` had `"Planning guide only — not medical or dietary advice."`, whereas the active `LifeOs` onboarding, target preview, pace guardrail, and coach chat have **zero wellness disclaimer** despite computing calorie deficits, BMI, and weight-loss pace.

---

## 2. 15-Capability Source-Verified Matrix (`README.md` & `docs/SRS.md` vs. Source Code)

| # | Documented Capability (`README.md` / `docs/SRS.md`) | Verified Source Evidence (Files, Symbols, Lines) | Verification Verdict & Observed Behavior / Discrepancies / Gaps |
|---|---|---|---|
| **1** | **Phase 1 Step 1 · Welcome & Local Persistence Routing** (`FR-101`, `SRS §2.1`) | `MainActivity.kt:49-53`; `ReclaimNavGraph.kt:104-128`; `HealthCoachViewModel.kt:73-92, 114-129`; `HealthOnboardingScreens.kt:128-189` (`WelcomeStep`) | **Verified Implemented (with minor gaps).** Routes first-time/incomplete users (`profile == null \|\| !profile.onboardingCompleted`) to `HealthOnboardingFlow` and returning users to `Screen.Home`. **Gaps:** `loadedInitial` (`HealthCoachViewModel.kt:76-91`) lacks `catch` error handling if Room fails; `BackHandler` (`MainActivity.kt:89-97`) handles edit cancel & tab return, while initial `chatMessages` welcome banner (`80-87`) only populates once on `init` or `lockPlanAndStart()` (`190-196`). |
| **2** | **Phase 1 Step 2 · Body & Weight Goal + Live Readout** (`FR-102`, `FR-103`) | `HealthOnboardingScreens.kt:192-356` (`BodyAndGoalStep`), `200-209, 309-348`; `HealthCoachEngine.kt:281-332` (`validateBodyStep`, `toValidInput`); `HealthCoachRepository.kt:78-85` (`saveGeneratedPlan`) | **Verified Implemented (with calculation/edit discrepancies).** Enforces exact bounds: Name `1..24`, Age `16..80`, Height `120..230`, Current/Target `35..250`, `abs(cur - tgt) >= 1.0`, Months `1..12`. **Gaps/Bugs:** (1) `BodyAndGoalStep:207-208` displays unrounded BMI math while `HealthCoachEngine.buildPlan:360-361` uses `round1(...)`; (2) In `Edit Profile`, `openEditProfile` (`HealthCoachViewModel.kt:207`) populates `currentWeightKg`, but `saveGeneratedPlan` (`HealthCoachRepository.kt:83-84`) overwrites it with `weightDao.loadLatest()?.weightKg` whenever weight history exists, silently discarding edits to current weight. |
| **3** | **Coach Pace Guardrail (`> 1.0 kg/wk`, Safe Floors)** (`FR-104`, `SRS §1.2`) | `HealthCoachEngine.kt:344-377` (`buildPlan`); `HealthOnboardingScreens.kt:330-345, 571-586`; legacy `PlanEngine.kt:27-28, 119` | **Verified Implemented (with safety-framing gap).** Enforces `1500 kcal` (Male) / `1200 kcal` (Female) floor and `850 kcal/day` deficit cap (`HealthCoachEngine.kt:344-348`), rendering amber warning when `isLoss && pace > 1.0` without blocking save. **Discrepancy:** Legacy `PlanEngine.kt:27` uses `0.75 kg/wk` threshold and sets `"Planning guide only — not medical or dietary advice."` (`119`), whereas active `LifeOs` omits any non-medical wellness disclaimer. Also, weight-gain (`!isLoss && requiredPace > 0.6`) has no upper-bound safety framing beyond a brief bulk note (`371-375`). |
| **4** | **Phase 1 Step 3 · Food Choices, Routine & Mentor Style** (`FR-201..FR-205`) | `HealthOnboardingScreens.kt:360-509` (`FoodAndRoutineStep`); `HealthCoachEngine.kt:17-62, 74-91`; `HealthHomeAndHabitsScreens.kt:442`; `HealthCoachRepository.kt:194-203` | **Partially Implemented / Buggy.** `DietPreference`, `MealPattern`, `FoodEnvironment`, `CoachActivityLevel`, `JointFilter`, `CoachStyle` render and persist cleanly. **Bugs:** (1) `CutoutRule.HIGH_PROTEIN` (`HealthCoachEngine.kt:56`) is selectable and saved in `cutoutsCsv`, but filtered out in `CoachHabitsScreen:442`, omitted in `plateChecks()` (`250-268`), and a no-op in `toggleCutout()` (`HealthCoachRepository.kt:200`); (2) `wakeTime`/`sleepTime` (`457-469`) accept arbitrary unvalidated text and are never wired to alarms; (3) `TWO_MEALS_SNACK` and `IF_16_8` map onto hardcoded `Breakfast`/`Lunch`/`Dinner` booleans (`DailyHealthLog:234-236`); (4) `FoodEnvironment` only displays as a static label in `Health > Meals` (`HealthMetricsSleepCoachScreens.kt:196`). |
| **5** | **Phase 1 Step 4 · Mifflin-St Jeor Daily/Weekly/Monthly Target Plate** (`FR-301..FR-306`) | `HealthCoachEngine.kt:334-459` (`buildPlan`, `buildMonthlyRoadmap`), `209-226` (`toOnboardingInput`); `HealthOnboardingScreens.kt:512-623` (`TargetPreviewStep`); `HealthCoachRepository.kt:78-152` | **Verified Implemented (with adaptive gap).** Pure deterministic Mifflin-St Jeor BMR/TDEE, protein (`55–190 g`), water (`2500–4000 ml` rounded to `250 ml`), `6/7` On-Plate weekly target, and Month `1..N` roadmap (`28%` front-load for `m >= 3`) work as documented. **Gaps:** `HealthCoachProfile.toOnboardingInput()` (`HealthCoachEngine.kt:214`) passes `startingWeightKg` rather than `currentWeightKg`, so `HealthCoachUiState.plan` stays static forever as weight drops; Months `5..12` fall back to generic `"Consistency Month N"` copy (`448-450`). |
| **6** | **Phase 2 Tab 1 · Home (`CoachHomeScreen`)** (`FR-401`, `FR-402`) | `HealthHomeAndHabitsScreens.kt:68-336` (`CoachHomeScreen`, `LiveQuickTile`); `HealthCoachEngine.kt:250-278` | **Implemented with 3 Functional Bugs.** Greeting, `Week · X/6 On-Plate`, `Night Check-In` pill, peeking `HAPPY`/`PROUD` mascot, `Daily Progress`, 4 tiles, `Today's Focus`, goal progress bar, and Mentor CTA render. **Bugs:** (1) `Today's Focus` `onClick` (`233-235`) toggles `workoutDone` whenever `!log.workoutDone`, regardless of what `nextFocus` (`93`) actually displays (e.g., water/steps/meals); (2) On `IF_16_8` (`mealCount = 2`), once `breakfastDone` & `lunchDone` are `true`, `nextMealSlot` (`88-92`) becomes `3` (`dinnerDone`), so tapping `+Meal` displays **`3/2`** (`221, 224`); (3) `+1k steps` and `+250ml` tiles have no decrement/undo action. |
| **7** | **Phase 2 Tab 2 · Habits (`CoachHabitsScreen`)** (`FR-403`) | `HealthHomeAndHabitsScreens.kt:339-560` (`CoachHabitsScreen`, `HabitActionCard`) | **Implemented with UX/Logic Gaps.** `All | Meals | Walk | Sleep` filter chips, `+250ml`/`+500ml` water, `+1k`/`Set` steps dialog, cardio toggle, meals, cutouts, and sleep link work. **Gaps:** (1) `Set` steps dialog (`478-502`) silently ignores non-numeric or invalid text on `Save` with no error text and lacks `0..50,000` feedback; (2) `HIGH_PROTEIN` cutout is hidden (`442`); (3) No `-250ml` or `-1k` undo for accidental taps; (4) Cardio subtitle is hardcoded `"30m brisk walk or joint-safe session"` (`415`) even when `JointFilter.LOW_IMPACT` is active. |
| **8** | **Phase 2 Tab 3 · Health (`Overview \| Meals \| Roadmap`)** (`FR-404`, `FR-405`) | `HealthMetricsSleepCoachScreens.kt:74-343` (`CoachHealthScreen`); `ReclaimPastelComponents.kt:256-328` (`ReclaimWeightTrendChart`); unreachable `WeightTrackingScreen.kt` | **Implemented with Feature Gaps.** `Overview`, `Meals`, and `Roadmap` tabs, weight logging (`logWeightKg`), BMI cards, water tap, `B/L/D` chips, meal notes, and monthly milestone auto-check work. **Gaps:** (1) `ReclaimWeightTrendChart` lacks Y-axis kg values, date ticks, and target-weight dashed line; (2) Full weight entry history & per-day correction UI (`WeightTrackingScreen.kt`) is unreachable in `ReclaimNavGraph`; (3) Weight dialog (`298-300`) omits `WeightValidation.parseKilograms` 1-decimal check (`WeightModels.kt:76-90`); (4) `mealNotes` silently truncates at `240` chars (`HealthCoachRepository.kt:184`) with no counter or `"Saved"` confirmation. |
| **9** | **Phase 2 Tab 4 · Offline Mentor Coach (`MentorCoachChatScreen`)** (`FR-406` / `FR-501`) | `HealthMetricsSleepCoachScreens.kt:538-686` (`MentorCoachChatScreen`); `HealthCoachEngine.kt:461-517` (`generateMentorReply`); `HealthCoachViewModel.kt:72, 280-296` | **Implemented with Critical Retention & Honesty Gaps.** Quick prompts (`Plan my day`, `Analyze my week & pace`, `I slipped — reset me today`) and free-text query use live profile/log/week data locally. **Gaps:** (1) `chatMessages` (`HealthCoachViewModel.kt:72`) is volatile in-memory only—all chat history vanishes when the app process is killed; (2) `generateMentorReply` uses brittle `q.contains(...)` matching (e.g., `"I can't sleep today"` matches `"today"` before `"sleep"`, `475` vs `510`); (3) Preferences card (`666`) displays `"Wake ${profile.wakeTime} · Bedtime ${profile.sleepTime}"` beneath `Daily Reminders`, misrepresenting the actual `08:00`/`21:30` alarm times. |
| **10** | **Phase 2 Tab 4 · JSON Backup Export & Profile Re-Calibration** (`FR-502`, `FR-503`) | `MainActivity.kt:55-58, 127-137`; `ReclaimViewModel.kt:70-74, 264`; `ReclaimRepository.kt:100-124, 564-647`; `HealthCoachViewModel.kt:200-229` | **CRITICAL DISCREPANCY (Backup Broken).** `Edit Profile & Goal` works (modulo the `currentWeightKg` overwrite in #2). However, `"Export Local Backup JSON"` calls `reclaimViewModel.exportJson()` (`MainActivity.kt:129`), which exports **`schemaVersion: 3`** legacy v1 tables (`goals`, `tasks`, `xpEvents`, `mirrorEntries`, `weightEntries`, `meta`) and **completely omits `health_coach_profile` and `daily_health_logs`**! Instantiating `ReclaimViewModel` also triggers `seedStarterWorkspace()` (`ReclaimRepository.kt:100-124`) silently in the background. No JSON import/restore exists. |
| **11** | **Phase 2 Tab 5 · Sleep Orb, 7-Day Bars & Night Check-In** (`FR-406`) | `HealthMetricsSleepCoachScreens.kt:346-535` (`CoachSleepAndCheckInScreen`) | **Implemented (with UX/Validation Gaps).** Radial purple Sleep Orb, 5 quick hour pills (`6h`, `7h`, `7.5h`, `8h`, `8.5h`), 7-day bar chart, `SLEEPY` mascot card, 5-mood faces, and `Submit Day & Lock Score` work. **Gaps:** (1) No custom/slider sleep duration outside those 5 presets (e.g., `5h` or `9h` impossible); (2) `"Submit Day & Lock Score"` (`527`) does not actually lock the day against edits—merely records `submittedAt`; (3) `nightNote` silently truncates at `280` chars (`HealthCoachRepository.kt:243`) with no live counter; (4) `Sleep Quality` insight (`472`) is static text rather than analyzing 7-day sleep debt. |
| **12** | **Mascot Companion Assets & Lavender-Pink Design System** (`SRS §5`) | `res/drawable-nodpi/mascot_*.png`; `res/drawable/ic_launcher_*.xml`; `ui/theme/Color.kt:43-76`; `ReclaimPastelComponents.kt:65-381` | **Verified Implemented (with Token Hygiene Gap).** Confirmed `5` mascot PNGs at `640x739` px + `mascot_launcher_fg.png` at `432x432` px; 3-stop gradient `#E8D5FA -> #F5E6F6 -> #FCE3EE` (`Color.kt:56-58`) matches spec. **Gap:** `feature/coach/*` hardcodes copy strings (`strings.xml` unused except `Screen.labelRes` & `app_name`) and raw `Color(0x...)` literals (`HealthMetricsSleepCoachScreens.kt:150, 393, 492`) instead of semantic `MaterialTheme.colorScheme` tokens; `res/font/` is absent. |
| **13** | **100% Offline-First, Zero Paid APIs & Privacy** (`SRS §1.2`) | `AndroidManifest.xml:2-7`; `app/build.gradle.kts:41-61`; `ReclaimReminderScheduler.kt:22, 43, 154-157`; `MainActivity.kt:130-135` | **Verified Offline & Zero-Cost (with Privacy UX Gaps).** Zero `INTERNET` permission, `allowBackup="false"`, zero network/ad/LLM libraries. **Privacy Gaps:** (1) `hideLockScreenText` preference defaults to `true` (`ReclaimReminderScheduler.kt:43`) but its toggle was removed when `MeScreen` was replaced, leaving users unable to change notification privacy; (2) JSON export shares raw text via `Intent.EXTRA_TEXT` (`MainActivity.kt:133`), risking Android `TransactionTooLargeException` (`~1 MB` Binder limit) over time and lacking `FileProvider` `.json` file export. |
| **14** | **Room `v4` Schema & Non-Destructive Migrations (`1->2->3->4`)** (`SRS §4, §6`) | `ReclaimDatabase.kt:10-150`; `app/schemas/.../1..4.json`; `androidTest/.../WeightMigrationTest.kt`; `test/.../ReclaimV1MigrationAndRepoTest.kt`; `test/.../HealthCoachEngineAndRepoTest.kt` | **Implemented (with Test-Coverage Gaps).** All 9 entities and `1->2`, `2->3`, `3->4` migrations exist with exported schema JSONs (`1..4.json`). **Gaps:** `MigrationTestHelper` (`androidTest/.../WeightMigrationTest.kt:24-55`) only tests `1->2`; `2->3` and `3->4` are tested in Robolectric using manually written SQL fixtures rather than Room schema JSON validation (`runMigrationsAndValidate`). Five v3 tables (`goals`, `tasks`, `xp_events`, `mirror_entries`, `app_meta`) remain populated by `ReclaimViewModel` init yet unused by active UI. |
| **15** | **Local `AlarmManager` Reminders & Boot Persistence** (`FR-503`) | `ReclaimReminderScheduler.kt:18-184`; `ReminderReceiver.kt:8-27`; `ReminderSchedule.kt:7-121`; `AndroidManifest.xml:21-30`; `MainActivity.kt:40, 46` | **Implemented with Behavioral Gaps.** `BOOT_COMPLETED`, `MORNING`, `EVENING`, and `ABSENCE_48H` alarms + quiet hours (`22:00–07:00`) + `POST_NOTIFICATIONS` Android 13+ check are wired. **Gaps:** (1) `MainActivity.onCreate` / `onResume` (`40, 46`) calls `recordAppOpened`, immediately scheduling alarms even before onboarding completes (`enabled` defaults `true`); (2) Uses fixed `08:00` / `21:30` (`ReminderSchedule.kt:15-18`) ignoring `profile.wakeTime`/`sleepTime`; (3) Uses legacy `MentorTone` (`CALM/BALANCED/FIRM`) rather than active `CoachStyle` (`DIRECT/CALM`); (4) `setAndAllowWhileIdle` can drift significantly under Doze without `WorkManager` backup. |

---

## 3. Next-Generation Product Vision & Domain Expansion Evaluation

### 3.1 Product Vision: From Single-Loop Tracker to Holistic Offline Lifestyle OS
LifeOs has earned trust as a **calm, zero-cost daily health companion**, but right now its loop is **logging-heavy and guidance-light**: it tells the user *what* daily numbers to hit (`8,500` steps, `1,850` kcal, `105g` protein, `3.2 L` water) without helping them **execute** a joint-safe workout, **estimate** what a home-cooked or tiffin meal actually contributes, **protect** time in their day for those habits, or **learn** from sleep-vs-weight patterns.

The next-generation strategy evolves LifeOs into a **modular, strictly offline-first Personal Lifestyle & Wellness OS** that keeps the lavender-pink pastel companion identity front and center while unlocking six high-impact domains alongside P0 reliability repairs.

### 3.2 Evaluation Rubric (8 Mandatory Criteria)
Every proposal is evaluated across all **8 required criteria**:
1. **User Value (1–5):** Direct impact on daily adherence, clarity, and multi-month goal achievement.
2. **Product Relevance (1–5):** Fit with LifeOs's health/lifestyle transformation positioning and target persona.
3. **Technical Complexity:** Implementation scope across Room schema, domain engine, and Compose UI (`Low` / `Medium` / `High`).
4. **Maintenance Cost:** Ongoing burden of curating offline catalogs/rules without external servers (`Low` / `Medium` / `High`).
5. **Offline Compatibility:** Ability to run **100% locally** with zero network calls (`100% Local`).
6. **Privacy Impact:** Sensitivity of new local data and backup/notification surface (`Low` / `Medium` / `High` risk, all mitigable on-device).
7. **Dependencies:** Strictly **zero paid APIs, cloud services, or remote LLMs** (`Zero Paid / Native Only`).
8. **Medical-Advice vs. General-Wellness Boundary & Safety Guardrails:** Required educational framing, physiological floors, contraindication notices, and eating-disorder/overtraining protections.

---

### 3.3 Domain & Core Proposals Scored Across All 8 Criteria

#### Proposal 0: Core Reliability, Data Integrity & Privacy Foundation (P0 Prerequisite)
*Scope:* Fix `HealthCoachBackup` JSON export (v4+ schema covering `health_coach_profile`, `daily_health_logs`, `weight_entries` + `FileProvider` `.json` export/import), fix `HIGH_PROTEIN` cutout, fix `IF_16_8` meal slot overflow (`3/2`), fix `Today's Focus` click bug, wire `wakeTime`/`sleepTime` to reminders, stop `ReclaimViewModel` from auto-seeding unused v3 tables, restore `hideLockScreenText` privacy toggle, expose full weight history/correction UI, add input validation + WCAG/TalkBack fixes, and add explicit general-wellness disclaimers.
- **(1) User Value:** `5/5` — Eliminates silent bugs and prevents permanent data loss on device switch.
- **(2) Product Relevance:** `5/5` — Essential credibility floor before expanding scope.
- **(3) Technical Complexity:** `Medium` — Touches `ReclaimRepository` / `HealthCoachRepository`, `MainActivity`, `HealthHomeAndHabitsScreens`, `ReclaimReminderScheduler`, and `FileProvider` XML.
- **(4) Maintenance Cost:** `Low` — Cleanly removes dead paths and unifies single-source-of-truth logic.
- **(5) Offline Compatibility:** `100% Local` — `FileProvider` + `ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT` (SAF) operate completely offline.
- **(6) Privacy Impact:** `Positive / Risk-Reducing` — Replaces raw `EXTRA_TEXT` JSON dumps with explicit user-initiated file export and restores lock-screen redaction control.
- **(7) Dependencies:** `Zero Paid / Native Only` — AndroidX `FileProvider`, Storage Access Framework, Room `v4+`.
- **(8) Medical vs. Wellness Boundary:** Adds persistent non-medical disclaimer banner/footnote in Onboarding Step 2/4 and Coach (`"General wellness & habit planning only — not medical, clinical, or nutritional advice. Consult a healthcare professional before major diet or exercise changes."`).

---

#### Domain 1: Workout Planning & Joint-Safe Exercise Library (P1)
*Scope:* Turn the currently under-used `JointFilter` (`STANDARD` vs. `LOW_IMPACT`) and binary `workoutDone` toggle into a structured, offline **Exercise & Movement Planner**: curated local JSON/Kotlin catalog of 40–60 bodyweight, walking, mobility, and strength routines tagged by `JointFilter` (knee-safe, back-safe, seated/low-impact, standard), `CoachActivityLevel`, and duration (`10 / 20 / 30 / 45 min`), with an interactive workout timer/session runner, swap-exercise button, progressive weekly plan, and session log persisted in Room.
- **(1) User Value:** `5/5` — Directly answers *"What movement should I do today if my knees hurt?"* and makes `workoutDone` meaningful.
- **(2) Product Relevance:** `5/5` — Completes the missing half of body recomposition (`calorie deficit + protein + resistance/movement`) and fulfills `JointFilter` from `HealthCoachEngine.kt:47-50`.
- **(3) Technical Complexity:** `Medium` — Static bundled exercise catalog + workout session state machine + 2 new Room tables (`workout_templates`, `workout_logs`) + Compose vector/mascot timer UI.
- **(4) Maintenance Cost:** `Low` — Biomechanics/bodyweight fundamentals do not go stale; catalog is versioned in-app.
- **(5) Offline Compatibility:** `100% Local` — All exercise cards, timers, and progression rules live on-device (no video streaming needed; clean vector/pose instructions).
- **(6) Privacy Impact:** `Low` — Workout logs remain strictly in local `reclaim_database` and local JSON backup.
- **(7) Dependencies:** `Zero Paid / Native Only` — Pure Kotlin/Compose + Room; zero video CDNs or fitness SDKs.
- **(8) Medical vs. Wellness Boundary:** Must frame `"Knee / Back Safe"` strictly as **low-impact movement alternatives** rather than orthopedic physical therapy or injury rehabilitation; include pre-session pain-stop guardrail (`"Stop immediately if you feel sharp joint pain, dizziness, or chest discomfort; consult a physician for injuries."`).

---

#### Domain 2: Meal & Food Diary / Local Nutrition Estimator (P1)
*Scope:* Upgrade `Health > Meals` from 3 checkboxes + a 240-char note into an offline **Portion & Meal Diary**: curated offline catalog of ~150–250 common Indian & global home-cooked/tiffin/hostel foods (e.g., roti, dal, paneer, curd, egg, chicken breast, rice, poha, idli, oats, tofu, soya chunks) pre-tagged by `DietPreference` (`Pure Veg`, `Eggetarian`, `Non-Veg`, `Vegan`), serving units (`1 katori`, `1 roti`, `100g`), kcal, and protein/carb/fat estimates; dynamic meal slots matching `MealPattern` (`3 Clean Meals`, `2 Meals + 1 Snack`, `16:8 Window`); plus quick-template `"Repeat Yesterday"` and `"High-Protein Swap"` suggestions tailored to `FoodEnvironment`.
- **(1) User Value:** `5/5` — Solves the #1 drop-off point in diet coaching: knowing roughly how much protein and kcal a normal home/tiffin plate actually had without paying for MyFitnessPal or HealthifyMe.
- **(2) Product Relevance:** `5/5` — Activates `DietPreference`, `MealPattern`, `FoodEnvironment`, and fixes `CutoutRule.HIGH_PROTEIN` (`HealthCoachEngine.kt:17-57`).
- **(3) Technical Complexity:** `Medium–High` — Pre-populated food database/asset seeding, custom food creator, per-meal-slot Room logging (`meal_entries`), and macro aggregation bars.
- **(4) Maintenance Cost:** `Medium` — Requires careful initial QA of household-portion calorie/protein estimates so Indian/global servings are realistic, plus easy user custom-food entry.
- **(5) Offline Compatibility:** `100% Local` — Pre-packaged Room/JSON seed catalog; zero barcode-API or cloud nutrition lookup required.
- **(6) Privacy Impact:** `Low–Medium` — Food logs are personal behavioral data; kept strictly local, included in user-controlled backup, never transmitted.
- **(7) Dependencies:** `Zero Paid / Native Only` — Built-in Kotlin/JSON food dictionary + Room FTS/LIKE search; zero paid nutrition APIs.
- **(8) Medical vs. Wellness Boundary:** Display estimates as **approximate educational nutrition ranges** (`"~420 kcal · ~22g protein"`), never clinical macro prescriptions; enforce safe calorie floor notices (`1,500` Male / `1,200` Female) and avoid red shame badges or sub-floor logging encouragement to mitigate disordered-eating risk. Do not offer disease-specific diets (e.g., diabetes/renal medical nutrition therapy).

---

#### Domain 3: Daily Planning & Time-Blocked Execution (P2)
*Scope:* Reclaim the best of LifeOs's dormant `RECLAIM` heritage (`PlanEngine.kt`, `InsightsEngine.kt`, `AppMetaEntity.dailyCapacityMin` & `bufferPercent`) into a calm, **health-aligned Daily Time-Block & Action Planner**: lets users schedule 2–5 realistic daily blocks (e.g., Morning Walk `25m`, Meal Prep `20m`, Focus Work, Wind-down) inside their actual waking window (`wakeTime`..`sleepTime`) with an automatic buffer guardrail (`overload warning` when planned minutes exceed capacity) and `"Zero-Day / Low-Energy Shrink"` mode (`shrinkTask`, `moveTaskToTomorrow`).
- **(1) User Value:** `4/5` — Bridges intention (*"I want to walk 8,500 steps and sleep by 23:00"*) and calendar reality (*"When in my day does it fit?"*).
- **(2) Product Relevance:** `4/5` — Reconnects `LifeOs` to its broader **"Life Operating System"** name without bringing back cluttered 4-pillar RPG XP/GP gamification.
- **(3) Technical Complexity:** `Medium` — Reuses/simplifies `TaskEntity` + `InsightsEngine` capacity math (`InsightsEngine.kt:85-96`) into a clean daily timeline/time-block sheet.
- **(4) Maintenance Cost:** `Low` — Deterministic time-capacity rules with user-owned blocks.
- **(5) Offline Compatibility:** `100% Local` — Zero Google Calendar sync required (optional future read-only intent or purely self-contained local schedule).
- **(6) Privacy Impact:** `Low` — Daily tasks/blocks stay in local Room DB.
- **(7) Dependencies:** `Zero Paid / Native Only` — Pure Kotlin/Compose + Room + `AlarmManager`/`WorkManager` optional block nudges.
- **(8) Medical vs. Wellness Boundary:** Purely productivity and habit scheduling (no medical boundary issues); keep protective buffer framing (`"Leave 20% breathing room — unsustainable schedules cause burnout"`).

---

#### Domain 4: Habit Intelligence, Adaptive Streaks & Comeback Engine (P1)
*Scope:* Evolve static daily checkboxes into an **Adaptive Habit & Comeback Engine**: (a) track 7-day & 30-day **resilient streaks** (`6/7` On-Plate grace day rather than fragile zero-reset streaks); (b) detect 48h+ inactivity or 2+ missed days and launch a gentle **Comeback Reset Flow** (adapting `InsightsEngine.absenceDays` & `comebackAnchorTaskId` into a 1-step recovery target + guilt-free reset); (c) **Adaptive Pacing**: dynamically recalculate `HealthCoachEngine.buildPlan` off `currentWeightKg` and 14-day actual weight/adherence trend instead of frozen Day-1 `startingWeightKg`, with optional user-approved target recalibration.
- **(1) User Value:** `5/5` — Directly attacks Week-2/Week-3 retention collapse after a missed weekend or travel days, and keeps calorie/water targets accurate as the user loses 10–25 kg.
- **(2) Product Relevance:** `5/5` — Core differentiator for a **"zero-bluff, mentor-driven accountability"** app.
- **(3) Technical Complexity:** `Medium` — Pure Kotlin streak/comeback calculator + adaptive plan recalculation prompt + Room streak/milestone state.
- **(4) Maintenance Cost:** `Low` — Deterministic state machine covered by unit tests.
- **(5) Offline Compatibility:** `100% Local` — Runs on `daily_health_logs` and `weight_entries` locally.
- **(6) Privacy Impact:** `Low` — Behavioral adherence metrics stay on-device.
- **(7) Dependencies:** `Zero Paid / Native Only` — Pure Kotlin domain engine.
- **(8) Medical vs. Wellness Boundary:** Adaptive calorie recalculation must **never drop below `1,500 kcal` (Male) / `1,200 kcal` (Female)** (`HealthCoachEngine.kt:344`), must **never accelerate deficit** to "catch up" after missed days (explicit anti-binge/anti-compensation guardrail!), and must present missed days neutrally (`"Reset forward, never punish"`).

---

#### Domain 5: Rich Offline Analytics & Correlation Insights (P2)
*Scope:* Transform `Health > Overview` and `Sleep` into an offline **Personal Insights Lab**: (a) **7-Day Moving Average Weight Trend** (smoothing daily water/sodium noise) with target trajectory band, X/Y labels, and reachable full weight-history edit/delete sheet (replacing dead `WeightTrackingScreen`); (b) **Cross-Habit Correlations** computed deterministically from `daily_health_logs` (e.g., *"On nights with >= 7.5h sleep, your sugar-free adherence is 88% vs. 42% on < 6.5h"*, *"Your weekly pace tracks -0.6 kg/wk during 6/7 On-Plate weeks"*); (c) **Monthly Wellness Digest** card summarizing sleep, mood, hydration, steps, and consistency.
- **(1) User Value:** `4/5` — Moving-average weight smoothing prevents panic over normal daily scale fluctuations; sleep-craving correlations prove *why* habits matter.
- **(2) Product Relevance:** `5/5` — Turns logged numbers (`steps`, `water`, `sleep`, `mood`, `weight`) into genuine self-knowledge.
- **(3) Technical Complexity:** `Medium` — Pure Kotlin statistical helpers (moving average, conditional adherence rates, linear pace projection) + Compose `Canvas` chart upgrades.
- **(4) Maintenance Cost:** `Low` — Pure math over existing + new daily log columns.
- **(5) Offline Compatibility:** `100% Local` — Zero cloud analytics or remote BI.
- **(6) Privacy Impact:** `Low` — All correlations computed transiently or cached locally.
- **(7) Dependencies:** `Zero Paid / Native Only` — Custom Compose `Canvas` (already used in `ReclaimWeightTrendChart`) + Kotlin math.
- **(8) Medical vs. Wellness Boundary:** Clearly label correlations as **personal observational patterns (`n` logged days)**, not causal clinical diagnoses; frame BMI neutrally as one general reference metric among others (acknowledging muscle mass/frame limits) and include gentle caution if 14-day weight loss exceeds `1.25 kg/wk` (`"Rapid weight change noticed — consider easing deficit or checking in with a doctor"`).

---

#### Domain 6: Expanded Deterministic Offline Mentor Coach (P2)
*Scope:* Upgrade `MentorCoachChatScreen` (`HealthMetricsSleepCoachScreens.kt:538-686`) and `HealthCoachEngine.generateMentorReply` (`461-517`): (a) **Persist chat history in Room** (`coach_messages` table with pruning/export); (b) replace brittle first-match `q.contains(...)` with **multi-intent weighted scoring & synonym matching** (handling Hinglish/everyday phrases, compound queries like *"tired and craving sugar"*, food swaps, joint pain alternatives, plateau troubleshooting, weekly review); (c) generate **proactive context-aware daily micro-briefings** and clickable action chips inside replies (e.g., `[Log +250ml Water]`, `[Start 15m Knee-Safe Walk]`, `[Open Sleep]`) tailored to `CoachStyle` (`DIRECT` vs. `CALM`).
- **(1) User Value:** `4/5` — Makes the signature `"Mentor Coach"` tab feel genuinely smart, continuous across app restarts, and immediately actionable.
- **(2) Product Relevance:** `5/5` — Core brand promise (`"Daily mentor coaching, zero fluff"`).
- **(3) Technical Complexity:** `Medium` — Deterministic intent/entity scorer in Kotlin + Room `coach_messages` entity + interactive action chips in Compose.
- **(4) Maintenance Cost:** `Low–Medium` — Rule/template corpus is deterministic, testable, and easy to extend without model weights or API keys.
- **(5) Offline Compatibility:** `100% Local` — Zero remote LLMs, zero API keys, zero multi-GB local model downloads required.
- **(6) Privacy Impact:** `Low–Medium` — Persisted free-text chat notes may contain personal reflections; stored locally in Room, covered by backup export/clear-chat control.
- **(7) Dependencies:** `Zero Paid / Native Only` — Pure Kotlin NLU rules/templates + Room.
- **(8) Medical vs. Wellness Boundary:** Add deterministic **safety/triage intent rules**: if user query mentions chest pain, fainting, eating-disorder keywords, self-harm, pregnancy, or chronic disease medication, immediately bypass diet/exercise coaching and display a calm non-diagnostic notice advising qualified medical care.

---

### 3.4 8-Criteria Comparative Scoring Matrix

*(Scores: User Value & Product Relevance `1–5` higher is better; Complexity & Maintenance `Low / Med / High`)*

| Proposal | (1) User Value | (2) Product Relevance | (3) Tech Complexity | (4) Maint. Cost | (5) Offline Compat. | (6) Privacy Impact | (7) Dependencies | (8) Medical / Wellness Boundary | Priority |
|---|---|---|---|---|---|---|---|---|---|
| **0. Core Reliability, Export & Safety Fixes** | **5/5** | **5/5** | Med | Low | 100% Local | Positive (fixes leak/loss) | Zero Paid / Native | Explicit non-medical disclaimers | **P0** |
| **1. Workout Planning & Joint-Safe Library** | **5/5** | **5/5** | Med | Low | 100% Local | Low | Zero Paid / Native | Low-impact wellness != PT; pain-stop rule | **P1** |
| **2. Meal & Food Diary / Local Estimator** | **5/5** | **5/5** | Med–High | Med | 100% Local | Low–Med | Zero Paid / Native | Approx. educational ranges; floor & ED guard | **P1** |
| **4. Habit Intelligence & Comeback Engine** | **5/5** | **5/5** | Med | Low | 100% Local | Low | Zero Paid / Native | No catch-up deficit; safe calorie floors | **P1** |
| **5. Rich Offline Analytics & Correlations** | **4/5** | **5/5** | Med | Low | 100% Local | Low | Zero Paid / Native | Observational patterns != diagnosis; rapid-loss alert | **P2** |
| **6. Expanded Deterministic Mentor Coach** | **4/5** | **5/5** | Med | Low–Med | 100% Local | Low–Med | Zero Paid / Native | Symptom/medical keyword safety triage | **P2** |
| **3. Daily Planning & Time-Blocked Exec.** | **4/5** | **4/5** | Med | Low | 100% Local | Low | Zero Paid / Native | Capacity buffer against burnout | **P3** *(or late P2)* |

---

## 4. Prioritized Product Strategy Summary (Feeding `05-feature-roadmap.md`)

1. **P0 — Fix Trust, Data Integrity & Safety First (Phase 0–1):**
   - Repair JSON backup export/import to include `health_coach_profile`, `daily_health_logs`, `weight_entries` via `FileProvider`/SAF; stop silent v3 starter seeding on launch.
   - Fix all verified daily-loop bugs (`Today's Focus` click target, `IF_16_8` `3/2` meal overflow, `HIGH_PROTEIN` dead cutout, `Edit Profile` weight overwrite, `Set` steps validation, `wakeTime`/`sleepTime` reminder wiring, lock-screen privacy toggle, reachable weight history editing).
   - Ship clear **General Wellness / Non-Medical Guidance** disclaimers across onboarding, targets, and coach.
2. **P1 — Complete the Core Health Transformation Loop (Phases 2–3):**
   - **Habit Intelligence & Adaptive Comeback Engine:** `6/7` resilient streaks, 48h guilt-free comeback flow, and weight-responsive adaptive target recalculation.
   - **Meal & Food Diary / Local Nutrition Estimator:** Offline Indian/global food catalog, dynamic `MealPattern` slots, macro estimation, and `FoodEnvironment` swaps.
   - **Workout Planning & Joint-Safe Library:** Offline knee/back-safe and standard exercise catalog, session timer, and progressive movement tracking.
3. **P2 — Deepen Intelligence & Mentor Continuity (Phases 4–5):**
   - **Rich Offline Analytics & Correlations:** 7-day moving-average weight chart with axis/target labels, sleep-vs-adherence correlations, and monthly wellness digest.
   - **Expanded Deterministic Mentor Coach:** Room-persisted chat history, weighted multi-intent NLU, actionable reply chips, and medical-triage safety rules.
4. **P3 — Expand to Holistic Daily Execution (Phase 6):**
   - **Daily Planning & Time-Blocked Execution:** Reclaim `InsightsEngine` capacity/buffer ergonomics into a calm, health-aligned daily schedule without re-introducing v1 RPG clutter.
