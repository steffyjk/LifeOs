# LifeOs (`com.steffy.reclaim`) — UI/UX Upgrade & Calming Design System Specification

**Prepared by:** Team D (UI/UX Design Director) & Team E (Health & Habit Product Specialist)  
**Repository Baseline:** `D:\STEFFY\Projects\reclaim` (commit `8a14386`, Android namespace `com.steffy.reclaim`)  
**Cross-Referenced Documents:** [`01-product-assessment.md`](01-product-assessment.md), [`02-codebase-audit.md`](02-codebase-audit.md) (`AUD-*`), [`07-technical-debt.md`](07-technical-debt.md) (`TD-*`)  
**Constraints:** Analysis-only specification (zero code modifications now); 100% offline-first; zero paid third-party APIs, paid fonts, or cloud services.

---

## Verification & Environment Notice

- Every file path, Compose symbol, color token, dimension, and resource name cited in this document was verified directly by static inspection of commit `8a14386`.
- As recorded in [`01-product-assessment.md`](01-product-assessment.md) and [`02-codebase-audit.md`](02-codebase-audit.md), sandbox Gradle execution is blocked (`Access is denied` on `.lck` / `native-platform.dll`); no live UI screenshot or Compose UI test run was executed in this environment.

---

## 1. Design Philosophy & Brand Preservation

### 1.1 Preserving the Signature LifeOs Visual Identity
LifeOs's strongest emotional differentiator (`01-product-assessment.md §1.3`) is that it looks and feels like a **warm, approachable personal companion** rather than a sterile clinical spreadsheet or aggressive fitness drill sergeant. The upgrade preserves this core identity verbatim:

1. **Signature Pastel Lavender-Pink Frosted-Glass Backdrop (`ReclaimPastelBackdrop`, `Color.kt:56-58`):**
   - Preserve the 3-stop diagonal gradient (`PastelLavenderBg` `#E8D5FA` → `PastelMidBg` `#F5E6F6` → `PastelPinkBg` `#FCE3EE`) as the canonical Daylight canvas across onboarding, tabs, and sub-routes.
   - Preserve translucent frosted-glass cards (`ReclaimGlassCard`, `ReclaimPastelComponents.kt:97-126`) with crisp `1.dp` luminous borders (`PastelGlassBorder` `#EBFFFFFF`) and soft violet ambient shadows (`PastelPurpleMid` `#865CF0`).
   - Preserve the signature purple gradient pill CTA (`ReclaimGradientButton`, `PastelPurpleStart` `#9C7CF8` → `PastelPurpleMid` `#865CF0` → `PastelPurpleEnd` `#7648E5`).

2. **5-Expression 3D Mascot Companion (`MascotExpression`, `ReclaimPastelComponents.kt:65-71`):**
   - Retain all 5 verified `drawable-nodpi` PNG sprites (`640x739` px) and the adaptive launcher foreground (`mascot_launcher_fg.png`, `432x432` px) without replacing the character style:
     - `HAPPY` (`mascot_happy.png`) — Welcome onboarding hero, Home dashboard greeting (while items remain), Comeback reset greeting.
     - `FOCUSED` (`mascot_focused.png`) — Body & Goal setup (`BodyAndGoalStep`), Workout session runner, Daily Planner time-blocking.
     - `PROUD` (`mascot_proud.png`) — Plan Ready preview (`TargetPreviewStep`), Home `100%` daily plate completion, Monthly Milestone unlocked.
     - `SLEEPY` (`mascot_sleepy.png`) — Sleep & Night Check-In screen (`CoachSleepAndCheckInScreen`), Evening Dark Lavender mode header.
     - `COACH` (`mascot_coach.png`) — Food & Routine setup (`FoodAndRoutineStep`), Mentor Coach screen (`MentorCoachChatScreen`), Analytics insights header.
   - Keep the signature **top-crop peeking motif** (`peekTopCrop = true`, `ReclaimPastelComponents.kt:207-212`) on `Home`, `TargetPreviewStep`, and `Sleep` cards as a recognizable brand signature—while ensuring the peeking sprite never overlaps interactive hit targets or clips under large font scaling (`§2.4`).

### 1.2 Calming, Low-Friction, Zero-Guilt Wellness Principles
- **Calm Over Clutter:** Keep the top-level navigation bar strictly at **5 tabs** (`Home`, `Habits`, `Health`, `Coach`, `Sleep` in `Screen.kt:13-22`). New major domains (Workout Library, Food Diary, Daily Planner, Analytics/Weight History) integrate cleanly as contextual sub-routes and bottom sheets (`§3.3`), avoiding an overwhelming 8-tab bar or v1 RPG XP/GP gamification clutter.
- **One-Tap Forward, One-Tap Undo:** Every quick logging action (`+250ml`, `+1k steps`, `+Meal`) must be paired with an effortless correction path (`-250ml` / Snackbar `"Undo"`), eliminating fear of mis-taps (`AUD-D03`).
- **Resilient Consistency Framing:** Reinforce `DailyHealthLog.isOnPlateDay` (`>= 75%` completion, `6/7` weekly goal) with calm encouragement. Missed days trigger a **guilt-free Comeback Reset** (`"Reset forward"`), never red shame badges, broken-streak punishment, or accelerated catch-up calorie deficits (`01-product-assessment.md §3.3 Domain 4`).
- **Tone Alignment (`CoachStyle`):** Visual containers remain calm across both `DIRECT` (`Direct Mentor`) and `CALM` (`Calm Mentor`) modes; copy density and nudge phrasing adapt cleanly to the user's selected `CoachStyle`.

### 1.3 Medical-Advice vs. General-Wellness Microcopy Rules (`AUD-E01`, `TD-17`)
Active `feature/coach/` screens currently lack any non-medical boundary notice (`AUD-E01`), unlike dormant `PlanEngine.kt:119`. Every health calculation, workout cue, food estimate, and coaching reply must enforce these UI/microcopy rules:

