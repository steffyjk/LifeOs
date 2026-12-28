package com.steffy.reclaim.coach

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.steffy.reclaim.data.coach.RoomHealthCoachRepository
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.domain.BiologicalSex
import com.steffy.reclaim.domain.CoachActivityLevel
import com.steffy.reclaim.domain.CoachStyle
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DietPreference
import com.steffy.reclaim.domain.FoodEnvironment
import com.steffy.reclaim.domain.HealthCoachEngine
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.domain.HealthOnboardingField
import com.steffy.reclaim.domain.HealthOnboardingInput
import com.steffy.reclaim.domain.JointFilter
import com.steffy.reclaim.domain.MealPattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HealthCoachEngineAndRepoTest {

    @Test
    fun bodyStepValidationEnforcesStrictSrsBounds() {
        val invalid = HealthOnboardingDraft(
            name = " ",
            age = "12",
            heightCm = "95",
            currentWeightKg = "20",
            targetWeightKg = "20.2",
            durationMonths = "0",
        )
        val errors = HealthCoachEngine.validateBodyStep(invalid)
        assertTrue(HealthOnboardingField.NAME in errors)
        assertTrue(HealthOnboardingField.AGE in errors)
        assertTrue(HealthOnboardingField.HEIGHT_CM in errors)
        assertTrue(HealthOnboardingField.CURRENT_WEIGHT_KG in errors)
        assertTrue(HealthOnboardingField.TARGET_WEIGHT_KG in errors)
        assertTrue(HealthOnboardingField.DURATION_MONTHS in errors)

        val valid = HealthOnboardingDraft(
            name = "Alex",
            age = "28",
            heightCm = "172",
            currentWeightKg = "95.0",
            targetWeightKg = "70.0",
            durationMonths = "4",
        )
        assertTrue(HealthCoachEngine.validateBodyStep(valid).isEmpty())
    }

    @Test
    fun srsPlanEngineComputesSafeFloorAndFourMonthRoadmapFor25KgLoss() {
        val input = HealthOnboardingInput(
            name = "Alex",
            sex = BiologicalSex.MALE,
            age = 28,
            heightCm = 172.0,
            currentWeightKg = 95.0,
            targetWeightKg = 70.0,
            durationMonths = 4,
            dietType = DietPreference.PURE_VEG,
            mealPattern = MealPattern.THREE_CLEAN_MEALS,
            foodEnvironment = FoodEnvironment.HOME_COOKED,
            activityLevel = CoachActivityLevel.LIGHT,
            jointFilter = JointFilter.STANDARD,
            wakeTime = "07:00",
            sleepTime = "23:00",
            cutouts = setOf(CutoutRule.ZERO_SUGAR, CutoutRule.NO_JUNK),
            coachStyle = CoachStyle.DIRECT,
        )
        val plan = HealthCoachEngine.buildPlan(input)

        assertTrue(plan.isWeightLoss)
        assertEquals(25.0, plan.totalDeltaKg, 0.01)
        assertNotNull(plan.paceGuardrailWarning)
        assertTrue(plan.dailyCalories >= 1500)
        assertEquals(98, plan.dailyProteinG)
        assertTrue(plan.dailyWaterMl in 2500..4000)
        assertEquals(8500, plan.dailyStepsTarget)
        assertEquals(4, plan.monthlyRoadmap.size)
        assertEquals(70.0, plan.monthlyRoadmap.last().targetWeightKg, 0.01)
    }

    @Test
    fun migration3To4CreatesHealthCoachTablesWithoutDataLoss() {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "reclaim-v3-to-v4-test.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE profile_configuration (" +
                                "profileId INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
                                "age INTEGER NOT NULL, heightCm INTEGER NOT NULL, " +
                                "startingWeightKg REAL NOT NULL, currentWeightKg REAL NOT NULL, " +
                                "goalWeightKg REAL NOT NULL, goalDate TEXT NOT NULL, " +
                                "journeyStartEpochDay INTEGER NOT NULL, selectedPlan TEXT NOT NULL)",
                        )
                        db.execSQL(
                            "INSERT INTO profile_configuration VALUES (1, 'Alex', 28, 172, 95.0, 95.0, 70.0, '2027-04-28', 20600, 'ACCELERATED')",
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        try {
            val db = helper.writableDatabase
            ReclaimDatabase.MIGRATION_3_4.migrate(db)
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='health_coach_profile'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='daily_health_logs'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT currentWeightKg FROM profile_configuration WHERE profileId = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(95.0, c.getDouble(0), 0.01)
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun repositoryPersistsPhase1PlanLiveLogsWeightAndNightCheckIn() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(context, ReclaimDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = RoomHealthCoachRepository(db)
            val today = 20_800L
            val plan = HealthCoachEngine.buildPlan(
                HealthOnboardingInput(
                    name = "Alex",
                    sex = BiologicalSex.MALE,
                    age = 28,
                    heightCm = 172.0,
                    currentWeightKg = 95.0,
                    targetWeightKg = 70.0,
                    durationMonths = 4,
                    dietType = DietPreference.PURE_VEG,
                    mealPattern = MealPattern.THREE_CLEAN_MEALS,
                    foodEnvironment = FoodEnvironment.HOME_COOKED,
                    activityLevel = CoachActivityLevel.LIGHT,
                    jointFilter = JointFilter.LOW_IMPACT,
                    wakeTime = "07:00",
                    sleepTime = "23:00",
                    cutouts = setOf(CutoutRule.ZERO_SUGAR),
                    coachStyle = CoachStyle.DIRECT,
                ),
            )
            repo.saveGeneratedPlan(plan, today)

            val savedProfile = repo.observeProfile().first()
            assertNotNull(savedProfile)
            assertTrue(savedProfile!!.onboardingCompleted)
            assertEquals(70.0, savedProfile.targetWeightKg, 0.01)

            // Live Phase 2 logs
            repo.addWater(today, 500)
            repo.addSteps(today, 4500)
            repo.toggleMeal(today, 1)
            repo.toggleWorkout(today)
            repo.toggleCutout(today, CutoutRule.ZERO_SUGAR)
            repo.logSleep(today, 7.5)
            repo.logWeightKg(93.8)
            repo.submitNightCheckIn(today, 5, "Walked 4.5k and stayed clean")

            val log = repo.observeTodayLog(today).first()
            assertEquals(500, log.waterMl)
            assertEquals(4500, log.stepsCount)
            assertTrue(log.breakfastDone)
            assertTrue(log.workoutDone)
            assertTrue(log.sugarFree)
            assertEquals(7.5, log.sleepHours, 0.01)
            assertNotNull(log.submittedAt)
            assertEquals(5, log.moodScore)

            val updatedProfile = repo.observeProfile().first()!!
            assertEquals(93.8, updatedProfile.currentWeightKg, 0.01)
            assertEquals(93.8, repo.observeWeightHistory().first().first().weightKg, 0.01)

            // Offline Mentor Coach uses real live values
            val reply = HealthCoachEngine.generateMentorReply("Plan my day", updatedProfile, log, listOf(log))
            assertTrue(reply.contains("4000 steps left"))
        } finally {
            db.close()
        }
    }
}
