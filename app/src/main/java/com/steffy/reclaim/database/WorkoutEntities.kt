package com.steffy.reclaim.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room v5: bundled + custom workout routine templates. */
@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val focus: String,
    val description: String,
    val durationMin: Int,
    val intensity: String,
    val jointSafe: Boolean,
    val caloriesApprox: Int,
    val isCustom: Boolean,
    val createdAt: Long,
)

/** Room v5: completed or in-progress workout sessions. */
@Entity(
    tableName = "workout_logs",
    indices = [Index(value = ["epochDay"])],
)
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val templateName: String,
    val epochDay: Long,
    val startedAt: Long,
    val completedAt: Long?,
    val durationSec: Int,
    val exercisesDone: String,
    val swapped: Boolean,
    val notes: String,
    val completed: Boolean,
)
