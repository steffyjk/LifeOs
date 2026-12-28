package com.steffy.reclaim.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room v7: resilient 6/7 weekly consistency streaks. */
@Entity(tableName = "habit_streaks")
data class HabitStreakEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val onPlateDays: Int,
    val targetDays: Int,
    val achieved: Boolean,
    val updatedAt: Long,
)

/** Room v7: weekly analytics summary snapshots (7-day moving average + correlations). */
@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey val weekStartEpochDay: Long,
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

/** Room v7: persisted offline mentor coach chat history. */
@Entity(
    tableName = "coach_messages",
    indices = [Index(value = ["createdAt"])],
)
data class CoachMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val intent: String,
    val createdAt: Long,
)

/** Room v7: daily time-block planner rows (planner UI deferred per PDR-002, schema preserved). */
@Entity(
    tableName = "daily_plan_blocks",
    indices = [Index(value = ["epochDay"])],
)
data class DailyPlanBlockEntity(
    @PrimaryKey val id: String,
    val epochDay: Long,
    val title: String,
    val startMinutes: Int,
    val durationMin: Int,
    val category: String,
    val done: Boolean,
    val note: String,
    val createdAt: Long,
)