| Surface | Mandatory Wellness Boundary Copy & UX Rule |
|---|---|
| **Onboarding Step 1 (`WelcomeStep`)** | Concise footer note above/below CTA: *"Offline personal wellness & habit planner — not medical, clinical, or dietary advice."* |
| **Onboarding Step 2 (`BodyAndGoalStep`) & Step 4 (`TargetPreviewStep`)** | Non-dismissible subtle pill/footnote inside the plan preview card before `"Lock Plan & Start Day 1"`: *"Estimates use general Mifflin-St Jeor wellness formulas. Consult a qualified healthcare professional before major diet or exercise changes."* |
| **Pace Guardrail Banner (`> 0.75 kg/wk` & `> 1.0 kg/wk`)** | Tiered warm amber warning (`PastelWarningBg` / `PastelWarningInk`), never alarmist red; frames `1500` kcal (Male) / `1200` kcal (Female) floors as protective guardrails and recommends extending the timeline rather than undereating (`AUD-E02`). |
| **Workout Library & Session Runner (New)** | Pre-session safety banner on `LOW_IMPACT` & `STANDARD` routines: *"General movement guide (not physical therapy). Stop immediately if you feel sharp joint pain, dizziness, or chest discomfort."* |
| **Meal & Food Diary Estimator (New)** | Prefix all computed totals with `~` (`"~420 kcal · ~22g protein"`) and caption `"Approximate household-portion estimate"`. Never display red deficit-shame alerts or encourage logging below safe calorie floors. |
| **Analytics & Correlations (New)** | Frame BMI neutrally (`"General reference index — doesn't reflect muscle or frame"`). Label correlations `"Personal pattern across N logged days"` (observational, non-diagnostic). Show a calm healthcare check-in banner if 14-day weight loss exceeds `1.25 kg/wk`. |
| **Mentor Coach Chat (`MentorCoachChatScreen`)** | Persistent subtle subtitle/info chip + deterministic safety-triage card when symptom/medical/disordered-eating terms appear, redirecting to qualified medical care instead of giving diet/workout advice. |

---

## 2. Cohesive Design System Upgrade

### 2.1 Color & Surface Tokens (`Color.kt`, `ReclaimTokens.kt`, `Theme.kt`)
**Audit Diagnosis (`AUD-D01`, `AUD-D02`, `TD-22`):**
1. Active screens import top-level `Pastel*` globals directly (`HealthHomeAndHabitsScreens.kt:55-63`, `HealthMetricsSleepCoachScreens.kt:60-70`) and bypass `MaterialTheme.colorScheme`.
2. Multiple raw hex literals appear inline: `Color(0xFFDCD0F2)` (`HealthOnboardingScreens.kt:674`), `Color(0xFFE5F4E6)` (`HealthHomeAndHabitsScreens.kt:413`), `Color(0xFFFCEAD9)` (`452`), `Color(0xFFC2687A)` (`HealthMetricsSleepCoachScreens.kt:150`), `Color(0xFFD9C8F0)` (`331`), `Color(0xFFBD9CFA)`/`0xFF7D4BE8`/`0xFF5B32BA` (`393`), `Color(0xFFE2CEFA)` (`446`), and `moodBgs` (`492`).
3. `MainActivity.kt:86` locks `ReclaimTheme(themeMode = ThemeMode.DAYLIGHT)`, stranding `SageDarkColors` and `ObsidianColors` (`Theme.kt:26-57`).
4. `PastelSuccessGreen` (`#35925E`) and `PastelMutedText` (`#6E5F86`) fail or hover below WCAG AA (`4.5:1`) when rendered over translucent `PastelGlassSurface` (`0xB8FFFFFF` = 72% white composited over `#E8D5FA`..`#FCE3EE` ≈ `#F4ECF7`).

#### WCAG AA Contrast Audit & Token Calibration (Daylight Lavender-Pink)
*Composite glass reference background:* `PastelGlassSurface` (`#FFFFFF` at 72% alpha over `#F2E4FA`) ≈ `#FBF8FE`; `PastelGlassStrong` (84% alpha) ≈ `#FDFCFF`; worst-case bare lavender gradient (`#E8D5FA`) for backdrop text.

| Token Role | Current Hex (`Color.kt` / Inline) | Current Contrast on Glass / Bg | Upgraded Token Value | Upgraded Contrast | Target WCAG Standard & Usage |
|---|---|---|---|---|---|
| `textPrimary` (`PastelPlumText`) | `#261D3A` | `~14.2:1` (Glass) / `~11.6:1` (Bg) | `#261D3A` *(Keep)* | `>= 11.6:1` | AA/AAA (`4.5:1+`) — headings, body, values |
| `textSecondary` (`PastelMutedText`) | `#6E5F86` | `~5.3:1` (Glass) / **`~4.3:1` (Lavender Bg)** | **`#584A70`** | `~7.4:1` (Glass) / **`~6.0:1` (Bg)** | AA (`>= 4.5:1`) — subtitles, helper text, unselected nav labels |
| `brandPrimary` (`PastelPurpleEnd` / `DaylightPrimary`) | `#7648E5` / `#7B48E8` | `~5.3:1` (Glass) / `~4.4:1` (Bg) | **`#6B3CE0`** *(or `#6738DC` for small labels)* | `~6.4:1` (Glass) / **`~5.2:1` (Bg)** | AA (`>= 4.5:1`) — active tab text, links, unit tags |
| `statusSuccessInk` (`PastelSuccessGreen`) | `#35925E` | **`~3.4:1` (Glass)** — **FAILS AA** | **`#226F45`** *(keep `#35925E` only for large icons/bars >= 3:1)* | **`~5.7:1` (Glass Surface) / `4.47:1` (bare Bg — use `>=14sp` bold or `#1F6840` on bare gradient)** | AA (`>= 4.5:1`) — `"Now X kg · Y left"`, `"Target met"`, workout checkmarks |
| `statusWarningInk` (`PastelWarningInk`) | `#7A4909` | `~6.5:1` on `PastelWarningBg` (`#FFF4E3`) | `#7A4909` *(Keep)* | `~6.5:1` | AA (`>= 4.5:1`) — pace guardrail, sleep insight banner |
| `statusRoseInk` *(replaces inline `0xFFC2687A`)* | `#C2687A` | **`~3.7:1` (Glass)** — **FAILS AA** | **`#9E4257`** | **`~5.6:1` (Glass)** | AA (`>= 4.5:1`) — Target BMI label (`CoachHealthScreen:150`) |
| `statusErrorInk` *(new semantic token)* | *(absent)* | — | **`#B32645`** on `#FDECEF` | `~6.1:1` | AA (`>= 4.5:1`) — inline step/weight/time errors |
| `glassSurface` / `glassStrong` | `0xB8FFFFFF` / `0xD6FFFFFF` | Good | `0xC7FFFFFF` (78%) / `0xE0FFFFFF` (88%) | Improved legibility | Better foreground separation over scroll content |
| `fieldBorderUnfocused` *(replaces inline `0xFFDCD0F2` / `0xFFD9C8F0`)* | `#DCD0F2` / `#D9C8F0` | `~1.3:1` | **`#B9A4DE`** (`outline`) | `~2.4:1` + `1.5.dp` stroke (`>= 3:1` vs dark/selected) | Clearer input & unchecked-circle affordances |

