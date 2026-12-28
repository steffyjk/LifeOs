package com.steffy.reclaim.feature.nutrition

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.data.nutrition.NutritionRepository
import com.steffy.reclaim.domain.FoodItem
import com.steffy.reclaim.domain.MealEntry
import com.steffy.reclaim.domain.MacroTotals
import com.steffy.reclaim.domain.NutritionEstimatorEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class NutritionUiState(
    val epochDay: Long = 0L,
    val foods: List<FoodItem> = emptyList(),
    val entries: List<MealEntry> = emptyList(),
    val totals: MacroTotals = MacroTotals(),
    val slotSummaries: List<com.steffy.reclaim.domain.MealSlotSummary> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<FoodItem> = emptyList(),
    val selectedMealSlot: Int = 1,
    val isLoading: Boolean = true,
    val message: String? = null,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NutritionViewModel(
    private val repository: NutritionRepository,
    private val dietPreferenceNameProvider: () -> String?,
) : ViewModel() {
    private val dayFlow = MutableStateFlow(0L)
    private val queryFlow = MutableStateFlow("")
    private val slotFlow = MutableStateFlow(1)
    private val messageFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch { repository.ensureCatalogSeeded() }
    }

    val uiState: StateFlow<NutritionUiState> = combine(
        dayFlow,
        repository.observeFoods(),
        dayFlow.flatMapLatest { day -> repository.observeEntriesForDay(day) },
        queryFlow,
        slotFlow,
        messageFlow,
    ) { values ->
        val day = values[0] as Long
        @Suppress("UNCHECKED_CAST")
        val foods = values[1] as List<FoodItem>
        @Suppress("UNCHECKED_CAST")
        val entries = values[2] as List<MealEntry>
        val query = values[3] as String
        val slot = values[4] as Int
        val message = values[5] as String?
        val dietFilter = dietPreferenceNameProvider()
        val results = NutritionEstimatorEngine.search(foods, query, dietFilter)
        val labels = listOf("Meal 1", "Meal 2", "Meal 3")
        NutritionUiState(
            epochDay = day,
            foods = foods,
            entries = entries,
            totals = NutritionEstimatorEngine.dayTotals(entries),
            slotSummaries = NutritionEstimatorEngine.summarizeSlots(entries, labels),
            searchQuery = query,
            searchResults = results,
            selectedMealSlot = slot,
            isLoading = false,
            message = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState())

    fun setDay(epochDay: Long) {
        dayFlow.value = epochDay
    }

    fun setSearchQuery(query: String) {
        queryFlow.value = query
    }

    fun selectMealSlot(slot: Int) {
        slotFlow.value = slot.coerceIn(1, 3)
    }

    fun addFood(food: FoodItem, servings: Double = 1.0) {
        val day = dayFlow.value
        if (day <= 0L) return
        viewModelScope.launch {
            repository.addEntry(day, slotFlow.value, food, servings)
            messageFlow.value = "${food.name} added."
        }
    }

    fun removeEntry(id: String) {
        viewModelScope.launch { repository.removeEntry(id) }
    }

    fun repeatYesterday() {
        val day = dayFlow.value
        if (day <= 0L) return
        viewModelScope.launch {
            val copied = repository.repeatYesterday(day - 1L, day)
            messageFlow.value = if (copied > 0) "Copied $copied item(s) from yesterday." else "No previous day entries to repeat."
        }
    }

    fun addCustomFood(
        name: String,
        category: String,
        dietType: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
    ) {
        viewModelScope.launch {
            repository.addCustomFood(name, category, dietType, servingLabel, calories, proteinG, carbsG, fatG)
            messageFlow.value = "Custom food saved."
        }
    }

    fun clearMessage() {
        messageFlow.value = null
    }
}

class NutritionViewModelFactory(
    private val repository: NutritionRepository,
    private val dietPreferenceNameProvider: () -> String?,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NutritionViewModel(repository, dietPreferenceNameProvider) as T
    }
}
