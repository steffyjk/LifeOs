package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
}

enum class DietPreference(val label: String, val proteinExamples: String) {
    PURE_VEG("Pure Veg", "Paneer, dal, soya chunks, curd, roasted chana"),
    EGGETARIAN("Eggetarian", "Whole eggs/egg whites, dal, paneer, curd"),
    NON_VEG("Non-Veg", "Chicken breast, fish, eggs, dal, curd"),
    VEGAN("Vegan", "Tofu, soya, lentils, chickpeas, peanut butter"),
}

enum class MealPattern(val label: String, val mealCount: Int) {
    THREE_CLEAN_MEALS("3 Clean Meals", 3),
    TWO_MEALS_SNACK("2 Meals + 1 Snack", 3),
    IF_16_8("16:8 Window (12–8 PM)", 2),
}

enum class FoodEnvironment(val label: String) {
    HOME_COOKED("Home-Cooked"),
    OUTSIDE_TIFFIN("Hostel / Tiffin"),
    MIXED("Mixed"),
}

enum class CoachActivityLevel(
    val label: String,
    val subtitle: String,
    val multiplier: Double,
    val startingSteps: Int,
) {
    SEDENTARY("Sedentary", "< 3,000 steps/day", 1.2, 7000),
    LIGHT("Light", "3,000–6,000 steps/day", 1.375, 8500),
    MODERATE("Moderate", "6,000+ steps/day", 1.55, 10000),
}

enum class JointFilter(val label: String) {
    STANDARD("Standard"),
    LOW_IMPACT("Knee / Back Safe"),
}

enum class CutoutRule(val label: String) {
    ZERO_SUGAR("Zero Added Sugar"),
    NO_JUNK("No Fried / Junk"),
    NO_LATE_EATING("No Food After 8:30 PM"),
    HIGH_PROTEIN("High-Protein Focus"),
}

enum class CoachStyle(val label: String) {
    DIRECT("Direct Mentor"),
    CALM("Calm Mentor"),
}

enum class HealthOnboardingField {
    NAME,
    AGE,
    HEIGHT_CM,
    CURRENT_WEIGHT_KG,
    TARGET_WEIGHT_KG,
    DURATION_MONTHS,
}

@Immutable
data class HealthOnboardingDraft(
    val name: String = "",
    val sex: BiologicalSex = BiologicalSex.MALE,
    val age: String = "26",
    val heightCm: String = "172",
    val currentWeightKg: String = "95.0",
    val targetWeightKg: String = "70.0",
    val durationMonths: String = "4",
    val dietType: DietPreference = DietPreference.PURE_VEG,
    val mealPattern: MealPattern = MealPattern.THREE_CLEAN_MEALS,
    val foodEnvironment: FoodEnvironment = FoodEnvironment.HOME_COOKED,
    val activityLevel: CoachActivityLevel = CoachActivityLevel.LIGHT,
    val jointFilter: JointFilter = JointFilter.STANDARD,
    val wakeTime: String = "07:00",
    val sleepTime: String = "23:00",
    val cutouts: Set<CutoutRule> = setOf(CutoutRule.ZERO_SUGAR, CutoutRule.NO_JUNK, CutoutRule.NO_LATE_EATING),
    val coachStyle: CoachStyle = CoachStyle.DIRECT,
)

@Immutable
data class HealthOnboardingInput(
    val name: String,
    val sex: BiologicalSex,
    val age: Int,
    val heightCm: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val durationMonths: Int,
    val dietType: DietPreference,
    val mealPattern: MealPattern,
    val foodEnvironment: FoodEnvironment,
    val activityLevel: CoachActivityLevel,
    val jointFilter: JointFilter,
    val wakeTime: String,
    val sleepTime: String,
    val cutouts: Set<CutoutRule>,
    val coachStyle: CoachStyle,
)

@Immutable
data class MonthlyMilestone(
    val monthNumber: Int,
    val targetWeightKg: Double,
    val deltaKg: Double,
    val focusTitle: String,
    val focusDetail: String,
)

@Immutable
data class GeneratedHealthPlan(
    val input: HealthOnboardingInput,
    val bmr: Int,
    val tdee: Int,
    val isWeightLoss: Boolean,
    val totalDeltaKg: Double,
    val totalWeeks: Int,
    val requiredWeeklyPaceKg: Double,
    val startingBmi: Double,
    val targetBmi: Double,
    val paceGuardrailWarning: String?,
    val dailyCalories: Int,
    val dailyProteinG: Int,
    val proteinFoodTip: String,
    val dailyWaterMl: Int,
    val dailyStepsTarget: Int,
    val dailySleepHours: Double,
    val weeklyOnPlateDays: Int,
    val weeklyStepVolume: Int,
    val expectedWeeklyRangeLabel: String,
    val monthlyRoadmap: List<MonthlyMilestone>,
)