#### Semantic Token Architecture (`LocalReclaimTokens` in `Theme.kt` / `ReclaimTokens.kt`)
Replace direct top-level `Pastel*` global imports in feature screens with a `@Immutable data class ReclaimDesignTokens` provided via `CompositionLocalProvider(LocalReclaimTokens provides tokens)` inside `ReclaimTheme` and exposed via `ReclaimTheme.tokens`:
- **Backdrop Gradient:** `backdropGradient: List<Color>` (3 stops)
- **Glass Surfaces:** `glassSurface`, `glassStrong`, `glassBorder`, `glassShadow`, `bottomNavBg`
- **Text Hierarchy:** `textPrimary`, `textSecondary`, `textOnBrand`, `brandAccent`, `brandGradient: List<Color>`
- **Semantic Status:** `successInk`, `successContainer`, `warningGradient`, `warningInk`, `errorInk`, `errorContainer`, `roseAccentInk`
- **Domain Tile Tints:** `tileStepsBg`, `tileSleepBg`, `tileWaterBg`, `tileMealBg`, `tileWorkoutBg` (replaces inline `0xFFE5F4E6`), `tileCutoutBg` (replaces inline `0xFFFCEAD9`), `tilePlannerBg`
- **Charts & Sleep Orb:** `chartLine`, `chartFillTop`, `chartFillBottom`, `chartTargetLine`, `chartMovingAvg`, `sleepOrbGradient: List<Color>` (replaces inline `0xFFBD9CFA`/`0xFF7D4BE8`/`0xFF5B32BA`), `sleepBarGradient: List<Color>`
- **Mood Scale (`1..5`):** `moodContainers: List<Color>` (tokenizes `moodBgs` at `HealthMetricsSleepCoachScreens.kt:492` + paired accessible `moodContentInk`)

#### Optional Calming Evening / Dark Lavender Mode (`ThemeMode.EVENING_LAVENDER`)
To support late-night `Sleep & Night Check-In` logging without blinding white glass (`AUD-D01`, `AUD-D04`), introduce a user-selectable appearance preference (`Daylight Pastel` [default] | `Evening Dark Lavender` | `System`) inside `Coach` preferences:
- **Backdrop Gradient:** `#161224` → `#1E1730` → `#251B35` (deep muted plum-lavender, avoiding harsh `#000000` OLED smear).
- **Glass Surfaces:** `glassSurface = Color(0xCC28203D)`, `glassStrong = Color(0xE631274A)`, `glassBorder = Color(0x3DEDE2FF)`.
- **Text & Accents:** `textPrimary = Color(0xFFF3EEFC)` (`~12.8:1` on surface), `textSecondary = Color(0xFFC2B5DA)` (`~7.1:1`), `brandAccent = Color(0xFFB59CFF)` (`~6.2:1`), `successInk = Color(0xFF6CD99D)` (`~8.2:1`), `warningInk = Color(0xFFF7C97E)` on `#382B19`.
- **Mascots:** Transparent `640x739` PNGs render cleanly on dark plum surfaces with a subtle soft radial halo behind the sprite (`Color(0x29B59CFF)`) to maintain depth.

---

### 2.2 Typography & Localization (`Type.kt`, `strings.xml`)
1. **Zero-Paid Font Strategy (`AUD-D04`):**
   - Keep zero paid font licenses or network font downloads (`DownloadableFonts` / Google Fonts network fetches would violate offline-first / zero-network guarantees).
   - **Option A (Zero binary footprint):** Retain clean system geometric/humanist sans (`FontFamily.SansSerif` in `Type.kt`) with refined weights and line-heights.
   - **Option B (Recommended visual polish, 100% offline/free):** Bundle a single open-source SIL OFL font family (`Plus Jakarta Sans` or `Nunito` Regular/SemiBold/Bold/ExtraBold) directly in `app/src/main/res/font/` (~350 KB total) so headlines and rounded numerals look identical across Xiaomi, Samsung, Pixel, and Motorola OEMs.
2. **Tabular Numerals (`tnum`) for Live Health Metrics:**
   - Apply `fontFeatureSettings = "tnum"` in `Type.kt` (via a `ReclaimNumericStyles` helper or `tabular` text style modifier) on all changing numbers: weight (`95.0 kg`), steps (`8,500`), water (`3.2 L`), calories (`1,850 kcal`), protein (`105g`), workout countdown timers (`00:45`), and sleep hours (`7.5h`). This prevents horizontal jitter during `+250ml` / `+1k` taps and countdown ticks.
3. **Typography Scale Refinements (`Type.kt:8-71`):**
   - Keep `labelSmall` at `12.sp` minimum (already `12.sp` at `Type.kt:66`—do not shrink below `12.sp` for readability).
   - Add `displayNumeric` (`32.sp`, `ExtraBold`, `tnum`) for Hero Daily Progress (`3 / 7`), Weight Card (`95.0 kg`), and Sleep Orb (`7.5h`).
4. **Full `strings.xml` Externalization (`AUD-D01`, `TD-22`):**
   - Move 100% of hardcoded English strings in `HealthOnboardingScreens.kt`, `HealthHomeAndHabitsScreens.kt`, `HealthMetricsSleepCoachScreens.kt`, and `HealthCoachEngine.kt` UI labels into `app/src/main/res/values/strings.xml` using positional format args (`%1$.1f kg`, `%1$d/%2$d`) and `<plurals>` (`"%d item left"` / `"%d items left"`, replacing `"item(s)"` at `HealthHomeAndHabitsScreens.kt:156`).
   - Retire unused legacy mock strings in `strings.xml:21-126` only after legacy v1 screens are removed (`TD-01`).

---

### 2.3 Spacing, Elevation, Shapes & Touch Targets (`ReclaimTokens.kt`)
Standardize all screens on `ReclaimSpace` and `ReclaimRadius` (`ReclaimTokens.kt:5-20`), eliminating ad-hoc `13.dp`, `14.dp`, `18.dp`, `20.dp`, `22.dp`, `24.dp` drift (`AUD-D01`):

