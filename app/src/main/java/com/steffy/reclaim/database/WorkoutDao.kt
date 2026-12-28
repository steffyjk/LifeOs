package com.steffy.reclaim.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_templates ORDER BY isCustom ASC, category ASC, name ASC")
    fun observeTemplates(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates ORDER BY isCustom ASC, category ASC, name ASC")
    suspend fun loadTemplates(): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM workout_templates WHERE id = :id LIMIT 1")
    suspend fun loadTemplate(id: String): WorkoutTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplates(templates: List<WorkoutTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: WorkoutTemplateEntity)

    @Query("SELECT * FROM workout_logs WHERE epochDay = :epochDay ORDER BY startedAt DESC")
    fun observeLogsForDay(epochDay: Long): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY startedAt DESC LIMIT :limit")
    suspend fun loadRecentLogs(limit: Int): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs ORDER BY startedAt DESC")
    suspend fun loadAllLogs(): List<WorkoutLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteLog(id: String)

    @Query("DELETE FROM workout_templates WHERE isCustom = 1")
    suspend fun deleteCustomTemplates()

    @Query("DELETE FROM workout_templates")
    suspend fun deleteAllTemplates()

    @Query("DELETE FROM workout_logs")
    suspend fun deleteAllLogs()
}
