package com.steffy.reclaim.database

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.steffy.reclaim.domain.TimeFormat

@Database(
    entities = [
        ProfileEntity::class,
        WeightEntryEntity::class,
        GoalEntity::class,
        TaskEntity::class,
        XpEventEntity::class,
        MirrorEntryEntity::class,
        AppMetaEntity::class,
        HealthCoachProfileEntity::class,
        DailyHealthLogEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutLogEntity::class,
        FoodItemEntity::class,
        MealEntryEntity::class,
        HabitStreakEntity::class,
        WeeklyReviewEntity::class,
        CoachMessageEntity::class,
        DailyPlanBlockEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class ReclaimDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun weightDao(): WeightDao
    abstract fun goalDao(): GoalDao
    abstract fun taskDao(): TaskDao
    abstract fun xpEventDao(): XpEventDao
    abstract fun mirrorDao(): MirrorDao
    abstract fun appMetaDao(): AppMetaDao
    abstract fun healthCoachDao(): HealthCoachDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun habitIntelDao(): HabitIntelDao
    abstract fun coachMessageDao(): CoachMessageDao
    abstract fun plannerDao(): PlannerDao

    companion object {
        const val DATABASE_NAME = "reclaim_database"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weight_entries` " +
                        "(`id` TEXT NOT NULL, `weightKg` REAL NOT NULL, " +
                        "`recordedAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_weight_entries_recordedAt` " +
                        "ON `weight_entries` (`recordedAt`)",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goals` (" +
                        "`id` TEXT NOT NULL, `pillar` TEXT NOT NULL, `templateId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `why` TEXT NOT NULL, `unit` TEXT NOT NULL, " +
                        "`startValue` REAL NOT NULL, `currentValue` REAL NOT NULL, `targetValue` REAL NOT NULL, " +
                        "`gp` INTEGER NOT NULL, `targetGp` INTEGER NOT NULL, " +
                        "`targetEpochDay` INTEGER NOT NULL, `createdEpochDay` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tasks` (" +
                        "`id` TEXT NOT NULL, `goalId` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`why` TEXT NOT NULL, `gpReward` INTEGER NOT NULL, `metricDelta` REAL NOT NULL, " +
                        "`durationMin` INTEGER NOT NULL, `energy` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                        "`plannedEpochDay` INTEGER NOT NULL, `lastCompletedEpochDay` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tasks_goalId` ON `tasks` (`goalId`)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tasks_plannedEpochDay` ON `tasks` (`plannedEpochDay`)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `xp_events` (" +
                        "`id` TEXT NOT NULL, `eventKey` TEXT NOT NULL, `sourceType` TEXT NOT NULL, " +
                        "`sourceId` TEXT NOT NULL, `points` INTEGER NOT NULL, `label` TEXT NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_xp_events_eventKey` ON `xp_events` (`eventKey`)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_xp_events_epochDay` ON `xp_events` (`epochDay`)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mirror_entries` (" +
                        "`epochDay` INTEGER NOT NULL, `answer` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`epochDay`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_meta` (" +
                        "`id` INTEGER NOT NULL, `lastActiveEpochDay` INTEGER NOT NULL, " +
                        "`dailyCapacityMin` INTEGER NOT NULL, `bufferPercent` INTEGER NOT NULL, " +
                        "`mentorTone` TEXT NOT NULL, `themeMode` TEXT NOT NULL, " +
                        "`zeroDayActive` INTEGER NOT NULL, `comebackAnchorTaskId` TEXT, " +
                        "`daysShownUp` INTEGER NOT NULL, `seeded` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `health_coach_profile` (" +
                        "`id` INTEGER NOT NULL, `onboardingCompleted` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, `sex` TEXT NOT NULL, `age` INTEGER NOT NULL, " +
                        "`heightCm` REAL NOT NULL, `startingWeightKg` REAL NOT NULL, " +
                        "`currentWeightKg` REAL NOT NULL, `targetWeightKg` REAL NOT NULL, " +
                        "`durationMonths` INTEGER NOT NULL, `journeyStartEpochDay` INTEGER NOT NULL, " +
                        "`dietType` TEXT NOT NULL, `mealPattern` TEXT NOT NULL, " +
                        "`foodEnvironment` TEXT NOT NULL, `activityLevel` TEXT NOT NULL, " +
                        "`jointFilter` TEXT NOT NULL, `wakeTime` TEXT NOT NULL, `sleepTime` TEXT NOT NULL, " +
                        "`cutoutsCsv` TEXT NOT NULL, `coachStyle` TEXT NOT NULL, " +
                        "`dailyCalories` INTEGER NOT NULL, `dailyProteinG` INTEGER NOT NULL, " +
                        "`dailyWaterMl` INTEGER NOT NULL, `dailyStepsTarget` INTEGER NOT NULL, " +
                        "`dailySleepHours` REAL NOT NULL, `weeklyOnPlateDays` INTEGER NOT NULL, " +
                        "`paceKgPerWeek` REAL NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_health_logs` (" +
                        "`epochDay` INTEGER NOT NULL, `stepsCount` INTEGER NOT NULL, " +
                        "`waterMl` INTEGER NOT NULL, `breakfastDone` INTEGER NOT NULL, " +
                        "`lunchDone` INTEGER NOT NULL, `dinnerDone` INTEGER NOT NULL, " +
                        "`mealNotes` TEXT NOT NULL, `sleepHours` REAL NOT NULL, " +
                        "`workoutDone` INTEGER NOT NULL, `sugarFree` INTEGER NOT NULL, " +
                        "`noJunk` INTEGER NOT NULL, `noLateEating` INTEGER NOT NULL, " +
                        "`submittedAt` INTEGER, `moodScore` INTEGER NOT NULL, " +
                        "`nightNote` TEXT NOT NULL, PRIMARY KEY(`epochDay`))",
                )
            }
        }

        /** v4 -> v5: additive columns for logs/profile hardening + workout template/log tables. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `daily_health_logs` ADD COLUMN `highProteinDone` INTEGER NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    "ALTER TABLE `daily_health_logs` ADD COLUMN `isLocked` INTEGER NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    "ALTER TABLE `health_coach_profile` ADD COLUMN `wakeMinutes` INTEGER NOT NULL DEFAULT 420",
                )
                database.execSQL(
                    "ALTER TABLE `health_coach_profile` ADD COLUMN `sleepMinutes` INTEGER NOT NULL DEFAULT 1380",
                )
                // Normalize existing HH:mm strings into minute offsets without altering legacy strings.
                database.query("SELECT id, wakeTime, sleepTime FROM health_coach_profile").use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                        val wake = parseMinutes(cursor.getStringOrNull("wakeTime"), TimeFormat.DEFAULT_WAKE_MINUTES)
                        val sleep = parseMinutes(cursor.getStringOrNull("sleepTime"), TimeFormat.DEFAULT_SLEEP_MINUTES)
                        database.execSQL(
                            "UPDATE health_coach_profile SET wakeMinutes = $wake, sleepMinutes = $sleep WHERE id = $id",
                        )
                    }
                }

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_templates` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                        "`focus` TEXT NOT NULL, `description` TEXT NOT NULL, `durationMin` INTEGER NOT NULL, " +
                        "`intensity` TEXT NOT NULL, `jointSafe` INTEGER NOT NULL, " +
                        "`caloriesApprox` INTEGER NOT NULL, `isCustom` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_logs` (" +
                        "`id` TEXT NOT NULL, `templateId` TEXT NOT NULL, `templateName` TEXT NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `completedAt` INTEGER, " +
                        "`durationSec` INTEGER NOT NULL, `exercisesDone` TEXT NOT NULL, " +
                        "`swapped` INTEGER NOT NULL, `notes` TEXT NOT NULL, `completed` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_logs_epochDay` ON `workout_logs` (`epochDay`)",
                )
            }
        }

        /** v5 -> v6: additive food catalog + meal entry tables. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `food_items` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                        "`dietType` TEXT NOT NULL, `servingLabel` TEXT NOT NULL, " +
                        "`servingGrams` REAL NOT NULL, `calories` INTEGER NOT NULL, " +
                        "`proteinG` REAL NOT NULL, `carbsG` REAL NOT NULL, `fatG` REAL NOT NULL, " +
                        "`isCustom` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_food_items_name` ON `food_items` (`name`)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_food_items_dietType` ON `food_items` (`dietType`)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `meal_entries` (" +
                        "`id` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `mealSlot` INTEGER NOT NULL, " +
                        "`foodItemId` TEXT, `foodName` TEXT NOT NULL, `servingLabel` TEXT NOT NULL, " +
                        "`servings` REAL NOT NULL, `calories` INTEGER NOT NULL, `proteinG` REAL NOT NULL, " +
                        "`carbsG` REAL NOT NULL, `fatG` REAL NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_meal_entries_epochDay_mealSlot` " +
                        "ON `meal_entries` (`epochDay`, `mealSlot`)",
                )
            }
        }

        /** v6 -> v7: additive habit streaks, weekly reviews, coach messages, planner blocks. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_streaks` (" +
                        "`weekStartEpochDay` INTEGER NOT NULL, `onPlateDays` INTEGER NOT NULL, " +
                        "`targetDays` INTEGER NOT NULL, `achieved` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`weekStartEpochDay`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weekly_reviews` (" +
                        "`weekStartEpochDay` INTEGER NOT NULL, `avgWeightKg` REAL NOT NULL, " +
                        "`minWeightKg` REAL NOT NULL, `maxWeightKg` REAL NOT NULL, " +
                        "`weeklyPaceKg` REAL NOT NULL, `onPlateDays` INTEGER NOT NULL, " +
                        "`avgSleepHours` REAL NOT NULL, `avgSteps` INTEGER NOT NULL, " +
                        "`avgAdherence` REAL NOT NULL, `notes` TEXT NOT NULL, " +
                        "`generatedAt` INTEGER NOT NULL, PRIMARY KEY(`weekStartEpochDay`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `coach_messages` (" +
                        "`id` TEXT NOT NULL, `role` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                        "`intent` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_coach_messages_createdAt` ON `coach_messages` (`createdAt`)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_plan_blocks` (" +
                        "`id` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                        "`startMinutes` INTEGER NOT NULL, `durationMin` INTEGER NOT NULL, " +
                        "`category` TEXT NOT NULL, `done` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_daily_plan_blocks_epochDay` ON `daily_plan_blocks` (`epochDay`)",
                )
            }
        }

        val ALL: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
        )

        private fun Cursor.getStringOrNull(column: String): String? {
            val idx = getColumnIndexOrThrow(column)
            return if (isNull(idx)) null else getString(idx)
        }

        private fun parseMinutes(raw: String?, fallback: Int): Int =
            TimeFormat.parseHhMm(raw ?: "") ?: fallback

        @Volatile
        private var instance: ReclaimDatabase? = null

        fun getInstance(context: Context): ReclaimDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ReclaimDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(*ALL)
                .build().also { instance = it }
        }
    }
}