| Token | Value | Canonical Usage |
|---|---|---|
| `ReclaimSpace.xs` / `sm` / `md` / `lg` / `xl` / `xxl` | `4.dp` / `8.dp` / `12.dp` / `16.dp` / `20.dp` / `24.dp` | Screen horizontal gutter = `16.dp` (`lg`), card internal padding = `16.dp` (`lg`) or `12.dp` (`md` compact), list item gap = `12.dp` (`md`) |
| `ReclaimRadius.chip` | `10.dp` (or `pill` `50%`) | Small icon badges (`LiveQuickTile`, `HabitActionCard`), inline tags |
| `ReclaimRadius.button` | `14.dp` | `OutlinedTextField`, warning banners, secondary action buttons |
| `ReclaimRadius.card` | **`20.dp`** *(unified from `18/20/22.dp`)* | Standard `ReclaimGlassCard`, `HabitActionCard`, chat bubbles |
| `ReclaimRadius.hero` | `24.dp` | `Coach` hero banner, strong summary cards, bottom sheets |
| `ReclaimRadius.pill` | `50` (`CircleShape` / `50%`) | `ReclaimGradientButton`, `ReclaimPillChip`, progress bars |

- **Elevation & Borders:** `ReclaimGlassCard` uses `shadowElevation = 6.dp` (or `10.dp` when `strong = true`) in Daylight mode and `0.dp` shadow + `1.dp` luminous border in Evening Dark Lavender mode (shadows look muddy on dark surfaces).
- **Minimum `48.dp` Touch Targets (`AUD-D02`):**
  - `CoachSleepAndCheckInScreen:506` mood buttons: enlarge visual/hit target from `44.dp` to **`48.dp`**.
  - `ReclaimPillChip` (`ReclaimPastelComponents.kt:182-198`): apply `.defaultMinSize(minHeight = 48.dp)` (using a `36.dp` visible pill inside a `48.dp` touch box or `minHeight = 40.dp` with `Modifier.minimumInteractiveComponentSize()`) so horizontal chip rows stay compact visually while guaranteeing `48x48.dp` touch bounds.
  - `HabitActionCard` trailing chip (`+500ml`, `Set`, `-250ml`): enforce `48.dp` minimum height/width touch area separated cleanly from the parent card click.

---

### 2.4 Accessibility (TalkBack, Font Scaling, Motion) (`AUD-D02`)
1. **Mascot Content Descriptions & Decorative Suppression:**
   - Meaningful companion headers (`WelcomeStep`, `Coach` hero) announce localized `contentDescription` (e.g., `"LifeOs companion looking proud — all daily items complete"`).
   - Purely decorative peeking crops (`Home` top-right peek, `Sleep` card peek) set `contentDescription = null` (or merge into parent card summary) so TalkBack doesn't interrupt navigation with repetitive `"Happy LifeOs companion"` announcements.
2. **Chart Accessibility (`ReclaimWeightTrendChart` & `7-Day Sleep` Bars):**
   - Replace static `"Weight progress chart"` (`ReclaimPastelComponents.kt:266`) with a rich dynamic summary: e.g., `"Weight trend across 14 entries: started at 95.0 kg, latest 89.2 kg, target 70.0 kg, down 0.7 kg over 7 days."`
   - Merge the 7-day sleep bar `Row` (`CoachSleepAndCheckInScreen:432-451`) into day-by-day `semantics(mergeDescendants = true)` items (`"Monday: 7.5 hours slept, target met"`).
3. **Custom Controls & Semantics (`mergeDescendants = true`):**
   - **`PastelCheckCircle` (`ReclaimPastelComponents.kt:331-358`):** Wrap parent row (`HabitActionCard`, `Today's Focus`, roadmap items) with `Modifier.semantics(mergeDescendants = true)` + `stateDescription = if (checked) "Completed" else "Not completed"`, and hide the inner `"✓"` text from accessibility (`clearAndSetSemantics {}` or vector `Icons.Filled.Check` with `contentDescription = null`).
   - **`MealCircleChip` (`HealthMetricsSleepCoachScreens.kt:315-343`):** Set full meal name (`"Breakfast"`, `"Lunch"`, `"Dinner"` / pattern-aware label) + `toggleableState` (`ToggleableState(done)`) instead of reading `"🥗"` + `"B ✓"`.
   - **Mood Radio Group (`CoachSleepAndCheckInScreen:501-516`):** Add `selectableGroup()` on the `Row` and `selectable(selected = selected, role = Role.RadioButton)` + `contentDescription = "Mood 1 of 5: Very tough"` .. `"Mood 5 of 5: Great"`, never relying on raw emoji speech output.
   - **Numeric Steppers (`LiveQuickTile`):** Announce full value + action (`"Water: 1.5 liters of 3.0 liters. Double tap to add 250 milliliters"`).
4. **Font Scaling (`1.0x` to `2.0x` Accessibility Text):**
   - Remove fixed-height constraints on text-bearing containers (`CoachSleepAndCheckInScreen:435` bar container height uses flexible weight above labels; `LiveQuickTile` uses `FlowRow` or 2x2 grid wrap when `LocalDensity.current.fontScale >= 1.35f` so 4 side-by-side tiles never clip `"8.5k"` or `"+250ml"` on narrow 360dp screens).
   - `ReclaimGradientButton` uses `defaultMinSize(minHeight = 50.dp)` without `maxLines = 1` so wrapped labels stay legible at `2.0x` scale.
5. **Reduced Motion Support:**
   - Read `Settings.Global.ANIMATOR_DURATION_SCALE` (or `LocalReducedMotion` CompositionLocal): when `durationScale == 0f`, disable `animateFloatAsState` tween in `ReclaimPastelProgressBar` (`ReclaimPastelComponents.kt:233`), `AnimatedContent` crossfades (`ReclaimNavGraph.kt:133`), and any workout pulse/breathing rings (`snap()` immediately).

---

### 2.5 Component Hierarchy & System States (`core/designsystem/`)
Consolidate `core/ui/` (`AUD-D04`, `TD-03`) by retiring `ReclaimComponents.kt` and `ReclaimV1Components.kt` once v1 screens are removed, and promoting a single canonical pastel kit under `core/designsystem/`:

