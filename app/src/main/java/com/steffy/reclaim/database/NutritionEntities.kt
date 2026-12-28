package com.steffy.reclaim.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room v6: bundled Indian/global household food catalog + user custom foods. */
@Entity(
    tableName = "food_items",
    indices = [Index(value = ["name"]), Index(value = ["dietType"])],
)
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val dietType: String,
    val servingLabel: String,
    val servingGrams: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isCustom: Boolean,
    val createdAt: Long,
)

/** Room v6: logged meal entries per day and meal slot. */
@Entity(
    tableName = "meal_entries",
    indices = [Index(value = ["epochDay", "mealSlot"])],
)
data class MealEntryEntity(
    @PrimaryKey val id: String,
    val epochDay: Long,
    val mealSlot: Int,
    val foodItemId: String?,
    val foodName: String,
    val servingLabel: String,
    val servings: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val createdAt: Long,
)
