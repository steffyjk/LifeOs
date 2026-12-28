package com.steffy.reclaim.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    ],
    version = 4,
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

        @Volatile
        private var instance: ReclaimDatabase? = null

        fun getInstance(context: Context): ReclaimDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ReclaimDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build().also { instance = it }
        }
    }
}