| Component | Purpose & Key Upgrade |
|---|---|
| `ReclaimPastelBackdrop` | Theme-aware 3-stop gradient (Daylight Pastel or Evening Dark Lavender). |
| `ReclaimGlassCard` | Unified `ReclaimRadius.card` (`20.dp`), `ReclaimSpace.lg` padding, optional `strong` surface, optional `onClick` with `48.dp` min height & semantics. |
| `ReclaimGradientButton` / `ReclaimSecondaryButton` | Primary pill CTA + pastel-styled `OutlinedButton` (fixing raw Material `Button` in `AlertDialog` at `CoachHabitsScreen:493` & `CoachHealthScreen:297`). |
| `ReclaimPillChip` | Accessible filter/selection pill with `minimumInteractiveComponentSize()`. |
| `ReclaimNumericStepper` *(New)* | Compact `[-]` / `[Value]` / `[+]` control for water (`-250ml` / `+250ml`), sleep (`-0.5h` / `+0.5h`), and food portions (`0.5x`..`3x`). |
| `ReclaimWeightTrendChart` *(Upgraded)* | Uses `Modifier.drawWithCache` (`AUD-I02`, `TD-18`), adds min/max Y-axis kg labels, start/end date ticks, dashed target weight line, optional 7-day moving-average overlay, and touch-scrub / tap point tooltip (`AUD-D03`). |
| `ReclaimEmptyStateCard` *(New)* | Mascot (`FOCUSED` or `HAPPY`) + calm 1-line explanation + single CTA (e.g., Weight History empty, Food Diary empty day, Workout search no results). |
| `ReclaimLoadingSkeleton` *(New)* | Soft translucent lavender shimmer-free pulse placeholders (respecting reduced motion) replacing plain centered `CircularProgressIndicator` (`ReclaimNavGraph.kt:112`) on initial load. |
| `ReclaimInlineErrorText` & `ReclaimDisclaimerBanner` *(New)* | Consistent accessible error callout (`statusErrorInk` on `errorContainer`) and subtle non-medical wellness boundary banner. |

**Feedback & Error State Rules (`AUD-B04`, `AUD-C04`, `TD-12`):**
- **Inline Validation:** Step dialog (`0..50,000`), Weight dialog (`30.0..300.0`, max 1 decimal via `WeightValidation`), `wakeTime`/`sleepTime`, and `mealNotes`/`nightNote` (`0/240` and `0/280` live character counters) validate inline before dismissing or truncating.
- **Post-Commit Snackbars:** Emit Snackbars (`"Weight saved"`, `"Meal note saved"`, `"Undo"` for `+250ml`/`+1k steps`) **only after** `HealthCoachRepository` Room transactions succeed via `Channel<UiEvent>` (`receiveAsFlow()`), never optimistically before persistence commits (`MainActivity.kt:154-165`).

---

## 3. Screen-by-Screen UI/UX Upgrade Specification

### 3.1 Onboarding Flow (Steps 1–4 — `HealthOnboardingScreens.kt`)

| Step | Current Gap / Bug (`AUD-*`) | Upgraded UI/UX Specification |
|---|---|---|
| **Step 1: `WelcomeStep`** (`128-189`) | No wellness disclaimer (`AUD-E01`); unexternalized copy (`AUD-D01`). | Keep `LifeOs` title, `HAPPY` mascot (`216.dp`), and `"Small Steps for Better Health"` frosted card. Add a concise, readable wellness-boundary footnote inside the card above `"Get Started"` (*"Offline wellness & habit planner — not medical or dietary advice."*). |
| **Step 2: `BodyAndGoalStep`** (`192-356`) | Unrounded BMI differs from `buildPlan` (`AUD-E02`); pace guardrail only triggers `> 1.0 kg/wk` (`AUD-E02`); `Edit Profile` drops `currentWeightKg` edit (`AUD-C03`). | 1. **Unified BMI & Pace Readout:** Call `HealthCoachEngine.computeLiveMetrics()` so live BMI matches `TargetPreviewStep` (`round1`) with `tnum` typography.<br>2. **Tiered Non-Blocking Pace Guardrail:** Show soft info note at `0.76–1.0 kg/wk` (*"Brisk pace — prioritize protein & sleep"*), and warm amber banner at `> 1.0 kg/wk` (*"Ambitious pace — Coach caps deficit safely and locks calorie/protein floors; consider adding 1–2 months"*), plus a quick `"Extend Timeline"` suggestion chip without blocking user choice.<br>3. **Edit Mode Clarity:** When `canCancel == true` (from `Edit Profile & Goal`), title reads `"Update Profile & Goal"` and saving persists updated `currentWeightKg` into today's weight log (`AUD-C03`). |
| **Step 3: `FoodAndRoutineStep`** (`360-509`) | `wakeTime`/`sleepTime` are unvalidated text (`AUD-C04`, `AUD-F02`); `MealPattern` slots unclear (`AUD-C02`); `CutoutRule.HIGH_PROTEIN` breaks downstream (`AUD-A02`). | 1. **Time Pickers for `wakeTime` & `sleepTime`:** Replace free-text `OutlinedTextField`s with clickable `ReclaimGlassCard` / outlined time chips opening Material 3 `TimePickerDialog` (formatted `HH:mm`, validated to prevent `"9pm"`/`"25:99"`). Add helper note: *"Also sets your Morning & Evening reminder times."*<br>2. **Clear `MealPattern` Slot Previews:** Under each chip (`3 Clean Meals`, `2 Meals + 1 Snack`, `16:8 Window`), display live slot preview caption (e.g., `IF 16:8 → Meal 1 (12 PM) · Meal 2 (8 PM)`).<br>3. **Fixed `CutoutRule.HIGH_PROTEIN`:** Keep `"High-Protein Focus"` selectable and surface it in `Habits` and daily plate checks (`AUD-A02`). |
| **Step 4: `TargetPreviewStep`** (`512-623`) | No wellness disclaimer (`AUD-E01`); Months `5..12` generic (`AUD-E05`); capped safe pace vs. goal horizon mismatch (`AUD-E02`). | 1. **Clear Target Framing:** In `Daily` / `Weekly` / `Monthly` tabs, distinguish `"Goal Horizon"` vs. `"Estimated Safe Pace"` when calorie floors (`1500`/`1200`) cap daily deficit.<br>2. **12-Month Progressive Roadmap:** Render specific phase milestones across Months `1..12` including final-month maintenance transition (`AUD-E05`).<br>3. **Mandatory Wellness Notice:** Display a calm frosted notice banner immediately above `"Lock Plan & Start Day 1"` (`AUD-E01`). |

---

### 3.2 Existing 5 Phase-2 Tabs Upgraded

