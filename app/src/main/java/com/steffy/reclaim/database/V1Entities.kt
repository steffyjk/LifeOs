package com.steffy.reclaim.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val pillar: String,
    val templateId: String,
    val title: String,
    val why: String,
    val unit: String,
    val startValue: Double,
    val currentValue: Double,
    val targetValue: Double,
    val gp: Int,
    val targetGp: Int,
    val targetEpochDay: Long,
    val createdEpochDay: Long,
    val status: String,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["goalId"]), Index(value = ["plannedEpochDay"])],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val title: String,
    val why: String,
    val gpReward: Int,
    val metricDelta: Double,
    val durationMin: Int,
    val energy: String,
    val status: String,
    val plannedEpochDay: Long,
    val lastCompletedEpochDay: Long?,
    val createdAt: Long,
)

@Entity(
    tableName = "xp_events",
    indices = [Index(value = ["eventKey"], unique = true), Index(value = ["epochDay"])],
)
data class XpEventEntity(
    @PrimaryKey val id: String,
    val eventKey: String,
    val sourceType: String,
    val sourceId: String,
    val points: Int,
    val label: String,
    val epochDay: Long,
    val createdAt: Long,
)

@Entity(tableName = "mirror_entries")
data class MirrorEntryEntity(
    @PrimaryKey val epochDay: Long,
    val answer: String,
    val note: String,
    val updatedAt: Long,
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val id: Int,
    val lastActiveEpochDay: Long,
    val dailyCapacityMin: Int,
    val bufferPercent: Int,
    val mentorTone: String,
    val themeMode: String,
    val zeroDayActive: Boolean,
    val comebackAnchorTaskId: String?,
    val daysShownUp: Int,
    val seeded: Boolean,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
