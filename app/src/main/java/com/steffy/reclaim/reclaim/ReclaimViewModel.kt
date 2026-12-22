package com.steffy.reclaim.reclaim

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.data.reclaim.ReclaimRepository
import com.steffy.reclaim.domain.AppMeta
import com.steffy.reclaim.domain.EnergyLevel
import com.steffy.reclaim.domain.GeneratedPlan
import com.steffy.reclaim.domain.Goal
import com.steffy.reclaim.domain.InsightsEngine
import com.steffy.reclaim.domain.MentorTone
import com.steffy.reclaim.domain.MirrorAnswer
import com.steffy.reclaim.domain.MirrorEntry
import com.steffy.reclaim.domain.ReclaimInsights
import com.steffy.reclaim.domain.ReclaimTask
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.domain.XpEvent
import com.steffy.reclaim.profile.ProfileDates
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ReclaimFeedback(
    val message: String,
    val undoTaskId: String? = null,
)

@Immutable
data class ReclaimUiState(
    val todayEpochDay: Long = ProfileDates.todayEpochDay(),
    val goals: List<Goal> = emptyList(),
    val tasks: List<ReclaimTask> = emptyList(),
    val xpEvents: List<XpEvent> = emptyList(),
    val todayMirror: MirrorEntry? = null,
    val meta: AppMeta = AppMeta(lastActiveEpochDay = ProfileDates.todayEpochDay()),
    val selectedEnergy: EnergyLevel? = null,
    val insights: ReclaimInsights = InsightsEngine.compute(
        goals = emptyList(),
        tasks = emptyList(),
        xpEvents = emptyList(),
        meta = AppMeta(lastActiveEpochDay = ProfileDates.todayEpochDay()),
        todayEpochDay = ProfileDates.todayEpochDay(),
    ),
    val isLoading: Boolean = true,
) {
    val todayTasks: List<ReclaimTask>
        get() = tasks.filter { it.plannedEpochDay == todayEpochDay }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReclaimViewModel(
    private val repository: ReclaimRepository,
) : ViewModel() {
    private val todayEpochDayFlow = MutableStateFlow(ProfileDates.todayEpochDay())
    private val selectedEnergy = MutableStateFlow<EnergyLevel?>(null)
    private val _feedback = MutableSharedFlow<ReclaimFeedback>(extraBufferCapacity = 4)
    val feedback: SharedFlow<ReclaimFeedback> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized(todayEpochDayFlow.value)
        }
    }

    val uiState: StateFlow<ReclaimUiState> = combine(
        repository.observeGoals(),
        repository.observeTasks(),
        repository.observeXpEvents(),
        todayEpochDayFlow.flatMapLatest { day -> repository.observeMirrorForDay(day) },
        combine(repository.observeMeta(), selectedEnergy, todayEpochDayFlow) { meta, energy, day ->
            Triple(meta, energy, day)
        },
    ) { goals, tasks, xpEvents, mirror, (metaOrNull, energy, today) ->
        val meta = metaOrNull ?: AppMeta(lastActiveEpochDay = today)
        val insights = InsightsEngine.compute(
            goals = goals,
            tasks = tasks,
            xpEvents = xpEvents,
            meta = meta,
            todayEpochDay = today,
            energyFilter = energy,
        )
        ReclaimUiState(
            todayEpochDay = today,
            goals = goals,
            tasks = tasks,
            xpEvents = xpEvents,
            todayMirror = mirror,
            meta = meta,
            selectedEnergy = energy,
            insights = insights,
            isLoading = metaOrNull == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReclaimUiState(todayEpochDay = todayEpochDayFlow.value),
    )

    fun refreshToday(currentEpochDay: Long = ProfileDates.todayEpochDay()) {
        if (todayEpochDayFlow.value != currentEpochDay) {
            todayEpochDayFlow.value = currentEpochDay
            viewModelScope.launch {
                repository.ensureInitialized(currentEpochDay)
            }
        }
    }

    fun selectEnergy(energy: EnergyLevel?) {
        selectedEnergy.value = energy
    }

    fun completeTask(task: ReclaimTask) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            val awarded = repository.completeTask(task.id, today)
            val msg = if (awarded) {
                "Kept! +${task.gpReward} GP & XP"
            } else {
                "Completed! Goal updated (+${task.gpReward} GP)"
            }
            _feedback.tryEmit(ReclaimFeedback(message = msg, undoTaskId = task.id))
        }
    }

    fun undoTask(taskId: String) {
        viewModelScope.launch {
            if (repository.undoTask(taskId)) {
                _feedback.tryEmit(ReclaimFeedback(message = "Undone — Goal updated, earned XP kept safe."))
            }
        }
    }

    fun markMissed(taskId: String) {
        viewModelScope.launch {
            repository.markTaskMissed(taskId)
            _feedback.tryEmit(ReclaimFeedback(message = "Logged honestly. Zero XP lost."))
        }
    }

    fun shrinkTask(taskId: String) {
        viewModelScope.launch {
            repository.shrinkTask(taskId)
            _feedback.tryEmit(ReclaimFeedback(message = "Shrunk to a 10m starter step."))
        }
    }

    fun moveTaskToTomorrow(taskId: String) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            repository.moveTaskToTomorrow(taskId, today)
            _feedback.tryEmit(ReclaimFeedback(message = "Moved to tomorrow — no penalty."))
        }
    }

    fun addTask(
        goalId: String,
        title: String,
        why: String,
        gpReward: Int,
        metricDelta: Double,
        durationMin: Int,
        energy: EnergyLevel,
    ) {
        if (title.isBlank()) return
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            repository.addTask(goalId, title, why, gpReward, metricDelta, durationMin, energy, today)
            _feedback.tryEmit(ReclaimFeedback(message = "Task linked to goal (+$gpReward GP)."))
        }
    }

    fun applyPlan(plan: GeneratedPlan, addTasksToToday: Boolean) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            repository.applyPlan(plan, addTasksToToday, today)
            _feedback.tryEmit(ReclaimFeedback(message = "Plan launched! +15 XP"))
        }
    }

    fun logGoalMetric(goalId: String, newValue: Double) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            val awarded = repository.logGoalMetric(goalId, newValue, today)
            val msg = if (awarded) "Metric saved (+10 GP & XP)" else "Metric updated (daily XP already logged)"
            _feedback.tryEmit(ReclaimFeedback(message = msg))
        }
    }

    fun syncWeightFromTracker(weightKg: Double) {
        viewModelScope.launch {
            repository.syncHealthWeightFromTracker(weightKg)
        }
    }

    fun togglePauseGoal(goalId: String) {
        viewModelScope.launch {
            repository.togglePauseGoal(goalId)
            _feedback.tryEmit(ReclaimFeedback(message = "Goal status updated — history preserved."))
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            _feedback.tryEmit(ReclaimFeedback(message = "Goal removed — earned XP remains safe."))
        }
    }

    fun saveMirror(answer: MirrorAnswer, note: String) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            val awarded = repository.saveMirror(today, answer, note)
            _feedback.tryEmit(
                ReclaimFeedback(if (awarded) "Mirror saved (+15 XP)" else "Mirror reflection updated"),
            )
        }
    }

    fun resolveComeback(reason: String, anchorTaskId: String?) {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            repository.resolveComeback(reason, anchorTaskId, today)
            _feedback.tryEmit(ReclaimFeedback("Welcome back — start with 1 gentle step (+10 XP)."))
        }
    }

    fun simulateAbsence() {
        val today = todayEpochDayFlow.value
        viewModelScope.launch {
            repository.simulateAbsence(daysAway = 3L, todayEpochDay = today)
        }
    }

    fun setTone(tone: MentorTone) {
        viewModelScope.launch { repository.updatePreferences(tone = tone) }
    }

    fun setTheme(theme: ThemeMode) {
        viewModelScope.launch { repository.updatePreferences(theme = theme) }
    }

    fun setCapacity(minutes: Int, bufferPercent: Int) {
        viewModelScope.launch {
            repository.updatePreferences(dailyCapacityMin = minutes, bufferPercent = bufferPercent)
        }
    }

    fun setZeroDay(active: Boolean) {
        viewModelScope.launch { repository.updatePreferences(zeroDayActive = active) }
    }

    suspend fun exportJson(): String = repository.exportAsJson()
}

class ReclaimViewModelFactory(
    private val repository: ReclaimRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ReclaimViewModel::class.java))
        return ReclaimViewModel(repository) as T
    }
}