#### Tab 1: `Home` (`CoachHomeScreen`, `HealthHomeAndHabitsScreens.kt:68-336`)
- **Top Header:** Keep avatar initial, `"Week · X/6 On-Plate"` chip (plus resilient streak badge e.g. `"🔥 4d"` when `streak >= 2`), and `"Night Check-In"` / `"Submitted ✓"` pill.
- **Comeback Banner (Domain 4, Conditional):** When `absenceDays >= 2`, show a calm top card with `HAPPY` mascot: *"Welcome back — ready for a gentle 1-step reset today?"* with `[Reset Forward]` chip (no guilt, no catch-up deficit).
- **Peeking Mascot + Daily Progress Card:** Keep `HAPPY`/`PROUD` top-crop peek over `Daily Progress` (`done / total` + percentage with `tnum` + `ReclaimPastelProgressBar`). Compute `plateChecks` once via `remember(log, profile)` (`AUD-I02`).
- **4 Live Quick-Tap Tiles (`LiveQuickTile`):**
  - `Steps`: `+1k steps` tap; triggers Snackbar `"Added 1,000 steps [Undo]"` (or compact `-` pill on long-press/sub-row).
  - `Sleep`: Displays `7.5h` or `--`; taps into `Sleep` tab.
  - `Water`: `+250ml` tap; triggers Snackbar `"Added 250ml [Undo]"` (`AUD-D03`).
  - `Meals`: **Fix `IF_16_8` `3/2` Overflow (`AUD-C02`):** Bound `nextMealSlot` strictly to `1..profile.mealPattern.mealCount`. When all pattern slots are complete (`2/2` or `3/3`), tapping `+Meal` opens the `Meal Quick-Log` sheet (or `Health -> Meals`) instead of toggling slot 3 (`dinnerDone`)!
- **Fixed `Today's Focus` Card (`AUD-C01`):** Bind to typed `PlateCheckItem(id, label, completed, action)` so tapping executes the *exact* shown item (`addWater(250)`, `addSteps(1000)`, `openMealSheet()`, `openWorkoutRunner()`, `toggleCutout(...)`, or `openSleep()`), never blindly toggling `workoutDone`.
- **Workout Quick-Launch & Today Rhythm Strip (New Sub-Route Entry):** Compact frosted row below `Today's Focus`:
  - **Left/Main Card:** `"Today's Movement · ${profile.jointFilter.label}"` with `[Start 20m Session]` button opening the **Workout Planner** sub-route (`§3.3.1`), or showing completed session summary (`"20m Knee-Safe Mobility ✓"`).
  - **Optional Daily Rhythm Pill (Phase 6 / Domain 3):** `"2 of 3 blocks scheduled"` → opens **Daily Planner** (`§3.3.3`).
- **Goal Progress Card & Mentor CTA:** Keep `Target: X -> Y kg` card (contrast-fixed `statusSuccessInk` `#226F45`) and `"Ask Mentor Coach"` button.

#### Tab 2: `Habits` (`CoachHabitsScreen`, `HealthHomeAndHabitsScreens.kt:339-560`)
- **Filter Chips (`All | Meals | Walk | Sleep`):** Retain horizontal `ReclaimPillChip` row with `48.dp` accessible touch bounds.
- **Water Card (`AUD-D03`):** Add `-250ml` secondary chip alongside `+250ml` card tap and `+500ml` chip (`ReclaimNumericStepper` pattern), preventing accidental over-logging.
- **Steps Card & Dialog (`AUD-C04`):** Retain `+1k` tap and `Set` chip; upgrade `AlertDialog` with `ReclaimGlassCard`/pastel dialog styling (`AUD-D04`), inline validation (`0..50,000` numeric range error in `supportingText` — never silently dismissing), and `-1k` undo option.
- **Joint-Aware Cardio & Workout Link (`AUD-E03`):** Replace hardcoded `"30m brisk walk or joint-safe session"` (`415`) with dynamic `profile.jointFilter` copy (e.g., `LOW_IMPACT`: `"20–30m flat walk, cycling, or knee/back-safe mobility"`) plus a `[Browse Routines]` trailing chip linking to the **Workout Library** sub-route (`§3.3.1`), while keeping card-tap completion toggleable.
- **Pattern-Aware Meal Cards (`AUD-C02`, `AUD-E03`):** Render dynamic slot names per `profile.mealPattern`:
  - `THREE_CLEAN_MEALS`: `Breakfast`, `Lunch`, `Dinner`
  - `TWO_MEALS_SNACK`: `Meal 1 (Main)`, `Meal 2 (Main)`, `Evening Snack`
  - `IF_16_8`: `Meal 1 (12:00 PM Window)`, `Meal 2 (8:00 PM Window)` (strictly 2 cards)
  - Add `[Log Foods]` quick link to the **Food Diary** sheet.
- **Restored `CutoutRule.HIGH_PROTEIN` (`AUD-A02`):** Remove `filter { it != CutoutRule.HIGH_PROTEIN }` (`442`), render `"High-Protein Focus (${profile.dailyProteinG}g)"` with live toggle persisted via `highProteinDone` in `v5` schema.

#### Tab 3: `Health` (`CoachHealthScreen` — `Overview | Meals | Roadmap`, `HealthMetricsSleepCoachScreens.kt:74-343`)
- **Segmented Pill Tabs:** `Overview | Meals | Roadmap` (with an `"Insights"` / `"History"` drilldown right inside `Overview` so top-level navigation stays uncluttered).
- **`Overview` Tab:**
  1. **Weight Hero & Upgraded `ReclaimWeightTrendChart` (`AUD-D03`, `AUD-I02`):**
     - Show `currentWeightKg` (`tnum`), delta since Day 1 (`statusSuccessInk` `#226F45`), and toggle pill `[Raw Entries | 7-Day Avg]` (`Domain 5`).
     - Chart draws min/max Y-axis kg labels, start/end date labels, dashed horizontal target-weight reference line, smooth cubic weight curve, and interactive tap-to-inspect tooltip showing exact date + kg (`AUD-D03`).
  2. **BMI & Water Row:** Contrast-fixed `statusRoseInk` (`#9E4257`) for `"Target: X.X"` BMI (`150`) + brief neutral BMI tooltip (`"General reference only"`).
  3. **Reachable Weight History & Entry Correction (`AUD-A03`, `TD-01`):** Add `"Weight History (N entries)"` card / sub-route button right below `"Log Today's Weight (kg)"`, surfacing the chronological list, delta-from-previous, and past-entry edit/delete flow (absorbing orphaned `WeightTrackingScreen.kt` capability!).
  4. **Weight Input Dialog (`AUD-C04`):** Use `WeightValidation.parseKilograms` (`WeightModels.kt:76-90`) so invalid numbers or `> 1` decimal place show crisp inline errors (`"Use no more than one decimal place"`).
  5. **Offline Analytics & Correlations Card (`Domain 5`, `§3.3.4`):** Compact preview card (*"Sleep >= 7.5h → 85% sugar-free adherence"*) with `[View All Insights]` sub-route.
