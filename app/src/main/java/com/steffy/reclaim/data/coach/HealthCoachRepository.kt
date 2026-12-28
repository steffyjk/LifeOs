package com.steffy.reclaim.data.coach

import androidx.room.withTransaction
import com.steffy.reclaim.database.DailyHealthLogEntity
import com.steffy.reclaim.database.HealthCoachProfileEntity
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.database.WeightEntryEntity
import com.steffy.reclaim.domain.AdaptiveRecalibration
import com.steffy.reclaim.domain.BiologicalSex
import com.steffy.reclaim.domain.CoachActivityLevel
import com.steffy.reclaim.domain.CoachStyle
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DailyHealthLog
import com.steffy.reclaim.domain.DietPreference
import com.steffy.reclaim.domain.FoodEnvironment
import com.steffy.reclaim.domain.GeneratedHealthPlan
import com.steffy.reclaim.domain.HealthCoachEngine
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.JointFilter
import com.steffy.reclaim.domain.MealPattern
import com.steffy.reclaim.weight.WeightEntry
import com.steffy.reclaim.weight.WeightTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.roundToLong

interface HealthCoachRepository {
    fun observeProfile(): Flow<HealthCoachProfile?>
    fun observeTodayLog(epochDay: Long): Flow<DailyHealthLog>
    fun observeRecentLogs(fromEpochDay: Long): Flow<List<DailyHealthLog>>
    fun observeAllLogs(): Flow<List<DailyHealthLog>>
    fun observeWeightHistory(): Flow<List<WeightEntry>>

    suspend fun saveGeneratedPlan(plan: GeneratedHealthPlan, todayEpochDay: Long)
    suspend fun addWater(epochDay: Long, deltaMl: Int)
    suspend fun addSteps(epochDay: Long, deltaSteps: Int)
    suspend fun setSteps(epochDay: Long, steps: Int)
    suspend fun toggleMeal(epochDay: Long, slot: Int)
    suspend fun updateMealNotes(epochDay: Long, notes: String)
    suspend fun toggleWorkout(epochDay: Long)
    suspend fun toggleCutout(epochDay: Long, rule: CutoutRule)
    suspend fun logSleep(epochDay: Long, hours: Double)
    suspend fun logWeightKg(weightKg: Double)
    suspend fun updateWeightEntry(id: String, weightKg: Double)
    suspend fun submitNightCheckIn(epochDay: Long, moodScore: Int, note: String)
    suspend fun applyAdaptiveRecalibration(recalibration: AdaptiveRecalibration, epochDay: Long)
    suspend fun exportBackupJson(): String
}

