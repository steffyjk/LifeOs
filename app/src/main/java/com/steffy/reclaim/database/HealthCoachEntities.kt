package com.steffy.reclaim.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_coach_profile")
data class HealthCoachProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val onboardingCompleted: Boolean,
    val name: String,
    val sex: String,
    val age: Int,
    val heightCm: Double,
    val startingWeightKg: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val durationMonths: Int,
    val journeyStartEpochDay: Long,
    val dietType: String,
    val mealPattern: String,
    val foodEnvironment: String,
    val activityLevel: String,
    val jointFilter: String,
    val wakeTime: String,
    val sleepTime: String,
    @ColumnInfo(defaultValue = "420")
    val wakeMinutes: Int = 7 * 60,
    @ColumnInfo(defaultValue = "1380")
    val sleepMinutes: Int = 23 * 60,
    val cutoutsCsv: String,
    val coachStyle: String,
    val dailyCalories: Int,
    val dailyProteinG: Int,
    val dailyWaterMl: Int,
    val dailyStepsTarget: Int,
    val dailySleepHours: Double,
    val weeklyOnPlateDays: Int,
    val paceKgPerWeek: Double,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "daily_health_logs")
data class DailyHealthLogEntity(
    @PrimaryKey val epochDay: Long,
    val stepsCount: Int,
    val waterMl: Int,
    val breakfastDone: Boolean,
    val lunchDone: Boolean,
    val dinnerDone: Boolean,
    val mealNotes: String,
    val sleepHours: Double,
    val workoutDone: Boolean,
    val sugarFree: Boolean,
    val noJunk: Boolean,
    val noLateEating: Boolean,
    val submittedAt: Long?,
    val moodScore: Int,
    val nightNote: String,
    @ColumnInfo(defaultValue = "0")
    val highProteinDone: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val isLocked: Boolean = false,
)