- **`Meals` Tab (Upgraded into Meal & Food Diary — `Domain 2`, `§3.3.2`):**
  - Keep the top `Daily Nutrition Target` card (`kcal` · `g Protein` · `DietPreference` · `FoodEnvironment`), adding a visual **Calorie & Protein Progress Bar** (`~1,240 / 1,850 kcal · ~78 / 105g protein` framed as approximate estimates).
  - Replace hardcoded `"Clean portion · Zero added sugar"` (`214`) with dynamic pattern-aware meal cards showing logged food items + `[+ Add Food]` / `[Repeat Yesterday]` / `[High-Protein Swap]` tailored to `profile.foodEnvironment` (`Home-Cooked`, `Hostel / Tiffin`, `Mixed`) and `profile.dietType`.
  - Keep `"Quick Meal Note"` as an optional free-text field with a live **`0 / 240` character counter** (`AUD-C04`) and post-save `"Meal note saved"` Snackbar (`AUD-D03`).
- **`Roadmap` Tab (`AUD-E05`):**
  - Weekly consistency bar (`X/6 On-Plate Days` + weekly step volume) + 12-month progressive milestones (`Month 1..N`) with richer phase descriptions beyond Month 4 and final-month maintenance transition.

#### Tab 4: `Coach` (`MentorCoachChatScreen`, `HealthMetricsSleepCoachScreens.kt:538-686`)
- **Persisted Chat Timeline (`AUD-E04`):** Chat messages load from Room (`coach_messages`) across restarts, with `"Clear Chat"` confirmation in the menu.
- **Hero Prompt Card + Quick Chips:** Keep `COACH` mascot (`78.dp`) + `"Hey {name}!"` greeting and quick prompts (`"Plan my day"`, `"Analyze my week & pace"`, `"I slipped — reset me today"`, plus contextual `"Quick joint-safe workout"` / `"High-protein swap"`).
- **Actionable Coach Reply Cards (`Domain 6`):** Coach bubbles can include up to 2 tappable `ReclaimPillChip` actions (e.g., `[+250ml Water]`, `[Start 15m Mobility]`, `[Open Sleep]`) directly below the reply text.
- **Medical Triage Safety Card (`AUD-E01`):** When symptom/medical keywords are detected, show a distinct calm rose/amber card advising medical care with zero diet/exercise prescriptions.
- **Upgraded `PLAN & PREFERENCES` Card (Single Calm Settings Hub):**
  1. **Honest Reminder Schedule (`AUD-E04`, `AUD-J02`):** Subtitle accurately reflects the live wired schedule (`"Morning ${profile.wakeTime} · Evening ${profile.sleepTime}"`) rather than mismatching `08:00`/`21:30`.
  2. **Restored Lock-Screen Privacy & Quiet Hours (`AUD-H02`, `TD-16`):** Add `"Hide sensitive text on lock screen"` `Switch` (wired to `ReclaimReminderScheduler.hideLockScreenText`) and `"Quiet Hours (22:00–07:00)"` toggle/picker.
  3. **Appearance Mode (`AUD-D01`, `AUD-D04`):** Compact 3-chip selector: `Daylight` | `Evening Lavender` | `System`.
  4. **Fixed Backup Export & Local Restore (`AUD-A01`, `AUD-F04`, `AUD-H01`, `TD-06`, `TD-15`):**
     - `"Export Local Backup (.json)"` saves full v4/v5 tables (`health_coach_profile`, `daily_health_logs`, `weight_entries`, workouts, meals, planner, chat) via Storage Access Framework (`CreateDocument("application/json")`) or `FileProvider` (`EXTRA_STREAM`), eliminating the `EXTRA_TEXT` 1MB Binder crash and legacy v3 decoy export.
     - Add `"Restore from Backup (.json)"` (`OpenDocument`) with preview confirmation before overwriting/merging.
  5. **Edit Profile & Goal + Wipe Data (`AUD-H03`):** Keep `"Edit Profile & Goal"` and `"Test Reminder"`, plus a bottom-separated `"Delete All Local Data"` destructive confirmation action.

#### Tab 5: `Sleep` (`CoachSleepAndCheckInScreen`, `HealthMetricsSleepCoachScreens.kt:346-535`)
- **Glowing Sleep Orb (`386-409`):** Preserve the signature radial purple glowing orb (`144.dp`) using semantic `sleepOrbGradient` tokens (`tnum` `7.5h` readout).
- **Quick Pills + Custom Duration Stepper/Slider (`AUD-D03`):** Keep 5 one-tap quick pills (`6h`, `7h`, `7.5h`, `8h`, `8.5h`) and add a compact **`[-0.5h]  Custom / Slider (0.0–14.0h)  [+0.5h]`** row directly underneath so users can log `5.5h`, `6.5h`, `9.0h`, etc.
- **7-Day Sleep Bars (`428-454`):** Replace hardcoded `(d + 3L) % 7L` weekday letters (`AUD-C05`) with locale-aware short labels (`Mon..Sun` via `SimpleDateFormat("EEE", Locale.getDefault())`), add a faint horizontal `7.5h` target dashed line across the bars, and merge per-bar TalkBack semantics (`AUD-D02`).
- **Sleepy Peek Card (`457-487`):** Keep `SLEEPY` mascot peek; dynamically compute 7-day sleep average & sleep-vs-craving pattern (`"Avg 6.8h this week — +42m/night supports sugar-free consistency"`).
- **Night Check-In & Genuine Lock / Unlock UX (`AUD-D03`, `AUD-C04`):**
  - Enlarge mood circles from `44.dp` to **`48.dp`** with `Role.RadioButton` semantics & text label (`"Tough"` .. `"Great"`) below/announced (`AUD-D02`).
  - Add **`0 / 280` character counter** on `nightNote` (`AUD-C04`).
  - **Real Lock Semantics:** When `"Submit Day & Lock Score"` is tapped, set `submittedAt` and transition the Sleep/Night card into a calm **"Day Submitted & Locked ✓"** summary state (showing final plate `%` + mood + note) with an explicit secondary **`"Unlock to Edit"`** button—resolving the misleading `"Lock Score"` button that previously didn't lock anything (`AUD-D03`).

---

### 3.3 New Domain Screens & Calm 5-Tab Navigation Integration (`AUD-B02`, `TD-11`)