class RoomHealthCoachRepository(
    private val database: ReclaimDatabase,
    private val preferences: PreferencesStore = PreferencesStore(),
) : HealthCoachRepository {
    private val coachDao = database.healthCoachDao()
    private val weightDao = database.weightDao()

    override fun observeProfile(): Flow<HealthCoachProfile?> =
        coachDao.observeProfile().map { it?.toDomain() }

    override fun observeTodayLog(epochDay: Long): Flow<DailyHealthLog> =
        coachDao.observeLogForDay(epochDay).map { entity ->
            entity?.toDomain() ?: DailyHealthLog(epochDay = epochDay)
        }

    override fun observeRecentLogs(fromEpochDay: Long): Flow<List<DailyHealthLog>> =
        coachDao.observeLogsFrom(fromEpochDay).map { list -> list.map { it.toDomain() } }

    override fun observeAllLogs(): Flow<List<DailyHealthLog>> =
        coachDao.observeLogsFrom(0L).map { list -> list.map { it.toDomain() } }

    override fun observeWeightHistory(): Flow<List<WeightEntry>> =
        weightDao.observeHistory().map { list ->
            list.map {
                WeightEntry(
                    id = it.id,
                    weightKg = it.weightKg,
                    recordedAt = it.recordedAt,
                    createdAt = it.createdAt,
                )
            }
        }

    override suspend fun saveGeneratedPlan(plan: GeneratedHealthPlan, todayEpochDay: Long) {
        database.withTransaction {
            val input = plan.input
            val existing = coachDao.loadProfile()
            val startKg = existing?.startingWeightKg ?: input.currentWeightKg
            val latestLogged = weightDao.loadLatest()
            // Editing an existing profile must keep the newly entered current weight.
            val currentKg = if (existing != null) {
                input.currentWeightKg
            } else {
                latestLogged?.weightKg ?: input.currentWeightKg
            }
            val startDay = existing?.journeyStartEpochDay ?: todayEpochDay

            val entity = HealthCoachProfileEntity(
                id = HealthCoachProfileEntity.SINGLETON_ID,
                onboardingCompleted = true,
                name = input.name,
                sex = input.sex.name,
                age = input.age,
                heightCm = input.heightCm,
                startingWeightKg = startKg,
                currentWeightKg = currentKg,
                targetWeightKg = input.targetWeightKg,
                durationMonths = input.durationMonths,
                journeyStartEpochDay = startDay,
                dietType = input.dietType.name,
                mealPattern = input.mealPattern.name,
                foodEnvironment = input.foodEnvironment.name,
                activityLevel = input.activityLevel.name,
                jointFilter = input.jointFilter.name,
                wakeTime = input.wakeTime,
                sleepTime = input.sleepTime,
                wakeMinutes = com.steffy.reclaim.domain.TimeFormat.parseHhMm(input.wakeTime)
                    ?: com.steffy.reclaim.domain.TimeFormat.DEFAULT_WAKE_MINUTES,
                sleepMinutes = com.steffy.reclaim.domain.TimeFormat.parseHhMm(input.sleepTime)
                    ?: com.steffy.reclaim.domain.TimeFormat.DEFAULT_SLEEP_MINUTES,
                cutoutsCsv = input.cutouts.joinToString(",") { it.name },
                coachStyle = input.coachStyle.name,
                dailyCalories = plan.dailyCalories,
                dailyProteinG = plan.dailyProteinG,
                dailyWaterMl = plan.dailyWaterMl,
                dailyStepsTarget = plan.dailyStepsTarget,
                dailySleepHours = plan.dailySleepHours,
                weeklyOnPlateDays = plan.weeklyOnPlateDays,
                paceKgPerWeek = plan.requiredWeeklyPaceKg,
            )
            coachDao.saveProfile(entity)

            // Record initial weight entry if none exists yet
            if (latestLogged == null) {
                val now = System.currentTimeMillis()
                weightDao.insert(
                    WeightEntryEntity(
                        id = UUID.randomUUID().toString(),
                        weightKg = currentKg,
                        recordedAt = now,
                        createdAt = now,
                    ),
                )
            } else if (existing != null && latestLogged.weightKg != currentKg) {
                // Keep weight history in sync when the user edits current weight in profile.
                val now = System.currentTimeMillis()
                val window = WeightTime.localDayWindow(now)
                val existingToday = weightDao.loadForLocalDay(window.startInclusive, window.endExclusive)
                if (existingToday != null) {
                    weightDao.update(existingToday.copy(weightKg = currentKg, recordedAt = now))
                } else {
                    weightDao.insert(
                        WeightEntryEntity(
                            id = UUID.randomUUID().toString(),
                            weightKg = currentKg,
                            recordedAt = now,
                            createdAt = now,
                        ),
                    )
                }
            }

        }
    }

    override suspend fun addWater(epochDay: Long, deltaMl: Int) {
        mutateDay(epochDay) { log ->
            log.copy(waterMl = (log.waterMl + deltaMl).coerceIn(0, 8000))
        }
    }

    override suspend fun addSteps(epochDay: Long, deltaSteps: Int) {
        mutateDay(epochDay) { log ->
            log.copy(stepsCount = (log.stepsCount + deltaSteps).coerceIn(0, 50_000))
        }
    }

    override suspend fun setSteps(epochDay: Long, steps: Int) {
        mutateDay(epochDay) { log ->
            log.copy(stepsCount = steps.coerceIn(0, 50_000))
        }
    }

    override suspend fun toggleMeal(epochDay: Long, slot: Int) {
        mutateDay(epochDay) { log ->
            when (slot) {
                1 -> log.copy(breakfastDone = !log.breakfastDone)
                2 -> log.copy(lunchDone = !log.lunchDone)
                else -> log.copy(dinnerDone = !log.dinnerDone)
            }
        }
    }

    override suspend fun updateMealNotes(epochDay: Long, notes: String) {
        mutateDay(epochDay) { log ->
            log.copy(mealNotes = notes.take(240))
        }
    }

    override suspend fun toggleWorkout(epochDay: Long) {
        mutateDay(epochDay) { log ->
            log.copy(workoutDone = !log.workoutDone)
        }
    }

    override suspend fun toggleCutout(epochDay: Long, rule: CutoutRule) {
        mutateDay(epochDay) { log ->
            when (rule) {
                CutoutRule.ZERO_SUGAR -> log.copy(sugarFree = !log.sugarFree)
                CutoutRule.NO_JUNK -> log.copy(noJunk = !log.noJunk)
                CutoutRule.NO_LATE_EATING -> log.copy(noLateEating = !log.noLateEating)
                CutoutRule.HIGH_PROTEIN -> log.copy(highProteinDone = !log.highProteinDone)
            }
        }
    }

    override suspend fun logSleep(epochDay: Long, hours: Double) {
        val rounded = (hours.coerceIn(0.0, 16.0) * 10.0).roundToLong() / 10.0
        mutateDay(epochDay) { log ->
            log.copy(sleepHours = rounded)
        }
    }

    override suspend fun logWeightKg(weightKg: Double) {
        val rounded = (weightKg.coerceIn(30.0, 300.0) * 10.0).roundToLong() / 10.0
        database.withTransaction {
            val now = System.currentTimeMillis()
            val window = WeightTime.localDayWindow(now)
            val existingToday = weightDao.loadForLocalDay(window.startInclusive, window.endExclusive)
            if (existingToday != null) {
                weightDao.update(existingToday.copy(weightKg = rounded, recordedAt = now))
            } else {
                weightDao.insert(
                    WeightEntryEntity(
                        id = UUID.randomUUID().toString(),
                        weightKg = rounded,
                        recordedAt = now,
                        createdAt = now,
                    ),
                )
            }
            coachDao.loadProfile()?.let { p ->
                coachDao.saveProfile(p.copy(currentWeightKg = rounded))
            }
        }
    }

    override suspend fun updateWeightEntry(id: String, weightKg: Double) {
        val rounded = (weightKg.coerceIn(30.0, 300.0) * 10.0).roundToLong() / 10.0
        database.withTransaction {
            val existing = weightDao.loadById(id) ?: return@withTransaction
            weightDao.update(existing.copy(weightKg = rounded))
            val latest = weightDao.loadLatest()?.weightKg ?: rounded
            coachDao.loadProfile()?.let { p ->
                coachDao.saveProfile(p.copy(currentWeightKg = latest))
            }
        }
    }

    override suspend fun applyAdaptiveRecalibration(recalibration: AdaptiveRecalibration, epochDay: Long) {
        database.withTransaction {
            val existing = coachDao.loadProfile() ?: return@withTransaction
            coachDao.saveProfile(
                existing.copy(
                    currentWeightKg = recalibration.currentWeightKg,
                    dailyCalories = recalibration.newDailyCalories,
                    dailyProteinG = recalibration.newDailyProteinG,
                    dailyStepsTarget = recalibration.newWeeklyStepTarget,
                    paceKgPerWeek = recalibration.newPaceKgPerWeek,
                ),
            )
        }
    }

    override suspend fun exportBackupJson(): String = database.withTransaction {
        BackupSerializer.serialize(
            BackupData(
                schemaVersion = BackupSerializer.SCHEMA_VERSION,
                profile = coachDao.loadProfile(),
                logs = coachDao.loadAllLogs(),
                weights = weightDao.loadHistory(),
                workoutTemplates = database.workoutDao().loadTemplates(),
                workoutLogs = database.workoutDao().loadAllLogs(),
                foods = database.nutritionDao().loadFoods(),
                mealEntries = database.nutritionDao().loadAllEntries(),
                streaks = database.habitIntelDao().loadStreaks(),
                reviews = database.habitIntelDao().loadReviews(),
                coachMessages = database.coachMessageDao().loadMessages(),
                planBlocks = database.plannerDao().loadAllBlocks(),
            ),
            System.currentTimeMillis(),
        )
    }

    override suspend fun submitNightCheckIn(epochDay: Long, moodScore: Int, note: String) {
        mutateDay(epochDay) { log ->
            log.copy(
                moodScore = moodScore.coerceIn(1, 5),
                nightNote = note.trim().take(280),
                submittedAt = System.currentTimeMillis(),
            )
        }
    }

    private suspend fun mutateDay(
        epochDay: Long,
        transform: (DailyHealthLogEntity) -> DailyHealthLogEntity,
    ) {
        database.withTransaction {
            val existing = coachDao.loadLogForDay(epochDay) ?: DailyHealthLogEntity(
                epochDay = epochDay,
                stepsCount = 0,
                waterMl = 0,
                breakfastDone = false,
                lunchDone = false,
                dinnerDone = false,
                mealNotes = "",
                sleepHours = 0.0,
                workoutDone = false,
                sugarFree = false,
                noJunk = false,
                noLateEating = false,
                submittedAt = null,
                moodScore = 4,
                nightNote = "",
                highProteinDone = false,
                isLocked = false,
            )
            coachDao.upsertLog(transform(existing))
        }
    }
}

