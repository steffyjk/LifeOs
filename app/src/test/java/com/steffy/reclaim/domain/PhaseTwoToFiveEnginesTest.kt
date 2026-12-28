package com.steffy.reclaim.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseTwoToFiveEnginesTest {

    private fun profile(
        sex: BiologicalSex = BiologicalSex.MALE,
        current: Double = 90.0,
        start: Double = 95.0,
        target: Double = 70.0,
        dailyCalories: Int = 1800,
        protein: Int = 105,
        steps: Int = 8500,
    ) = HealthCoachProfile(
        onboardingCompleted = true,
        name = "Alex",
        sex = sex,
        age = 30,
        heightCm = 172.0,
        startingWeightKg = start,
        currentWeightKg = current,
        targetWeightKg = target,
        durationMonths = 6,
        journeyStartEpochDay = 20_000L,
        dietType = DietPreference.PURE_VEG,
        mealPattern = MealPattern.THREE_CLEAN_MEALS,
        foodEnvironment = FoodEnvironment.HOME_COOKED,
        activityLevel = CoachActivityLevel.LIGHT,
        jointFilter = JointFilter.LOW_IMPACT,
        wakeTime = "07:00",
        sleepTime = "23:00",
        cutouts = setOf(CutoutRule.ZERO_SUGAR),
        coachStyle = CoachStyle.DIRECT,
        dailyCalories = dailyCalories,
        dailyProteinG = protein,
        dailyWaterMl = 3000,
        dailyStepsTarget = steps,
        dailySleepHours = 7.5,
        weeklyOnPlateDays = 6,
        paceKgPerWeek = 0.7,
    )

    private fun log(
        day: Long,
        steps: Int = 9000,
        water: Int = 3000,
        sleep: Double = 8.0,
        allMeals: Boolean = true,
    ) = DailyHealthLog(
        epochDay = day,
        stepsCount = steps,
        waterMl = water,
        breakfastDone = allMeals,
        lunchDone = allMeals,
        dinnerDone = allMeals,
        sleepHours = sleep,
        workoutDone = true,
        sugarFree = true,
    )

    @Test
    fun workoutEngineFiltersJointSafeAndComputesProgress() {
        val templates = listOf(
            WorkoutTemplate("1", "Gentle Walk", WorkoutCategory.WALKING, "steps", "d", 20, WorkoutIntensity.GENTLE, true, 60),
            WorkoutTemplate("2", "Run", WorkoutCategory.CARDIO, "cardio", "d", 20, WorkoutIntensity.ENERGETIC, false, 150),
        )
        val filtered = WorkoutEngine.filterAndSort(templates, JointFilter.LOW_IMPACT, CoachActivityLevel.LIGHT)
        assertEquals(listOf("1"), filtered.map { it.id })
        val progress = WorkoutEngine.sessionProgress(templates[0], 600)
        assertEquals(1200, progress.totalSeconds)
        assertEquals(0.5f, progress.progressFraction, 0.001f)
        assertFalse(progress.isFinished)
        assertTrue(WorkoutEngine.PAIN_STOP_GUIDANCE.contains("Stop immediately"))
        val swap = WorkoutEngine.swapAlternative(templates[1], templates, JointFilter.LOW_IMPACT, CoachActivityLevel.LIGHT)
        assertEquals("1", swap?.id)
    }

    @Test
    fun nutritionEngineScalesAndRespectsCalorieFloor() {
        val roti = FoodItem("f1", "Roti", "Breads", "PURE_VEG", "1 roti", 40.0, 100, 3.0, 20.0, 1.5)
        val scaled = NutritionEstimatorEngine.scale(roti, 2.0)
        assertEquals(200, scaled.calories)
        assertEquals(6.0, scaled.proteinG, 0.01)
        assertTrue(NutritionEstimatorEngine.calorieStatus(900, 1800, BiologicalSex.FEMALE) == CalorieStatus.BELOW_FLOOR)
        assertTrue(NutritionEstimatorEngine.calmCalorieMessage(CalorieStatus.BELOW_FLOOR, 900, BiologicalSex.FEMALE).contains("1200"))
        assertEquals(1500, NutritionEstimatorEngine.floorFor(BiologicalSex.MALE))
        assertEquals(1200, NutritionEstimatorEngine.floorFor(BiologicalSex.FEMALE))
        assertTrue(NutritionEstimatorEngine.highProteinSwaps(DietPreference.PURE_VEG, FoodEnvironment.HOME_COOKED).isNotEmpty())
    }

    @Test
    fun habitIntelligenceImplementsResilientStreakComebackAndAntiCompensation() {
        // 2026-12-28 is Monday epoch day 20_815. Week start should equal itself.
        val monday = 20_815L
        assertEquals(monday, HabitIntelligenceEngine.weekStartEpochDay(monday))
        assertEquals(monday, HabitIntelligenceEngine.weekStartEpochDay(monday + 6))

        val profile = profile()
        val weekLogs = (0 until 6).map { log(monday + it) } + log(monday + 6, steps = 0, allMeals = false)
        val streak = HabitIntelligenceEngine.weeklyStreakForWeek(monday, weekLogs, profile)
        assertEquals(6, streak.onPlateDays)
        assertTrue(streak.achieved)
        assertEquals(1, HabitIntelligenceEngine.resilientStreakWeeks(listOf(streak)))

        val comeback = HabitIntelligenceEngine.comebackState(todayEpochDay = 20_800L, logs = listOf(log(20_797L)))
        assertTrue(comeback.needsComeback)
        assertEquals(3, comeback.daysAway)
        assertTrue(comeback.anchorStep.isNotEmpty())

        val noComeback = HabitIntelligenceEngine.comebackState(20_800L, listOf(log(20_799L)))
        assertFalse(noComeback.needsComeback)

        // Anti-compensation: missed days never lower calories.
        val recalMissed = HabitIntelligenceEngine.adaptiveRecalibration(profile, newWeightKg = 88.0, missedDaysLastWeek = 3)
        assertTrue(recalMissed.newDailyCalories >= profile.dailyCalories)
        assertTrue(recalMissed.newDailyCalories >= 1500)
        val femaleFloor = HabitIntelligenceEngine.adaptiveRecalibration(
            profile(sex = BiologicalSex.FEMALE, current = 70.0, start = 80.0, dailyCalories = 1250),
            newWeightKg = 68.0,
            missedDaysLastWeek = 0,
        )
        assertTrue(femaleFloor.newDailyCalories >= 1200)
    }

    @Test
    fun analyticsEngineComputesMovingAverageCorrelationsAndPaceAlert() {
        val samples = (0 until 8).map { day ->
            WeightSample(epochDay = 20_780L + day, weightKg = 90.0 - day * 0.3)
        }
        val ma = AnalyticsEngine.movingAverage(samples)
        assertEquals(8, ma.size)
        val firstAvg = ma[6].averageKg
        assertTrue(firstAvg < ma[0].averageKg)
        val pace = AnalyticsEngine.weeklyPaceKg(ma)
        assertTrue(pace < 0.0)

        val profile = profile()
        val logs = (0 until 6).map { day ->
            log(20_810L + day, sleep = if (day % 2 == 0) 8.0 else 5.0)
        }
        val sleep = AnalyticsEngine.sleepVsAdherence(logs, profile)
        assertTrue(sleep.enoughData)
        val report = AnalyticsEngine.buildReport(samples, logs, profile, 20_815L)
        assertEquals(6, report.onPlateDays)
        assertTrue(report.monthlyDigest.isNotEmpty())
        assertNotNull(HabitIntelligenceEngine.paceAlert(-1.5))
        assertNull(HabitIntelligenceEngine.paceAlert(-0.5))
    }

    @Test
    fun nluEngineShortCircuitsMedicalTriageAndReturnsChips() {
        val profile = profile()
        val today = log(20_783L)
        val result = OfflineMentorNluEngine.respond(
            query = "I have chest pain and feel dizzy",
            profile = profile,
            todayLog = today,
            weekLogs = listOf(today),
        )
        assertEquals(CoachIntent.MEDICAL_TRIAGE, result.intent)
        assertTrue(result.medicalTriage)
        assertTrue(result.reply.contains("doctor"))
        assertFalse(result.reply.contains("calories"))

        val plan = OfflineMentorNluEngine.respond("Plan my day", profile, today, listOf(today))
        assertEquals(CoachIntent.PLAN_DAY, plan.intent)
        assertFalse(plan.medicalTriage)
        assertTrue(plan.actionChips.isNotEmpty())

        val reset = OfflineMentorNluEngine.respond("I cheated and ate too much", profile, today, listOf(today))
        assertEquals(CoachIntent.RESET_SLIP, reset.intent)
        assertTrue(reset.reply.contains("NOT cut calories") || reset.reply.contains("Do NOT cut calories"))
    }
}