To keep LifeOs calm and uncrowded, the **bottom navigation bar remains fixed at 5 tabs** (`Home`, `Habits`, `Health`, `Coach`, `Sleep`). New domains open as **typed nested sub-routes** (with standard top-bar back button + `BackHandler` support and bottom bar hidden during focused flows like the Workout Timer):

```
Bottom Bar (Always 5 Calm Tabs)
 ├── Home ──────────► Workout Planner & Joint-Safe Library (sub-route)
 │              └───► Daily Planner & Today Rhythm (sub-route / sheet)
 ├── Habits ────────► Workout Planner / Food Quick-Add Sheet
 ├── Health
 │    ├── Overview ─► Weight History & Entry Correction (sub-route, replaces orphaned WeightTrackingScreen)
 │    │          └──► Offline Analytics & Correlation Lab (sub-route)
 │    ├── Meals ────► Food Diary Search & Portion Logger (sheet / sub-route)
 │    └── Roadmap
 ├── Coach ─────────► Preferences / Local Backup & Restore (inline + SAF picker)
 └── Sleep ─────────► 7-Day Sleep & Craving Insights (links to Analytics)
```

#### 3.3.1 Workout Planner & Joint-Safe Exercise Library (`feature/workouts/`, P1)
- **Entry Points:** `Home` (`"Today's Movement"` card) and `Habits` (`Daily Cardio / Movement` → `[Browse Routines]`).
- **Layout & Visuals:**
  - `ReclaimPastelBackdrop` + `FOCUSED` mascot header badge.
  - Top filter strip: `JointFilter` chip pre-selected from `profile.jointFilter` (`Knee / Back Safe` vs. `Standard`), duration chips (`10m | 20m | 30m | 45m`), and focus (`Walk | Mobility | Bodyweight Strength`).
  - **Pre-Session Wellness Banner (`AUD-E01`):** Concise non-PT movement disclaimer + pain-stop instruction.
  - **Routine Cards (`ReclaimGlassCard`):** Exercise list with clean monochrome vector pose/movement icons, reps/duration (`tnum`), `[Swap Exercise]` button (instant joint-safe alternative), and `[Start Session]` CTA (`ReclaimGradientButton`).
  - **Focused Session Player (Sub-route, Bottom Bar Hidden):** Large circular purple timer ring (matching Sleep Orb aesthetics, `tnum` `00:45` countdown), current + next exercise preview, `[Pause]` / `[Skip]` / `[Complete & Mark Workout Done]` controls. Respects reduced motion (static progress bar when animation scale = 0).

#### 3.3.2 Meal & Food Diary / Local Macro Estimator (`feature/nutrition/`, P1)
- **Entry Points:** `Health -> Meals` tab (upgraded primary surface) + quick-add sheet from `Home` (`+Meal` when pattern slots are full or tapped for detail) and `Habits`.
- **Layout & Visuals:**
  - **Daily Estimate Summary Card:** Soft dual progress bars (`~1,240 / 1,850 kcal` and `~78 / 105g protein`) with `"Approximate educational estimates"` sub-label (`01-product-assessment.md §3.3 Domain 2`).
  - **Pattern-Locked Meal Slots:** Dynamically renders 2 or 3 slots matching `profile.mealPattern` (`IF_16_8` = 2 slots; `TWO_MEALS_SNACK` = 2 meals + snack; `THREE_CLEAN_MEALS` = 3 slots). Each slot shows logged items, slot kcal/protein sum, `[+ Add Food]` chip, and completion circle.
  - **Food Search & Portion Bottom Sheet:** Instant local search across ~150–250 offline Indian & global foods filtered/badged by `profile.dietType` (`Pure Veg`, `Eggetarian`, `Non-Veg`, `Vegan`), quick-chip shortcuts (`"Repeat Yesterday"`, `"High-Protein Swap"` tailored to `profile.foodEnvironment`, e.g., hostel/tiffin paneer/curd/eggs vs. home-cooked dal/soya), and a `ReclaimNumericStepper` for familiar household units (`1 katori`, `1 roti`, `100g`, `1 cup`), plus `+ Create Custom Food`.

#### 3.3.3 Daily Planner & Time-Blocked Execution (`feature/planner/`, P2/P3)
- **Entry Points:** Expandable `"Today's Rhythm"` summary card on `Home` (only shown when enabled or blocks exist, preserving zero-clutter default) + `"Plan my day"` deep-link from `Coach`.
- **Layout & Visuals:**
  - **Waking Window Timeline:** Clean vertical list scoped strictly between `profile.wakeTime` and `profile.sleepTime`, showing 2–5 realistic time blocks (`Morning Walk · 25m`, `Meal Prep · 20m`, `Deep Work · 60m`, `Wind-Down · 20m`) with `PastelCheckCircle` completion.
  - **Capacity & Buffer Guardrail (Adapted from `InsightsEngine.kt` / `AppMetaEntity.bufferPercent`):** Top pill bar shows `"Planned 3h 20m · 20% Buffer Preserved"`. Exceeding capacity triggers a gentle amber note (`"Overbooked — shrink a block or move one to tomorrow"`).
  - **Low-Energy / Zero-Day Mode:** Single `[Low-Energy Day?]` toggle chip that shrinks scheduled durations by 50% (preserving momentum without burnout or v1 XP/GP clutter).

#### 3.3.4 Offline Analytics & Correlation Insights (`feature/analytics/`, P2)
- **Entry Points:** `[View All Insights]` card inside `Health -> Overview` and `"7-Day Patterns"` link in `Sleep`.
- **Layout & Visuals:**
  - **Header:** `COACH` mascot + `"Your Personal Patterns"` (`"Computed 100% locally from your N logged days"`).
  - **Weight Trajectory Card:** Full-width interactive `ReclaimWeightTrendChart` with `Raw` vs. `7-Day Moving Average` toggle, target-weight dashed band, and estimated weekly trend (`tnum`). Shows calm doctor check-in notice if 14-day loss exceeds `1.25 kg/wk`.
  - **Cross-Habit Correlation Cards (`ReclaimGlassCard`):** 2–3 plain-language observational insight cards (e.g., *"Sleep >= 7.5h vs. < 6.5h: sugar-free adherence rises from 42% to 88%"*, *"6/7 On-Plate weeks track -0.6 kg/wk"*), explicitly tagged `"Observational pattern (not medical diagnosis)"`.
  - **Monthly Wellness Digest:** Single summary card aggregating average sleep, mood distribution, hydration hit-rate, step volume, and On-Plate days for the selected month.
