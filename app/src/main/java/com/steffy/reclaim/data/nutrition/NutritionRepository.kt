package com.steffy.reclaim.data.nutrition

import android.content.Context
import com.steffy.reclaim.database.FoodItemEntity
import com.steffy.reclaim.database.MealEntryEntity
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.domain.FoodItem
import com.steffy.reclaim.domain.MealEntry
import com.steffy.reclaim.domain.NutritionEstimatorEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

interface NutritionRepository {
    fun observeFoods(): Flow<List<FoodItem>>
    fun observeEntriesForDay(epochDay: Long): Flow<List<MealEntry>>

    suspend fun ensureCatalogSeeded()
    suspend fun addEntry(
        epochDay: Long,
        mealSlot: Int,
        food: FoodItem,
        servings: Double,
    ): Boolean
    suspend fun removeEntry(id: String)
    suspend fun addCustomFood(
        name: String,
        category: String,
        dietType: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
    ): FoodItem
    suspend fun repeatYesterday(previousEpochDay: Long, todayEpochDay: Long): Int
    suspend fun loadEntriesForDay(epochDay: Long): List<MealEntry>
}

class RoomNutritionRepository(
    private val database: ReclaimDatabase,
    private val context: Context? = null,
) : NutritionRepository {
    private val dao = database.nutritionDao()

    override fun observeFoods(): Flow<List<FoodItem>> =
        dao.observeFoods().map { list -> list.map { it.toDomain() } }

    override fun observeEntriesForDay(epochDay: Long): Flow<List<MealEntry>> =
        dao.observeEntriesForDay(epochDay).map { list -> list.map { it.toDomain() } }

    override suspend fun ensureCatalogSeeded() {
        if (dao.loadFoods().isNotEmpty()) return
        dao.insertFoods(loadCatalogFromAssets())
    }

    override suspend fun addEntry(
        epochDay: Long,
        mealSlot: Int,
        food: FoodItem,
        servings: Double,
    ): Boolean {
        val s = servings.coerceIn(0.25, 10.0)
        val totals = NutritionEstimatorEngine.scale(food, s)
        val entity = MealEntryEntity(
            id = UUID.randomUUID().toString(),
            epochDay = epochDay,
            mealSlot = mealSlot.coerceIn(1, 3),
            foodItemId = food.id,
            foodName = food.name,
            servingLabel = food.servingLabel,
            servings = s,
            calories = totals.calories,
            proteinG = totals.proteinG,
            carbsG = totals.carbsG,
            fatG = totals.fatG,
            createdAt = System.currentTimeMillis(),
        )
        dao.upsertEntry(entity)
        return true
    }

    override suspend fun removeEntry(id: String) {
        dao.deleteEntry(id)
    }

    override suspend fun addCustomFood(
        name: String,
        category: String,
        dietType: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
    ): FoodItem {
        val entity = FoodItemEntity(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim().take(80).ifEmpty { "Custom food" },
            category = category.trim().take(40).ifEmpty { "Custom" },
            dietType = dietType.ifEmpty { "ALL" },
            servingLabel = servingLabel.trim().take(40).ifEmpty { "1 serving" },
            servingGrams = 100.0,
            calories = calories.coerceIn(0, 5000),
            proteinG = proteinG.coerceIn(0.0, 300.0),
            carbsG = carbsG.coerceIn(0.0, 500.0),
            fatG = fatG.coerceIn(0.0, 300.0),
            isCustom = true,
            createdAt = System.currentTimeMillis(),
        )
        dao.upsertFood(entity)
        return entity.toDomain()
    }

    override suspend fun repeatYesterday(previousEpochDay: Long, todayEpochDay: Long): Int {
        val existingToday = dao.loadEntriesForDay(todayEpochDay)
        if (existingToday.isNotEmpty()) return 0
        val previous = dao.loadEntriesForDay(previousEpochDay)
        if (previous.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val cloned = NutritionEstimatorEngine.cloneEntriesForDay(
            entries = previous.map { it.toDomain() },
            newEpochDay = todayEpochDay,
            idFactory = { "repeat_${UUID.randomUUID()}" },
            nowMillis = now,
        ).map { entry ->
            MealEntryEntity(
                id = entry.id,
                epochDay = entry.epochDay,
                mealSlot = entry.mealSlot,
                foodItemId = entry.foodItemId,
                foodName = entry.foodName,
                servingLabel = entry.servingLabel,
                servings = entry.servings,
                calories = entry.calories,
                proteinG = entry.proteinG,
                carbsG = entry.carbsG,
                fatG = entry.fatG,
                createdAt = entry.createdAt,
            )
        }
        dao.upsertEntries(cloned)
        return cloned.size
    }

    override suspend fun loadEntriesForDay(epochDay: Long): List<MealEntry> =
        dao.loadEntriesForDay(epochDay).map { it.toDomain() }

    private fun loadCatalogFromAssets(): List<FoodItemEntity> {
        val assetManager = context?.assets ?: return emptyList()
        val raw = runCatching {
            assetManager.open("catalogs/foods_v1.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val items = runCatching { JSONObject(raw).getJSONArray("items") }.getOrNull() ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            val obj = items.optJSONObject(index) ?: return@mapNotNull null
            FoodItemEntity(
                id = obj.optString("id"),
                name = obj.optString("name"),
                category = obj.optString("category"),
                dietType = obj.optString("dietType", "ALL"),
                servingLabel = obj.optString("servingLabel"),
                servingGrams = obj.optDouble("servingGrams", 100.0),
                calories = obj.optInt("calories", 0),
                proteinG = obj.optDouble("proteinG", 0.0),
                carbsG = obj.optDouble("carbsG", 0.0),
                fatG = obj.optDouble("fatG", 0.0),
                isCustom = false,
                createdAt = 0L,
            )
        }
    }
}

private fun FoodItemEntity.toDomain() = FoodItem(
    id = id,
    name = name,
    category = category,
    dietType = dietType,
    servingLabel = servingLabel,
    servingGrams = servingGrams,
    calories = calories,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    isCustom = isCustom,
)

private fun MealEntryEntity.toDomain() = MealEntry(
    id = id,
    epochDay = epochDay,
    mealSlot = mealSlot,
    foodItemId = foodItemId,
    foodName = foodName,
    servingLabel = servingLabel,
    servings = servings,
    calories = calories,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    createdAt = createdAt,
)
