package com.steffy.reclaim.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthCoachDao {
    @Query("SELECT * FROM health_coach_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<HealthCoachProfileEntity?>

    @Query("SELECT * FROM health_coach_profile WHERE id = 1 LIMIT 1")
    suspend fun loadProfile(): HealthCoachProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: HealthCoachProfileEntity)

    @Query("SELECT * FROM daily_health_logs WHERE epochDay = :epochDay LIMIT 1")
    fun observeLogForDay(epochDay: Long): Flow<DailyHealthLogEntity?>

    @Query("SELECT * FROM daily_health_logs WHERE epochDay = :epochDay LIMIT 1")
    suspend fun loadLogForDay(epochDay: Long): DailyHealthLogEntity?

    @Query("SELECT * FROM daily_health_logs WHERE epochDay >= :fromEpochDay ORDER BY epochDay ASC")
    fun observeLogsFrom(fromEpochDay: Long): Flow<List<DailyHealthLogEntity>>

    @Query("SELECT * FROM daily_health_logs ORDER BY epochDay DESC")
    suspend fun loadAllLogs(): List<DailyHealthLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: DailyHealthLogEntity)

    @Query("DELETE FROM daily_health_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM health_coach_profile")
    suspend fun deleteProfile()
}
