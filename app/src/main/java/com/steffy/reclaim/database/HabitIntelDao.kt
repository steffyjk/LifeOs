package com.steffy.reclaim.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitIntelDao {
    @Query("SELECT * FROM habit_streaks ORDER BY weekStartEpochDay DESC")
    fun observeStreaks(): Flow<List<HabitStreakEntity>>

    @Query("SELECT * FROM habit_streaks ORDER BY weekStartEpochDay DESC")
    suspend fun loadStreaks(): List<HabitStreakEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreak(streak: HabitStreakEntity)

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartEpochDay DESC")
    fun observeReviews(): Flow<List<WeeklyReviewEntity>>

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartEpochDay DESC")
    suspend fun loadReviews(): List<WeeklyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(review: WeeklyReviewEntity)

    @Query("DELETE FROM habit_streaks")
    suspend fun deleteAllStreaks()

    @Query("DELETE FROM weekly_reviews")
    suspend fun deleteAllReviews()
}

@Dao
interface CoachMessageDao {
    @Query("SELECT * FROM coach_messages ORDER BY createdAt ASC")
    fun observeMessages(): Flow<List<CoachMessageEntity>>

    @Query("SELECT * FROM coach_messages ORDER BY createdAt ASC")
    suspend fun loadMessages(): List<CoachMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: CoachMessageEntity)

    @Query("DELETE FROM coach_messages")
    suspend fun clearMessages()

    @Query("DELETE FROM coach_messages WHERE createdAt < :cutoffMillis")
    suspend fun deleteMessagesBefore(cutoffMillis: Long)
}

@Dao
interface PlannerDao {
    @Query("SELECT * FROM daily_plan_blocks WHERE epochDay = :epochDay ORDER BY startMinutes ASC")
    fun observeBlocksForDay(epochDay: Long): Flow<List<DailyPlanBlockEntity>>

    @Query("SELECT * FROM daily_plan_blocks ORDER BY epochDay DESC, startMinutes ASC")
    suspend fun loadAllBlocks(): List<DailyPlanBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlock(block: DailyPlanBlockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlocks(blocks: List<DailyPlanBlockEntity>)

    @Query("DELETE FROM daily_plan_blocks WHERE id = :id")
    suspend fun deleteBlock(id: String)

    @Query("DELETE FROM daily_plan_blocks")
    suspend fun deleteAllBlocks()
}
