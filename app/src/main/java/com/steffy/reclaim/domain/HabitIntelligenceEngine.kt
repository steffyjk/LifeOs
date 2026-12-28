package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.max

@Immutable
data class WeeklyStreak(
    val weekStartEpochDay: Long,
    val onPlateDays: Int,
    val targetDays: Int,
    val achieved: Boolean,
)

@Immutable
data class ComebackState(
    val needsComeback: Boolean,
    val daysAway: Long,
    val headline: String,
    val anchorStep: String,
)

@Immutable
data class HabitStreak(
    val weekStartEpochDay: Long,
    val onPlateDays: Int,
    val targetDays: Int,
    val achieved: Boolean,
)

@Immutable
data class WeeklyReview(
    val weekStartEpochDay: Long,
    val avgWeightKg: Double,
    val minWeightKg: Double,
    val maxWeightKg: Double,
    val weeklyPaceKg: Double,
    val onPlateDays: Int,
    val avgSleepHours: Double,
    val avgSteps: Int,
    val avgAdherence: Double,
    val notes: String,
    val generatedAt: Long,
)

@Immutable
data class AdaptiveRecalibration(
    val previousWeightKg: Double,
    val currentWeightKg: Double,
    val newDailyCalories: Int,
    val newDailyProteinG: Int,
    val newPaceKgPerWeek: Double,
    val newWeeklyStepTarget: Int,
    val message: String,
    val caloriesChanged: Boolean,
)

object HabitIntelligenceEngine {
    const val WEEKLY_ON_PLATE_TARGET = 6
    const val COMEBACK_GAP_DAYS = 2L
    const val STRONG_WEEKLY_LOSS_KG = 1.25

    /** Monday-based week start for an epoch day (epoch day 0 = Thursday 1970-01-01). */
    fun weekStartEpochDay(epochDay: Long): Long = epochDay - Math.floorMod(epochDay + 3L, 7L)

    fun weeklyStreakForWeek(
        weekStartEpochDay: Long,
        logs: List<DailyHealthLog>,
        profile: HealthCoachProfile,
        targetDays: Int = WEEKLY_ON_PLATE_TARGET,
    ): WeeklyStreak {
        val weekEnd = weekStartEpochDay + 6L
        val onPlate = logs
            .filter { it.epochDay in weekStartEpochDay..weekEnd }
            .count { it.isOnPlateDay(profile) }
        return WeeklyStreak(
            weekStartEpochDay = weekStartEpochDay,
            onPlateDays = onPlate,
            targetDays = targetDays,
            achieved = onPlate >= targetDays,
        )
    }

    fun weeklyStreaks(
        logs: List<DailyHealthLog>,
        profile: HealthCoachProfile,
        todayEpochDay: Long,
        weeksBack: Int = 12,
    ): List<WeeklyStreak> {
        val currentWeek = weekStartEpochDay(todayEpochDay)
        return (0 until weeksBack).map { offset ->
            weeklyStreakForWeek(currentWeek - offset * 7L, logs, profile)
        }
    }

    /** Consecutive achieved weeks counting back from the current (or last) week. */
    fun resilientStreakWeeks(streaks: List<WeeklyStreak>): Int {
        var count = 0
        for (streak in streaks.sortedByDescending { it.weekStartEpochDay }) {
            if (streak.achieved) count++ else break
        }
        return count
    }

