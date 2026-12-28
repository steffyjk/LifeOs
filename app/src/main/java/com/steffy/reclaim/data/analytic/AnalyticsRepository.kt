package com.steffy.reclaim.data.analytic

import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.domain.AnalyticsEngine
import com.steffy.reclaim.domain.AnalyticsReport
import com.steffy.reclaim.domain.DailyHealthLog
import com.steffy.reclaim.domain.HabitIntelligenceEngine
import com.steffy.reclaim.domain.HabitStreak
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.WeeklyReview
import com.steffy.reclaim.domain.WeightSample
import com.steffy.reclaim.profile.ProfileDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.roundToLong

/** Read-only-like analytics repository that persists weekly snapshots in Room v7. */
class RoomAnalyticsRepository(private val database: ReclaimDatabase) {
    private val weights = database.weightDao()
    private val logs = database.healthCoachDao()
    private val habitDao = database.habitIntelDao()

    fun observeWeightSamples(): Flow<List<WeightSample>> =
        weights.observeHistory().map { list ->
            list.map { entry ->
                WeightSample(
                    epochDay = epochDayOf(entry.recordedAt),
                    weightKg = entry.weightKg,
                )
            }
        }

    fun observeAllLogs(): Flow<List<DailyHealthLog>> =
        logs.observeLogsFrom(0L).map { list ->
            list.map {
                DailyHealthLog(
                    epochDay = it.epochDay,
                    stepsCount = it.stepsCount,
                    waterMl = it.waterMl,
                    breakfastDone = it.breakfastDone,
                    lunchDone = it.lunchDone,
                    dinnerDone = it.dinnerDone,
                    mealNotes = it.mealNotes,
                    sleepHours = it.sleepHours,
                    workoutDone = it.workoutDone,
                    sugarFree = it.sugarFree,
                    noJunk = it.noJunk,
                    noLateEating = it.noLateEating,
                    highProteinDone = it.highProteinDone,
                    isLocked = it.isLocked,
                    submittedAt = it.submittedAt,
                    moodScore = it.moodScore,
                    nightNote = it.nightNote,
                )
            }
        }

    fun observeStreaks(): Flow<List<HabitStreak>> =
        habitDao.observeStreaks().map { list ->
            list.map { HabitStreak(it.weekStartEpochDay, it.onPlateDays, it.targetDays, it.achieved) }
        }

    fun observeReviews(): Flow<List<WeeklyReview>> =
        habitDao.observeReviews().map { list ->
            list.map {
                WeeklyReview(
                    weekStartEpochDay = it.weekStartEpochDay,
                    avgWeightKg = it.avgWeightKg,
                    minWeightKg = it.minWeightKg,
                    maxWeightKg = it.maxWeightKg,
                    weeklyPaceKg = it.weeklyPaceKg,
                    onPlateDays = it.onPlateDays,
                    avgSleepHours = it.avgSleepHours,
                    avgSteps = it.avgSteps,
                    avgAdherence = it.avgAdherence,
                    notes = it.notes,
                    generatedAt = it.generatedAt,
                )
            }
        }

    suspend fun snapshotWeeklyReview(
        profile: HealthCoachProfile,
        todayEpochDay: Long,
        days: List<DailyHealthLog>,
        weightSamples: List<WeightSample>,
    ) {
        val weekStart = HabitIntelligenceEngine.weekStartEpochDay(todayEpochDay)
        val weekLogs = days.filter { it.epochDay in weekStart..(weekStart + 6L) }
        if (weekLogs.isEmpty()) return
        val report = AnalyticsEngine.buildReport(
            weightSamples = weightSamples,
            logs = days,
            profile = profile,
            todayEpochDay = todayEpochDay,
        )
        val weekWeights = weightSamples.filter { it.epochDay in weekStart..(weekStart + 6L) }.map { it.weightKg }
        val streak = HabitIntelligenceEngine.weeklyStreakForWeek(weekStart, days, profile)
        habitDao.upsertStreak(
            com.steffy.reclaim.database.HabitStreakEntity(
                weekStartEpochDay = weekStart,
                onPlateDays = streak.onPlateDays,
                targetDays = streak.targetDays,
                achieved = streak.achieved,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        habitDao.upsertReview(
            com.steffy.reclaim.database.WeeklyReviewEntity(
                weekStartEpochDay = weekStart,
                avgWeightKg = if (weekWeights.isEmpty()) profile.currentWeightKg else weekWeights.average(),
                minWeightKg = weekWeights.minOrNull() ?: profile.currentWeightKg,
                maxWeightKg = weekWeights.maxOrNull() ?: profile.currentWeightKg,
                weeklyPaceKg = report.weeklyPaceKg,
                onPlateDays = streak.onPlateDays,
                avgSleepHours = report.avgSleepHours,
                avgSteps = report.avgSteps,
                avgAdherence = weekLogs.count { it.isOnPlateDay(profile) } / 7.0,
                notes = report.monthlyDigest,
                generatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private fun epochDayOf(millis: Long): Long {
        // Weight entries record local timestamps; use local day window start converted to epoch day.
        val window = com.steffy.reclaim.weight.WeightTime.localDayWindow(millis)
        val localDate = java.util.Calendar.getInstance().apply { timeInMillis = window.startInclusive }
        val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US).apply {
            clear()
            set(localDate.get(java.util.Calendar.YEAR), localDate.get(java.util.Calendar.MONTH), localDate.get(java.util.Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis / 86_400_000L
    }
}
