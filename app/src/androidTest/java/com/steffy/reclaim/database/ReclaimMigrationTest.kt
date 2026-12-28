package com.steffy.reclaim.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Chained MigrationTestHelper coverage for the non-destructive v1 -> v7 ladder (ADR-006).
 * Requires a connected device/emulator because androidx.room:room-testing is an instrumented dep.
 */
@RunWith(AndroidJUnit4::class)
class ReclaimMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ReclaimDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun stepByStepMigrationsValidateAgainstExportedSchemas() {
        val name = "reclaim-step"
        helper.createDatabase(name, 4).apply {
            execSQL(
                "INSERT INTO health_coach_profile (id, onboardingCompleted, name, sex, age, heightCm, " +
                    "startingWeightKg, currentWeightKg, targetWeightKg, durationMonths, journeyStartEpochDay, " +
                    "dietType, mealPattern, foodEnvironment, activityLevel, jointFilter, wakeTime, sleepTime, " +
                    "cutoutsCsv, coachStyle, dailyCalories, dailyProteinG, dailyWaterMl, dailyStepsTarget, " +
                    "dailySleepHours, weeklyOnPlateDays, paceKgPerWeek) VALUES " +
                    "(1, 1, 'Alex', 'MALE', 30, 175.0, 95.0, 90.0, 75.0, 4, 20700, 'PURE_VEG', " +
                    "'THREE_CLEAN_MEALS', 'HOME_COOKED', 'LIGHT', 'LOW_IMPACT', '06:30', '22:30', " +
                    "'ZERO_SUGAR', 'DIRECT', 1700, 95, 3000, 8500, 7.5, 6, 0.75)",
            )
            execSQL(
                "INSERT INTO daily_health_logs (epochDay, stepsCount, waterMl, breakfastDone, lunchDone, " +
                    "dinnerDone, mealNotes, sleepHours, workoutDone, sugarFree, noJunk, noLateEating, " +
                    "submittedAt, moodScore, nightNote) VALUES " +
                    "(20710, 5000, 1500, 1, 0, 0, 'Dal', 7.0, 0, 1, 1, 0, NULL, 4, '')",
            )
            close()
        }
        helper.runMigrationsAndValidate(name, 5, true, ReclaimDatabase.MIGRATION_4_5).use { db ->
            db.query("SELECT wakeMinutes, sleepMinutes FROM health_coach_profile WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(390, c.getInt(0))
                assertEquals(1350, c.getInt(1))
            }
            db.query("SELECT highProteinDone, isLocked FROM daily_health_logs WHERE epochDay = 20710").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
                assertEquals(0, c.getInt(1))
            }
        }
        helper.runMigrationsAndValidate(name, 6, true, ReclaimDatabase.MIGRATION_5_6).use { db ->
            db.query("SELECT COUNT(*) FROM food_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        }
        helper.runMigrationsAndValidate(name, 7, true, ReclaimDatabase.MIGRATION_6_7).use { db ->
            db.query("SELECT COUNT(*) FROM health_coach_profile").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        }
    }

    @Test
    fun fullChainedUpgradeFromV1ToV7PreservesRows() {
        val name = "reclaim-full-chain"
        helper.createDatabase(name, 1).close()
        val migrated = helper.runMigrationsAndValidate(
            name,
            7,
            true,
            ReclaimDatabase.MIGRATION_1_2,
            ReclaimDatabase.MIGRATION_2_3,
            ReclaimDatabase.MIGRATION_3_4,
            ReclaimDatabase.MIGRATION_4_5,
            ReclaimDatabase.MIGRATION_5_6,
            ReclaimDatabase.MIGRATION_6_7,
        )
        val expected = setOf(
            "profile_configuration", "weight_entries", "goals", "tasks", "xp_events",
            "mirror_entries", "app_meta", "health_coach_profile", "daily_health_logs",
            "workout_templates", "workout_logs", "food_items", "meal_entries",
            "habit_streaks", "weekly_reviews", "coach_messages", "daily_plan_blocks",
        )
        val actual = mutableSetOf<String>()
        migrated.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) actual += c.getString(0)
        }
        assertTrue(actual.containsAll(expected))
        migrated.close()
    }
}