    /**
     * 48h+ comeback reset. Uses the most recent day with any activity/log or submission.
     * Returns a single gentle anchor step instead of guilt or catch-up pressure.
     */
    fun comebackState(
        todayEpochDay: Long,
        logs: List<DailyHealthLog>,
    ): ComebackState {
        val lastActive = logs
            .filter {
                it.submittedAt != null || it.stepsCount > 0 || it.waterMl > 0 ||
                    it.workoutDone || it.breakfastDone || it.lunchDone || it.dinnerDone
            }
            .maxOfOrNull { it.epochDay }
        if (lastActive == null) {
            return ComebackState(
                needsComeback = false,
                daysAway = 0,
                headline = "",
                anchorStep = "",
            )
        }
        val daysAway = (todayEpochDay - lastActive).coerceAtLeast(0)
        if (daysAway < COMEBACK_GAP_DAYS) {
            return ComebackState(
                needsComeback = false,
                daysAway = daysAway,
                headline = "",
                anchorStep = "",
            )
        }
        return ComebackState(
            needsComeback = true,
            daysAway = daysAway,
            headline = "Welcome back — no catching up needed.",
            anchorStep = "One small anchor today: drink a glass of water and log one clean meal. " +
                "Your targets stay exactly the same — no extra restriction.",
        )
    }

    /**
     * User-approved adaptive target recalibration based on current weight.
     * Invariant (PDR-004): missing days NEVER lower calories; weekday deficits are never
     * accelerated to "catch up"; safe calorie floors (1500 male / 1200 female) always hold.
     */
    fun adaptiveRecalibration(
        profile: HealthCoachProfile,
        newWeightKg: Double,
        missedDaysLastWeek: Int = 0,
    ): AdaptiveRecalibration {
        val roundedWeight = round1(newWeightKg)
        val input = profile.toAdaptiveInput().copy(currentWeightKg = roundedWeight)
        val fresh = HealthCoachEngine.buildPlan(input)
        val floor = if (profile.sex == BiologicalSex.MALE) 1500 else 1200

        // Anti-compensation: if days were missed, never reduce calories below the prior target.
        val rawCalories = if (missedDaysLastWeek > 0) {
            max(fresh.dailyCalories, profile.dailyCalories)
        } else {
            fresh.dailyCalories
        }
        val safeCalories = rawCalories.coerceAtLeast(floor)
        val caloriesChanged = safeCalories != profile.dailyCalories
        val message = buildString {
            append("Recalibrated from your current weight ${formatWeight(roundedWeight)} kg. ")
            append("Daily target: $safeCalories kcal")
            if (fresh.dailyProteinG != profile.dailyProteinG) {
                append(" · ${fresh.dailyProteinG}g protein")
            }
            append(". ")
            if (missedDaysLastWeek > 0) {
                append("Because you missed $missedDaysLastWeek day(s), your calories were NOT lowered — ")
                append("no catch-up deficit, just your steady plan. ")
            }
            append("Projected pace stays sustainable at ${String.format(java.util.Locale.US, "%.2f", fresh.requiredWeeklyPaceKg)} kg/week.")
        }

        return AdaptiveRecalibration(
            previousWeightKg = profile.currentWeightKg,
            currentWeightKg = roundedWeight,
            newDailyCalories = safeCalories,
            newDailyProteinG = fresh.dailyProteinG,
            newPaceKgPerWeek = fresh.requiredWeeklyPaceKg,
            newWeeklyStepTarget = fresh.dailyStepsTarget,
            message = message,
            caloriesChanged = caloriesChanged,
        )
    }

    /** True when a user has lost/gained enough that targets should be refreshed. */
    fun shouldRecalibrate(profile: HealthCoachProfile): Boolean =
        abs(profile.currentWeightKg - profile.startingWeightKg) >= 2.0 ||
            abs(profile.currentWeightKg - profile.targetWeightKg) < 0.5

    fun paceAlert(weeklyChangeKg: Double): String? {
        // Only a weight-loss alert when losing too quickly.
        if (weeklyChangeKg < -STRONG_WEEKLY_LOSS_KG) {
            return "Your recent weight trend is faster than 1.25 kg/week. Keep your calorie floor and " +
                "talk to a doctor if this continues — steady, sustainable loss is the goal."
        }
        return null
    }

    private fun formatWeight(v: Double): String =
        String.format(java.util.Locale.US, "%.1f", v)

    private fun round1(v: Double): Double = (v * 10.0).toLong() / 10.0
}