@Immutable
data class HealthCoachProfile(
    val onboardingCompleted: Boolean,
    val name: String,
    val sex: BiologicalSex,
    val age: Int,
    val heightCm: Double,
    val startingWeightKg: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val durationMonths: Int,
    val journeyStartEpochDay: Long,
    val dietType: DietPreference,
    val mealPattern: MealPattern,
    val foodEnvironment: FoodEnvironment,
    val activityLevel: CoachActivityLevel,
    val jointFilter: JointFilter,
    val wakeTime: String,
    val sleepTime: String,
    val cutouts: Set<CutoutRule>,
    val coachStyle: CoachStyle,
    val dailyCalories: Int,
    val dailyProteinG: Int,
    val dailyWaterMl: Int,
    val dailyStepsTarget: Int,
    val dailySleepHours: Double,
    val weeklyOnPlateDays: Int,
    val paceKgPerWeek: Double,
) {
    val isWeightLoss: Boolean get() = targetWeightKg <= startingWeightKg

    val wakeMinutes: Int
        get() = TimeFormat.parseHhMm(wakeTime) ?: TimeFormat.DEFAULT_WAKE_MINUTES

    val sleepMinutes: Int
        get() = TimeFormat.parseHhMm(sleepTime) ?: TimeFormat.DEFAULT_SLEEP_MINUTES

    val totalTargetDeltaKg: Double
        get() = abs(startingWeightKg - targetWeightKg).coerceAtLeast(0.1)

    val lostOrGainedKg: Double
        get() = if (isWeightLoss) {
            (startingWeightKg - currentWeightKg)
        } else {
            (currentWeightKg - startingWeightKg)
        }

    val remainingKg: Double
        get() = if (isWeightLoss) {
            (currentWeightKg - targetWeightKg).coerceAtLeast(0.0)
        } else {
            (targetWeightKg - currentWeightKg).coerceAtLeast(0.0)
        }

    val progressFraction: Float
        get() = ((lostOrGainedKg / totalTargetDeltaKg).coerceIn(0.0, 1.0)).toFloat()

    val currentBmi: Double
        get() = HealthCoachEngine.bmi(currentWeightKg, heightCm)

    val targetBmi: Double
        get() = HealthCoachEngine.bmi(targetWeightKg, heightCm)

    /** Uses the current weight so adaptive recalibration stays accurate after weight changes. */
    fun toAdaptiveInput() = toOnboardingInput().copy(currentWeightKg = currentWeightKg)

    fun toOnboardingInput() = HealthOnboardingInput(
        name = name,
        sex = sex,
        age = age,
        heightCm = heightCm,
        currentWeightKg = startingWeightKg,
        targetWeightKg = targetWeightKg,
        durationMonths = durationMonths,
        dietType = dietType,
        mealPattern = mealPattern,
        foodEnvironment = foodEnvironment,
        activityLevel = activityLevel,
        jointFilter = jointFilter,
        wakeTime = wakeTime,
        sleepTime = sleepTime,
        cutouts = cutouts,
        coachStyle = coachStyle,
    )
}

enum class PlateCheckAction {
    WATER,
    STEPS,
    MEALS,
    WORKOUT,
    SLEEP,
    SUGAR_FREE,
    NO_JUNK,
    NO_LATE_EATING,
    HIGH_PROTEIN,
}

@Immutable
data class PlateCheckItem(
    val action: PlateCheckAction,
    val label: String,
    val done: Boolean,
)

