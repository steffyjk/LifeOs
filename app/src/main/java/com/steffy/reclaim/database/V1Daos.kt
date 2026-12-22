package com.steffy.reclaim.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY createdEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY createdEpochDay ASC, id ASC")
    suspend fun loadAll(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun loadById(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Update
    suspend fun update(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY plannedEpochDay DESC, createdAt ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY plannedEpochDay DESC, createdAt ASC")
    suspend fun loadAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun loadById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)
}

@Dao
interface XpEventDao {
    @Query("SELECT * FROM xp_events ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<XpEventEntity>>

    @Query("SELECT * FROM xp_events ORDER BY createdAt DESC")
    suspend fun loadAll(): List<XpEventEntity>

    // Append-only: IGNORE on unique eventKey guarantees idempotent, non-removable XP.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOnce(event: XpEventEntity): Long
}

@Dao
interface MirrorDao {
    @Query("SELECT * FROM mirror_entries ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<MirrorEntryEntity>>

    @Query("SELECT * FROM mirror_entries WHERE epochDay = :epochDay LIMIT 1")
    fun observeForDay(epochDay: Long): Flow<MirrorEntryEntity?>

    @Query("SELECT * FROM mirror_entries ORDER BY epochDay DESC")
    suspend fun loadAll(): List<MirrorEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MirrorEntryEntity)
}

@Dao
interface AppMetaDao {
    @Query("SELECT * FROM app_meta WHERE id = 1 LIMIT 1")
    fun observe(): Flow<AppMetaEntity?>

    @Query("SELECT * FROM app_meta WHERE id = 1 LIMIT 1")
    suspend fun load(): AppMetaEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(meta: AppMetaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: AppMetaEntity)
}
