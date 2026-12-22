package com.steffy.reclaim.database

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.steffy.reclaim.data.reclaim.RoomReclaimRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReclaimV1MigrationAndRepoTest {
    @Test
    fun migration2To3PreservesExistingTablesAndCreatesV1Tables() {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "reclaim-v2-to-v3-test.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(database: SupportSQLiteDatabase) {
                        database.execSQL(
                            "CREATE TABLE profile_configuration (" +
                                "profileId INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
                                "age INTEGER NOT NULL, heightCm INTEGER NOT NULL, " +
                                "startingWeightKg REAL NOT NULL, currentWeightKg REAL NOT NULL, " +
                                "goalWeightKg REAL NOT NULL, goalDate TEXT NOT NULL, " +
                                "journeyStartEpochDay INTEGER NOT NULL, selectedPlan TEXT NOT NULL)",
                        )
                        database.execSQL(
                            "CREATE TABLE weight_entries (" +
                                "id TEXT NOT NULL PRIMARY KEY, weightKg REAL NOT NULL, " +
                                "recordedAt INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                        )
                        database.execSQL("CREATE INDEX index_weight_entries_recordedAt ON weight_entries (recordedAt)")
                        database.execSQL(
                            "INSERT INTO profile_configuration VALUES (1, 'Alex', 28, 170, 80.0, 78.0, 70.0, '2027-05-01', 20500, 'NORMAL')",
                        )
                        database.execSQL("INSERT INTO weight_entries VALUES ('w1', 78.0, 1000, 1000)")
                    }

                    override fun onUpgrade(database: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        error("Fixture must start at v2")
                })
                .build(),
        )

        try {
            val db = helper.writableDatabase
            ReclaimDatabase.MIGRATION_2_3.migrate(db)

            db.query("SELECT name, currentWeightKg FROM profile_configuration WHERE profileId = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Alex", c.getString(0))
                assertEquals(78.0, c.getDouble(1), 0.001)
            }
            db.query("SELECT COUNT(*) FROM weight_entries").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = 'index_xp_events_eventKey'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM goals").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun completingAndUndoingTaskRevertsGoalGpAndMetricWithoutRemovingXpOrDuplicating() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(context, ReclaimDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = RoomReclaimRepository(db)
            val today = 20_600L
            repo.ensureInitialized(today)

            val xpBefore = repo.observeXpEvents().first().sumOf { it.points }
            val goalBefore = repo.observeGoals().first().first { it.id == "goal_life_1" }

            // Complete task
            assertTrue(repo.completeTask("task_life_1", today))
            val xpAfterComplete = repo.observeXpEvents().first().sumOf { it.points }
            val goalAfterComplete = repo.observeGoals().first().first { it.id == "goal_life_1" }
            assertEquals(xpBefore + 25, xpAfterComplete)
            assertEquals(goalBefore.gp + 25, goalAfterComplete.gp)
            assertEquals(goalBefore.currentValue + 1.0, goalAfterComplete.currentValue, 0.001)

            // Duplicate complete ignored
            assertFalse(repo.completeTask("task_life_1", today))
            assertEquals(xpAfterComplete, repo.observeXpEvents().first().sumOf { it.points })

            // Undo reverts Goal GP & metric, NEVER removes earned XP
            assertTrue(repo.undoTask("task_life_1"))
            val goalAfterUndo = repo.observeGoals().first().first { it.id == "goal_life_1" }
            assertEquals(goalBefore.gp, goalAfterUndo.gp)
            assertEquals(goalBefore.currentValue, goalAfterUndo.currentValue, 0.001)
            assertEquals(xpAfterComplete, repo.observeXpEvents().first().sumOf { it.points })

            // Re-complete same day updates Goal back WITHOUT duplicating XP
            assertFalse(repo.completeTask("task_life_1", today))
            val goalAfterRecomplete = repo.observeGoals().first().first { it.id == "goal_life_1" }
            assertEquals(goalBefore.gp + 25, goalAfterRecomplete.gp)
            assertEquals(xpAfterComplete, repo.observeXpEvents().first().sumOf { it.points })

            // Comeback adds +10 XP without losing anything
            repo.simulateAbsence(3L, today)
            repo.resolveComeback("Low energy", "task_health_1", today)
            assertEquals(xpAfterComplete + 10, repo.observeXpEvents().first().sumOf { it.points })
            assertTrue(repo.observeMeta().first()!!.zeroDayActive)

            // Export JSON is non-empty valid JSON including mirrorEntries & meta
            val json = repo.exportAsJson()
            assertTrue(json.contains("\"schemaVersion\": 3"))
            assertTrue(json.contains("goal_life_1"))
            assertTrue(json.contains("mirrorEntries"))
            assertTrue(json.contains("weightEntries"))

            // Bidirectional weight sync: Health goal <-> Weight tracker
            repo.logGoalMetric("goal_health_1", 75.4, today)
            assertEquals(75.4, db.weightDao().loadLatest()!!.weightKg, 0.001)
            repo.syncHealthWeightFromTracker(74.8)
            assertEquals(74.8, repo.observeGoals().first().first { it.id == "goal_health_1" }.currentValue, 0.001)

            // Pause & Delete Goal preserves XP
            val xpBeforeDelete = repo.observeXpEvents().first().sumOf { it.points }
            repo.togglePauseGoal("goal_rel_1")
            assertEquals("PAUSED", repo.observeGoals().first().first { it.id == "goal_rel_1" }.status.name)
            repo.deleteGoal("goal_rel_1")
            assertTrue(repo.observeGoals().first().none { it.id == "goal_rel_1" })
            assertEquals(xpBeforeDelete, repo.observeXpEvents().first().sumOf { it.points })
        } finally {
            db.close()
        }
    }
}
