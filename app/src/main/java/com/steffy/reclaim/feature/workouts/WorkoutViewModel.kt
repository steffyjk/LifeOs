package com.steffy.reclaim.feature.workouts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.data.workout.WorkoutRepository
import com.steffy.reclaim.domain.CoachActivityLevel
import com.steffy.reclaim.domain.JointFilter
import com.steffy.reclaim.domain.WorkoutCategory
import com.steffy.reclaim.domain.WorkoutEngine
import com.steffy.reclaim.domain.WorkoutLog
import com.steffy.reclaim.domain.WorkoutTemplate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class WorkoutUiState(
    val templates: List<WorkoutTemplate> = emptyList(),
    val filtered: List<WorkoutTemplate> = emptyList(),
    val selectedCategory: WorkoutCategory? = null,
    val selectedTemplate: WorkoutTemplate? = null,
    val todayLogs: List<WorkoutLog> = emptyList(),
    val recentCompletedCountWeek: Int = 0,
    val progressionSuggestion: String = "",
    val isSessionActive: Boolean = false,
    val sessionStartedAt: Long = 0L,
    val swapped: Boolean = false,
    val isLoading: Boolean = true,
)

private data class WorkoutFilterState(
    val category: WorkoutCategory? = null,
    val selectedId: String? = null,
    val sessionStartedAt: Long = 0L,
    val swapped: Boolean = false,
)

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val jointFilterProvider: () -> JointFilter,
    private val activityLevelProvider: () -> CoachActivityLevel,
    private val todayEpochDayProvider: () -> Long,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val filterState = MutableStateFlow(WorkoutFilterState())
    private val todayLogsFlow = MutableStateFlow<List<WorkoutLog>>(emptyList())

    init {
        viewModelScope.launch {
            repository.ensureCatalogSeeded()
        }
        viewModelScope.launch {
            // Refresh today's logs when the day or logs change.
            val day = todayEpochDayProvider()
            repository.observeLogsForDay(day).collect { logs ->
                todayLogsFlow.value = logs
            }
        }
    }

    val uiState: StateFlow<WorkoutUiState> = combine(
        repository.observeTemplates(),
        filterState,
        todayLogsFlow,
    ) { templates, filter, logs ->
        val joint = jointFilterProvider()
        val level = activityLevelProvider()
        val filtered = WorkoutEngine.filterAndSort(templates, joint, level, filter.category)
        val selected = filter.selectedId?.let { id -> templates.firstOrNull { it.id == id } }
        val weekStart = todayEpochDayProvider() - 6L
        val completedWeek = repository.let {
            // Recent logs are loaded sync in the repository helper through the flow below.
            logs.count { it.completed && it.epochDay >= weekStart }
        }
        WorkoutUiState(
            templates = templates,
            filtered = filtered,
            selectedCategory = filter.category,
            selectedTemplate = selected,
            todayLogs = logs,
            recentCompletedCountWeek = completedWeek,
            progressionSuggestion = WorkoutEngine.progressionSuggestion(completedWeek, level),
            isSessionActive = filter.sessionStartedAt > 0L,
            sessionStartedAt = filter.sessionStartedAt,
            swapped = filter.swapped,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

    fun selectCategory(category: WorkoutCategory?) {
        filterState.update { it.copy(category = category) }
    }

    fun selectTemplate(template: WorkoutTemplate) {
        filterState.update { it.copy(selectedId = template.id, sessionStartedAt = 0L, swapped = false) }
    }

    fun startSession() {
        filterState.update { it.copy(sessionStartedAt = nowMillisProvider()) }
    }

    fun cancelSession() {
        filterState.update { it.copy(sessionStartedAt = 0L) }
    }

    fun swapExercise() {
        val state = uiState.value
        val current = state.selectedTemplate ?: return
        val alternative = WorkoutEngine.swapAlternative(
            current = current,
            templates = state.templates,
            jointFilter = jointFilterProvider(),
            activityLevel = activityLevelProvider(),
        ) ?: return
        filterState.update { it.copy(selectedId = alternative.id, swapped = true) }
    }

    fun completeSession(onWorkoutDone: () -> Unit) {
        val state = uiState.value
        val template = state.selectedTemplate ?: return
        val startedAt = state.sessionStartedAt.takeIf { it > 0L } ?: nowMillisProvider()
        val durationSec = ((nowMillisProvider() - startedAt) / 1000L).toInt().coerceAtLeast(60)
        viewModelScope.launch {
            repository.saveLog(
                WorkoutLog(
                    id = UUID.randomUUID().toString(),
                    templateId = template.id,
                    templateName = template.name,
                    epochDay = todayEpochDayProvider(),
                    startedAt = startedAt,
                    completedAt = nowMillisProvider(),
                    durationSec = durationSec,
                    exercisesDone = WorkoutEngine.segments(template).joinToString(" | "),
                    swapped = state.swapped,
                    notes = "",
                    completed = true,
                ),
            )
            onWorkoutDone()
            filterState.update { it.copy(sessionStartedAt = 0L) }
        }
    }

    fun addCustomTemplate(name: String, category: WorkoutCategory, durationMin: Int, focus: String) {
        viewModelScope.launch {
            val created = repository.addCustomTemplate(name, category, durationMin, focus)
            filterState.update { it.copy(selectedId = created.id) }
        }
    }
}

class WorkoutViewModelFactory(
    private val repository: WorkoutRepository,
    private val jointFilterProvider: () -> JointFilter,
    private val activityLevelProvider: () -> CoachActivityLevel,
    private val todayEpochDayProvider: () -> Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return WorkoutViewModel(
            repository = repository,
            jointFilterProvider = jointFilterProvider,
            activityLevelProvider = activityLevelProvider,
            todayEpochDayProvider = todayEpochDayProvider,
        ) as T
    }
}
