package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Immutable
data class FoodItem(
    val id: String,
    val name: String,
    val category: String,
    val dietType: String,
    val servingLabel: String,
    val servingGrams: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isCustom: Boolean = false,
)

@Immutable
data class MealEntry(
    val id: String,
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

@Immutable
data class MacroTotals(
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
)

enum class CalorieStatus {
    /** Below the safe calorie floor — shown calmly, never as a red shame badge. */
    BELOW_FLOOR,
    UNDER_TARGET,
    ON_TARGET,
    OVER_TARGET,
}

@Immutable
data class FoodSwap(
    val from: String,
    val to: String,
    val reason: String,
)

@Immutable
data class MealSlotSummary(
    val slot: Int,
    val label: String,
    val totals: MacroTotals,
    val entries: List<MealEntry>,
)

object NutritionEstimatorEngine {
    const val CALORIE_FLOOR_MALE = 1500
    const val CALORIE_FLOOR_FEMALE = 1200
    const val CALORIE_FLOOR_MALE_KCAL = 1500
    const val CALORIE_FLOOR_FEMALE_KCAL = 1200

    fun floorFor(sex: BiologicalSex): Int =
        if (sex == BiologicalSex.MALE) CALORIE_FLOOR_MALE_KCAL else CALORIE_FLOOR_FEMALE_KCAL

    fun scale(food: FoodItem, servings: Double): MacroTotals {
        val s = servings.coerceIn(0.25, 10.0)
        return MacroTotals(
            calories = (food.calories * s).roundToInt(),
            proteinG = round1(food.proteinG * s),
            carbsG = round1(food.carbsG * s),
            fatG = round1(food.fatG * s),
        )
    }

    fun entryTotals(entry: MealEntry): MacroTotals = MacroTotals(
        calories = entry.calories,
        proteinG = entry.proteinG,
        carbsG = entry.carbsG,
        fatG = entry.fatG,
    )

    fun dayTotals(entries: List<MealEntry>): MacroTotals {
        var cal = 0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0
        entries.forEach {
            cal += it.calories
            protein += it.proteinG
            carbs += it.carbsG
            fat += it.fatG
        }
        return MacroTotals(cal, round1(protein), round1(carbs), round1(fat))
    }

    fun slotTotals(entries: List<MealEntry>): Map<Int, MacroTotals> =
        entries.groupBy { it.mealSlot }.mapValues { (_, list) -> dayTotals(list) }

    fun summarizeSlots(entries: List<MealEntry>, slotLabels: List<String>): List<MealSlotSummary> {
        val grouped = entries.groupBy { it.mealSlot }
        return slotLabels.mapIndexed { idx, label ->
            val slot = idx + 1
            val slotEntries = grouped[slot].orEmpty()
            MealSlotSummary(slot, label, dayTotals(slotEntries), slotEntries)
        }
    }

    fun progressFraction(actual: Double, target: Double): Float {
        if (target <= 0.0) return 0f
        return (actual / target).coerceIn(0.0, 1.0).toFloat()
    }

    fun calorieStatus(calories: Int, targetCalories: Int, sex: BiologicalSex): CalorieStatus {
        val floor = floorFor(sex)
        return when {
            calories == 0 -> CalorieStatus.UNDER_TARGET
            calories < floor -> CalorieStatus.BELOW_FLOOR
            calories < (targetCalories * 0.9).roundToInt() -> CalorieStatus.UNDER_TARGET
            calories <= (targetCalories * 1.1).roundToInt() -> CalorieStatus.ON_TARGET
            else -> CalorieStatus.OVER_TARGET
        }
    }

    /**
     * Gentle supportive copy — never shames a user below the calorie floor, and never suggests
     * eating less to "make up" for a missed day (PDR-001 / PDR-004).
     */
    fun calmCalorieMessage(status: CalorieStatus, calories: Int, sex: BiologicalSex): String {
        val floor = floorFor(sex)
        return when (status) {
            CalorieStatus.BELOW_FLOOR ->
                "You are at $calories kcal today. A gentle reminder: stay above your $floor kcal floor " +
                    "with a nourishing meal or snack if you are hungry — never restrict to compensate."
            CalorieStatus.UNDER_TARGET ->
                "Room for a balanced meal or protein snack if you are hungry."
            CalorieStatus.ON_TARGET ->
                "You are close to today's gentle target — nicely balanced."
            CalorieStatus.OVER_TARGET ->
                "A little above target is okay. One day never defines your progress — return to your normal rhythm tomorrow."
        }
    }

    fun search(foods: List<FoodItem>, query: String, dietType: String? = null): List<FoodItem> {
        val q = query.trim().lowercase()
        return foods
            .filter { dietType == null || it.dietType.equals(dietType, ignoreCase = true) || it.dietType == "ALL" }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            .sortedWith(compareBy<FoodItem> { it.isCustom }.thenBy { it.name })
            .take(80)
    }

    fun dietFilterFor(preference: DietPreference): String? = when (preference) {
        DietPreference.PURE_VEG -> "PURE_VEG"
        DietPreference.EGGETARIAN -> "EGGETARIAN"
        DietPreference.NON_VEG -> null
        DietPreference.VEGAN -> "VEGAN"
    }

    fun highProteinSwaps(
        dietType: DietPreference,
        environment: FoodEnvironment,
        preference: String? = null,
    ): List<FoodSwap> {
        val veg = dietType == DietPreference.PURE_VEG || dietType == DietPreference.VEGAN
        return listOf(
            FoodSwap(
                from = "White rice",
                to = if (veg) "Dal + soya chunks" else "Dal + eggs or chicken",
                reason = "Adds protein and slows digestion.",
            ),
            FoodSwap(
                from = if (preference == "OUTSIDE") "Fried snack" else "Sugary biscuit",
                to = if (environment == FoodEnvironment.OUTSIDE_TIFFIN) "Roasted chana / curd cup" else "Curd + roasted chana",
                reason = "Higher protein, steadier energy.",
            ),
            FoodSwap(
                from = "Sweetened tea / soda",
                to = "Water or unsweetened tea",
                reason = "Cuts added sugar without cutting meals.",
            ),
        )
    }

    /** Duplicate yesterday's entries into a new day/slot with fresh ids and timestamps. */
    fun cloneEntriesForDay(
        entries: List<MealEntry>,
        newEpochDay: Long,
        idFactory: (MealEntry) -> String,
        nowMillis: Long,
    ): List<MealEntry> = entries.map { entry ->
        entry.copy(
            id = idFactory(entry),
            epochDay = newEpochDay,
            createdAt = nowMillis,
        )
    }
}

private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0