private fun HealthCoachProfileEntity.toDomain(): HealthCoachProfile {
    val parsedCutouts = cutoutsCsv.split(",")
        .mapNotNull { token -> CutoutRule.entries.firstOrNull { it.name == token.trim() } }
        .toSet()
    return HealthCoachProfile(
        onboardingCompleted = onboardingCompleted,
        name = name,
        sex = BiologicalSex.entries.firstOrNull { it.name == sex } ?: BiologicalSex.MALE,
        age = age,
        heightCm = heightCm,
        startingWeightKg = startingWeightKg,
        currentWeightKg = currentWeightKg,
        targetWeightKg = targetWeightKg,
        durationMonths = durationMonths,
        journeyStartEpochDay = journeyStartEpochDay,
        dietType = DietPreference.entries.firstOrNull { it.name == dietType } ?: DietPreference.PURE_VEG,
        mealPattern = MealPattern.entries.firstOrNull { it.name == mealPattern } ?: MealPattern.THREE_CLEAN_MEALS,
        foodEnvironment = FoodEnvironment.entries.firstOrNull { it.name == foodEnvironment } ?: FoodEnvironment.HOME_COOKED,
        activityLevel = CoachActivityLevel.entries.firstOrNull { it.name == activityLevel } ?: CoachActivityLevel.LIGHT,
        jointFilter = JointFilter.entries.firstOrNull { it.name == jointFilter } ?: JointFilter.STANDARD,
        wakeTime = wakeTime,
        sleepTime = sleepTime,
        cutouts = parsedCutouts,
        coachStyle = CoachStyle.entries.firstOrNull { it.name == coachStyle } ?: CoachStyle.DIRECT,
        dailyCalories = dailyCalories,
        dailyProteinG = dailyProteinG,
        dailyWaterMl = dailyWaterMl,
        dailyStepsTarget = dailyStepsTarget,
        dailySleepHours = dailySleepHours,
        weeklyOnPlateDays = weeklyOnPlateDays,
        paceKgPerWeek = paceKgPerWeek,
    )
}

private fun DailyHealthLogEntity.toDomain() = DailyHealthLog(
    epochDay = epochDay,
    stepsCount = stepsCount,
    waterMl = waterMl,
    breakfastDone = breakfastDone,
    lunchDone = lunchDone,
    dinnerDone = dinnerDone,
    mealNotes = mealNotes,
    sleepHours = sleepHours,
    workoutDone = workoutDone,
    sugarFree = sugarFree,
    noJunk = noJunk,
    noLateEating = noLateEating,
    highProteinDone = highProteinDone,
    isLocked = isLocked,
    submittedAt = submittedAt,
    moodScore = moodScore,
    nightNote = nightNote,
)
