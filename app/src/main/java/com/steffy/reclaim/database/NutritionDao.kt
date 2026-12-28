package com.steffy.reclaim.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NutritionDao {
    @Query("SELECT * FROM food_items ORDER BY isCustom DESC, name ASC")
    fun observeFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items ORDER BY isCustom DESC, name ASC")
    suspend fun loadFoods(): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE id = :id LIMIT 1")
    suspend fun loadFood(id: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFoods(foods: List<FoodItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodItemEntity)

    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY mealSlot ASC, createdAt ASC")
    fun observeEntriesForDay(epochDay: Long): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE epochDay = :epochDay ORDER BY mealSlot ASC, createdAt ASC")
    suspend fun loadEntriesForDay(epochDay: Long): List<MealEntryEntity>

    @Query("SELECT * FROM meal_entries ORDER BY epochDay ASC, createdAt ASC")
    suspend fun loadAllEntries(): List<MealEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: MealEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<MealEntryEntity>)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("DELETE FROM meal_entries WHERE epochDay = :epochDay")
    suspend fun deleteEntriesForDay(epochDay: Long)

    @Query("DELETE FROM meal_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM food_items")
    suspend fun deleteAllFoods()
}