@Immutable
data class DailyHealthLog(
    val epochDay: Long,
    val stepsCount: Int = 0,
    val waterMl: Int = 0,
    val breakfastDone: Boolean = false,
    val lunchDone: Boolean = false,
    val dinnerDone: Boolean = false,
    val mealNotes: String = "",
    val sleepHours: Double = 0.0,
    val workoutDone: Boolean = false,
    val sugarFree: Boolean = false,
    val noJunk: Boolean = false,
    val noLateEating: Boolean = false,
    val highProteinDone: Boolean = false,
    val isLocked: Boolean = false,
    val submittedAt: Long? = null,
    val moodScore: Int = 4,
    val nightNote: String = "",
) {
    val mealsCompleted: Int
        get() = listOf(breakfastDone, lunchDone, dinnerDone).count { it }

    fun mealsCompletedFor(mealCount: Int): Int =
        listOf(breakfastDone, lunchDone, dinnerDone).take(mealCount.coerceIn(1, 3)).count { it }

    fun nextIncompleteMealSlot(mealCount: Int): Int? {
        for (slot in 1..mealCount.coerceIn(1, 3)) {
            val done = when (slot) {
                1 -> breakfastDone
                2 -> lunchDone
                else -> dinnerDone
            }
            if (!done) return slot
        }
        return null
    }

    fun isMealSlotDone(slot: Int): Boolean = when (slot) {
        1 -> breakfastDone
        2 -> lunchDone
        else -> dinnerDone
    }

    fun plateChecks(profile: HealthCoachProfile): List<PlateCheckItem> {
        val mealCount = profile.mealPattern.mealCount.coerceIn(1, 3)
        val items = mutableListOf(
            PlateCheckItem(
                action = PlateCheckAction.WATER,
                label = "Drink ${formatLiters(profile.dailyWaterMl)} water",
                done = waterMl >= profile.dailyWaterMl,
            ),
            PlateCheckItem(
                action = PlateCheckAction.STEPS,
                label = "Walk ${profile.dailyStepsTarget} steps",
                done = stepsCount >= profile.dailyStepsTarget,
            ),
            PlateCheckItem(
                action = PlateCheckAction.MEALS,
                label = "$mealCount clean ${profile.dietType.label.lowercase()} meals",
                done = mealsCompletedFor(mealCount) >= mealCount,
            ),
            PlateCheckItem(
                action = PlateCheckAction.WORKOUT,
                label = "Daily cardio / movement",
                done = workoutDone,
            ),
            PlateCheckItem(
                action = PlateCheckAction.SLEEP,
                label = "Sleep ${formatHours(profile.dailySleepHours)}+",
                done = sleepHours >= profile.dailySleepHours,
            ),
        )
        if (CutoutRule.ZERO_SUGAR in profile.cutouts) {
            items += PlateCheckItem(PlateCheckAction.SUGAR_FREE, "Zero added sugar", sugarFree)
        }
        if (CutoutRule.NO_JUNK in profile.cutouts) {
            items += PlateCheckItem(PlateCheckAction.NO_JUNK, "No fried / junk food", noJunk)
        }
        if (CutoutRule.NO_LATE_EATING in profile.cutouts) {
            items += PlateCheckItem(PlateCheckAction.NO_LATE_EATING, "No food after 8:30 PM", noLateEating)
        }
        if (CutoutRule.HIGH_PROTEIN in profile.cutouts) {
            items += PlateCheckItem(PlateCheckAction.HIGH_PROTEIN, "High-protein focus", highProteinDone)
        }
        return items
    }

    fun doneCount(profile: HealthCoachProfile): Int = plateChecks(profile).count { it.done }
    fun totalCount(profile: HealthCoachProfile): Int = plateChecks(profile).size
    fun completionFraction(profile: HealthCoachProfile): Float {
        val total = totalCount(profile)
        return if (total == 0) 0f else (doneCount(profile).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
    fun completionPercent(profile: HealthCoachProfile): Int = (completionFraction(profile) * 100f).roundToInt()
    fun isOnPlateDay(profile: HealthCoachProfile): Boolean = completionFraction(profile) >= 0.75f
}

object HealthCoachEngine {
    const val CAUTION_PACE_KG_PER_WEEK = 0.75
    const val STRONG_NOTICE_PACE_KG_PER_WEEK = 1.0

    fun bmi(weightKg: Double, heightCm: Double): Double {
        val h = (heightCm / 100.0).coerceAtLeast(0.5)
        return round1(weightKg / (h * h))
    }

    fun validateBodyStep(draft: HealthOnboardingDraft): Map<HealthOnboardingField, String> {
        val errors = mutableMapOf<HealthOnboardingField, String>()
        val cleanName = draft.name.trim()
        if (cleanName.isEmpty() || cleanName.length > 24) {
            errors[HealthOnboardingField.NAME] = "Enter a name (1–24 chars)."
        }
        val age = draft.age.trim().toIntOrNull()
        if (age == null || age !in 16..80) {
            errors[HealthOnboardingField.AGE] = "Age must be 16–80."
        }
        val height = draft.heightCm.trim().toDoubleOrNull()
        if (height == null || height !in 120.0..230.0) {
            errors[HealthOnboardingField.HEIGHT_CM] = "Height must be 120–230 cm."
        }
        val cur = draft.currentWeightKg.trim().toDoubleOrNull()
        if (cur == null || cur !in 35.0..250.0) {
            errors[HealthOnboardingField.CURRENT_WEIGHT_KG] = "Weight must be 35–250 kg."
        }
        val tgt = draft.targetWeightKg.trim().toDoubleOrNull()
        if (tgt == null || tgt !in 35.0..250.0) {
            errors[HealthOnboardingField.TARGET_WEIGHT_KG] = "Target must be 35–250 kg."
        } else if (cur != null && abs(cur - tgt) < 1.0) {
            errors[HealthOnboardingField.TARGET_WEIGHT_KG] = "Must differ from current weight by >= 1.0 kg."
        }
        val months = draft.durationMonths.trim().toIntOrNull()
        if (months == null || months !in 1..12) {
            errors[HealthOnboardingField.DURATION_MONTHS] = "Timeline must be 1–12 months."
        }
        return errors
    }

    fun toValidInput(draft: HealthOnboardingDraft): HealthOnboardingInput? {
        if (validateBodyStep(draft).isNotEmpty()) return null
        return HealthOnboardingInput(
            name = draft.name.trim(),
            sex = draft.sex,
            age = draft.age.trim().toInt(),
            heightCm = round1(draft.heightCm.trim().toDouble()),
            currentWeightKg = round1(draft.currentWeightKg.trim().toDouble()),
            targetWeightKg = round1(draft.targetWeightKg.trim().toDouble()),
            durationMonths = draft.durationMonths.trim().toInt(),
            dietType = draft.dietType,
            mealPattern = draft.mealPattern,
            foodEnvironment = draft.foodEnvironment,
            activityLevel = draft.activityLevel,
            jointFilter = draft.jointFilter,
            wakeTime = TimeFormat.normalizeOrDefault(draft.wakeTime, TimeFormat.DEFAULT_WAKE_MINUTES),
            sleepTime = TimeFormat.normalizeOrDefault(draft.sleepTime, TimeFormat.DEFAULT_SLEEP_MINUTES),
            cutouts = draft.cutouts,
            coachStyle = draft.coachStyle,
        )
    }

    fun buildPlan(input: HealthOnboardingInput): GeneratedHealthPlan {
        val sexOffset = if (input.sex == BiologicalSex.MALE) 5.0 else -161.0
        val bmr = (10.0 * input.currentWeightKg + 6.25 * input.heightCm - 5.0 * input.age + sexOffset).roundToInt()
        val tdee = (bmr * input.activityLevel.multiplier).roundToInt()

        val isLoss = input.targetWeightKg <= input.currentWeightKg
        val totalDelta = round1(abs(input.currentWeightKg - input.targetWeightKg))
        val totalWeeks = max(4, (input.durationMonths * 4.33).roundToInt())
        val requiredPace = (totalDelta / totalWeeks.toDouble())

        val safeFloor = if (input.sex == BiologicalSex.MALE) 1500 else 1200
        val rawDailyDeltaKcal = (requiredPace * 7700.0) / 7.0
        val dailyCalories = if (isLoss) {
            val cappedDeficit = min(850.0, rawDailyDeltaKcal)
            max(safeFloor, (tdee - cappedDeficit).roundToInt())
        } else {
            val cappedSurplus = min(500.0, rawDailyDeltaKcal)
            (tdee + cappedSurplus).roundToInt()
        }

        val dailyProteinG = (input.targetWeightKg * 1.4).roundToInt().coerceIn(55, 190)
        val rawWater = (input.currentWeightKg * 35.0).roundToInt().coerceIn(2500, 4000)
        val dailyWaterMl = ((rawWater + 125) / 250) * 250
        val dailyStepsTarget = input.activityLevel.startingSteps

        val startBmi = bmi(input.currentWeightKg, input.heightCm)
        val targetBmi = bmi(input.targetWeightKg, input.heightCm)

        val guardrail = when {
            isLoss && requiredPace > STRONG_NOTICE_PACE_KG_PER_WEEK -> String.format(
                Locale.US,
                "Ambitious pace (-%.2f kg/wk). Safe floor (%d kcal), %dg protein, and 7.5h sleep stay locked. Aim for 0.5–0.75 kg/wk for steady progress.",
                requiredPace,
                safeFloor,
                dailyProteinG,
            )
            isLoss && requiredPace > CAUTION_PACE_KG_PER_WEEK -> String.format(
                Locale.US,
                "Fast pace (-%.2f kg/wk). Slightly above the gentle 0.75 kg/wk guide — keep your %d kcal floor and %dg protein.",
                requiredPace,
                safeFloor,
                dailyProteinG,
            )
            !isLoss && requiredPace > 0.6 -> String.format(
                Locale.US,
                "Fast bulk (+%.2f kg/wk). Pair clean surplus with strength & recovery.",
                requiredPace,
            )
            else -> null
        }

        val monthlyRoadmap = buildMonthlyRoadmap(
            startKg = input.currentWeightKg,
            targetKg = input.targetWeightKg,
            months = input.durationMonths,
            steps = dailyStepsTarget,
            protein = dailyProteinG,
        )

        val actualDailyDiff = if (isLoss) (tdee - dailyCalories).coerceAtLeast(250) else (dailyCalories - tdee).coerceAtLeast(200)
        val estFatWk = (actualDailyDiff * 7.0) / 7700.0
        val lowBand = (estFatWk * 0.85).coerceAtLeast(0.2)
        val highBand = min(requiredPace, estFatWk * 1.25).coerceAtLeast(lowBand)
        val sign = if (isLoss) "-" else "+"
        val weeklyRange = String.format(Locale.US, "%s%.1f to %s%.1f kg/wk", sign, lowBand, sign, highBand)

        return GeneratedHealthPlan(
            input = input,
            bmr = bmr,
            tdee = tdee,
            isWeightLoss = isLoss,
            totalDeltaKg = totalDelta,
            totalWeeks = totalWeeks,
            requiredWeeklyPaceKg = round2(requiredPace),
            startingBmi = startBmi,
            targetBmi = targetBmi,
            paceGuardrailWarning = guardrail,
            dailyCalories = dailyCalories,
            dailyProteinG = dailyProteinG,
            proteinFoodTip = input.dietType.proteinExamples,
            dailyWaterMl = dailyWaterMl,
            dailyStepsTarget = dailyStepsTarget,
            dailySleepHours = 7.5,
            weeklyOnPlateDays = 6,
            weeklyStepVolume = dailyStepsTarget * 7,
            expectedWeeklyRangeLabel = weeklyRange,
            monthlyRoadmap = monthlyRoadmap,
        )
    }

    private fun buildMonthlyRoadmap(
        startKg: Double,
        targetKg: Double,
        months: Int,
        steps: Int,
        protein: Int,
    ): List<MonthlyMilestone> {
        val m = months.coerceIn(1, 12)
        val totalDiff = targetKg - startKg
        val isLoss = totalDiff <= 0.0
        // Slightly front-load Month 1 for initial water weight drop when m >= 3
        val weights = if (m >= 3 && isLoss) {
            val w1 = 0.28
            val rest = (1.0 - w1) / (m - 1)
            listOf(w1) + List(m - 1) { rest }
        } else {
            List(m) { 1.0 / m }
        }

        val focuses = listOf(
            "Reset & Detox" to "Zero sugar, ${steps} steps/day & regular hydration",
            "Momentum Lock" to "Hit ${protein}g protein daily + step ramp to ${(steps + 1500).coerceAtMost(10000)}",
            "Plateau Breaker" to "Clean evening meals + zero late snacking after 8:30 PM",
            "Habit Anchoring" to "Protect 6/7 on-plate days and 7.5h sleep",
            "Strength & Joint Care" to "Add gentle strength or mobility twice a week",
            "Mid-Point Check" to "Review 7-day average weight and refresh targets",
            "Plateau Strategy" to "Keep portions honest and protein at ${protein}g/day",
            "Digestive Health" to "Add fibre-rich vegetables and steady water",
            "Momentum Review" to "Celebrate consistency; adjust only with your approval",
            "Steady Finish" to "Keep recovery strong and avoid extreme deficits",
            "Maintenance Preview" to "Practise maintenance meals for 2 days/week",
            "Finish Strong" to "Lock weight checkpoint & transition to maintenance habits",
        )

        var running = startKg
        return weights.mapIndexed { idx, frac ->
            val delta = round1(totalDiff * frac)
            running = if (idx == weights.lastIndex) targetKg else round1(running + delta)
            val (title, detail) = focuses.getOrElse(idx) {
                "Consistency Month ${idx + 1}" to "Keep 6/7 On-Plate days & hit Sunday weigh-ins"
            }
            MonthlyMilestone(
                monthNumber = idx + 1,
                targetWeightKg = running,
                deltaKg = delta,
                focusTitle = title,
                focusDetail = detail,
            )
        }
    }

    fun generateMentorReply(
        query: String,
        profile: HealthCoachProfile,
        todayLog: DailyHealthLog,
        weekLogs: List<DailyHealthLog>,
    ): String {
        val q = query.trim().lowercase(Locale.US)
        val stepsLeft = (profile.dailyStepsTarget - todayLog.stepsCount).coerceAtLeast(0)
        val waterLeftMl = (profile.dailyWaterMl - todayLog.waterMl).coerceAtLeast(0)
        val mealsLeft = (profile.mealPattern.mealCount - todayLog.mealsCompletedFor(profile.mealPattern.mealCount)).coerceAtLeast(0)
        val onPlateWeek = weekLogs.count { it.isOnPlateDay(profile) }
        val direct = profile.coachStyle == CoachStyle.DIRECT

        return when {
            q.contains("plan") || q.contains("today") -> {
                val movementType = if (profile.jointFilter == JointFilter.LOW_IMPACT) {
                    "flat joint-safe walk or cycling"
                } else {
                    "brisk walk"
                }
                if (direct) {
                    "Today's plate for ${profile.name}: $stepsLeft steps left (do a 20m $movementType now), ${formatLiters(waterLeftMl)} water remaining, and $mealsLeft clean ${profile.dietType.label.lowercase()} meal(s) around ${profile.dailyProteinG}g protein total."
                } else {
                    "You've already got ${todayLog.doneCount(profile)}/${todayLog.totalCount(profile)} done today, ${profile.name}! Finish $stepsLeft gentle steps, sip ${formatLiters(waterLeftMl)} more water, and keep dinner light (${profile.dailyCalories} kcal target)."
                }
            }
            q.contains("week") || q.contains("pace") || q.contains("analyze") -> {
                val totalSteps = weekLogs.sumOf { it.stepsCount }
                String.format(
                    Locale.US,
                    "7-Day Check: %d/7 On-Plate days, %,d weekly steps. Weight: %.1f kg (%.1f kg remaining to %.1f kg). %s",
                    onPlateWeek,
                    totalSteps,
                    profile.currentWeightKg,
                    profile.remainingKg,
                    profile.targetWeightKg,
                    if (onPlateWeek >= 5) "Solid rhythm — protect Sunday's weigh-in." else "Push for 6 clean days this week so your fat loss compounds.",
                )
            }
            q.contains("slip") || q.contains("reset") || q.contains("cheat") -> {
                if (direct) {
                    "Forget guilt — do not turn one slip into a week. Next move right now: drink 500 ml water, eat a high-protein ${profile.dietType.label.lowercase()} next meal (${profile.dietType.proteinExamples}), and sleep 7.5h tonight."
                } else {
                    "One off-plan meal never erases your journey, ${profile.name}. Hydrate with 500 ml water now, take a 15-min walk, and make your very next meal clean."
                }
            }
            q.contains("food") || q.contains("meal") || q.contains("protein") || q.contains("hungry") -> {
                "Target ${profile.dailyCalories} kcal & ${profile.dailyProteinG}g protein (${profile.dietType.label}, ${profile.foodEnvironment.label}). Top picks: ${profile.dietType.proteinExamples}. Drink 300 ml water before assuming hunger."
            }
            q.contains("sleep") || q.contains("tired") -> {
                "Sleep is non-negotiable for ${profile.totalTargetDeltaKg.toInt()} kg fat loss — short sleep spikes sugar cravings next day. Aim for ${formatHours(profile.dailySleepHours)} before ${profile.sleepTime}."
            }
            else -> {
                "Live status: ${todayLog.completionPercent(profile)}% of today's plate done ($stepsLeft steps & ${formatLiters(waterLeftMl)} water left). Target: ${profile.targetWeightKg} kg in ${profile.durationMonths} mo. Ask me to 'Plan my day', 'Analyze my week', or 'Reset me'."
            }
        }
    }
}

fun formatLiters(ml: Int): String = String.format(Locale.US, "%.1f L", ml / 1000.0)
fun formatHours(hours: Double): String {
    val totalMin = (hours * 60).roundToInt()
    val h = totalMin / 60
    val m = totalMin % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0
private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0
