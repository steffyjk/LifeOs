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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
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

class ReclaimViewModel(
    private val repository: ReclaimRepository,
) : ViewModel() {
    private val todayEpochDay: Long = ProfileDates.todayEpochDay()
    private val selectedEnergy = MutableStateFlow<EnergyLevel?>(null)
    private val _feedback = MutableSharedFlow<ReclaimFeedback>(extraBufferCapacity = 4)
    val feedback: SharedFlow<ReclaimFeedback> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized(todayEpochDay)
        }
    }

    val uiState: StateFlow<ReclaimUiState> = combine(
        repository.observeGoals(),
        repository.observeTasks(),
        repository.observeXpEvents(),
        repository.observeMirrorForDay(todayEpochDay),
        combine(repository.observeMeta(), selectedEnergy) { meta, energy -> meta to energy },
    ) { goals, tasks, xpEvents, mirror, (metaOrNull, energy) ->
        val meta = metaOrNull ?: AppMeta(lastActiveEpochDay = todayEpochDay)
        val insights = InsightsEngine.compute(
            goals = goals,
            tasks = tasks,
            xpEvents = xpEvents,
            meta = meta,
            todayEpochDay = todayEpochDay,
            energyFilter = energy,
        )
        ReclaimUiState(
            todayEpochDay = todayEpochDay,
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
        initialValue = ReclaimUiState(todayEpochDay = todayEpochDay),
    )

    fun selectEnergy(energy: EnergyLevel?) {
        selectedEnergy.value = energy
    }

    fun completeTask(task: ReclaimTask) {
        viewModelScope.launch {
            val awarded = repository.completeTask(task.id, todayEpochDay)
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
        viewModelScope.launch {
            repository.moveTaskToTomorrow(taskId, todayEpochDay)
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
        viewModelScope.launch {
            repository.addTask(goalId, title, why, gpReward, metricDelta, durationMin, energy, todayEpochDay)
            _feedback.tryEmit(ReclaimFeedback(message = "Task linked to goal (+$gpReward GP)."))
        }
    }

    fun applyPlan(plan: GeneratedPlan, addTasksToToday: Boolean) {
        viewModelScope.launch {
            repository.applyPlan(plan, addTasksToToday, todayEpochDay)
            _feedback.tryEmit(ReclaimFeedback(message = "Plan launched! +15 XP"))
        }
    }

    fun logGoalMetric(goalId: String, newValue: Double) {
        viewModelScope.launch {
            val awarded = repository.logGoalMetric(goalId, newValue, todayEpochDay)
            val msg = if (awarded) "Metric saved (+10 GP & XP)" else "Metric updated (daily XP already logged)"
            _feedback.tryEmit(ReclaimFeedback(message = msg))
        }
    }

    fun saveMirror(answer: MirrorAnswer, note: String) {
        viewModelScope.launch {
            val awarded = repository.saveMirror(todayEpochDay, answer, note)
            _feedback.tryEmit(
                ReclaimFeedback(if (awarded) "Mirror saved (+15 XP)" else "Mirror reflection updated"),
            )
        }
    }

    fun resolveComeback(reason: String, anchorTaskId: String?) {
        viewModelScope.launch {
            repository.resolveComeback(reason, anchorTaskId, todayEpochDay)
            _feedback.tryEmit(ReclaimFeedback("Welcome back — start with 1 gentle step (+10 XP)."))
        }
    }

    fun simulateAbsence() {
        viewModelScope.launch {
            repository.simulateAbsence(daysAway = 3L, todayEpochDay = todayEpochDay)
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
