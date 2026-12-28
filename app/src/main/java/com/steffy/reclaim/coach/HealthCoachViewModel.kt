package com.steffy.reclaim.coach

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DailyHealthLog
import com.steffy.reclaim.domain.GeneratedHealthPlan
import com.steffy.reclaim.domain.HealthCoachEngine
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.domain.HealthOnboardingField
import com.steffy.reclaim.profile.ProfileDates
import com.steffy.reclaim.weight.WeightEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class CoachChatMessage(
    val id: String,
    val fromCoach: Boolean,
    val text: String,
)

enum class OnboardingStep {
    WELCOME,
    BODY_AND_GOAL,
    FOOD_AND_ROUTINE,
    TARGET_PREVIEW,
}

@Immutable
data class HealthCoachUiState(
    val isLoading: Boolean = true,
    val profile: HealthCoachProfile? = null,
    val plan: GeneratedHealthPlan? = null,
    val todayEpochDay: Long = ProfileDates.todayEpochDay(),
    val todayLog: DailyHealthLog = DailyHealthLog(epochDay = ProfileDates.todayEpochDay()),
    val weekLogs: List<DailyHealthLog> = emptyList(),
    val weightHistory: List<WeightEntry> = emptyList(),
    val isOnboardingOpen: Boolean = false,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val onboardingDraft: HealthOnboardingDraft = HealthOnboardingDraft(),
    val onboardingErrors: Map<HealthOnboardingField, String> = emptyMap(),
    val previewPlan: GeneratedHealthPlan? = null,
    val coachMessages: List<CoachChatMessage> = emptyList(),
)

private data class OnboardingLocalState(
    val isEditing: Boolean = false,
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val draft: HealthOnboardingDraft = HealthOnboardingDraft(),
    val errors: Map<HealthOnboardingField, String> = emptyMap(),
    val preview: GeneratedHealthPlan? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HealthCoachViewModel(
    private val repository: HealthCoachRepository,
) : ViewModel() {
    private val todayFlow = MutableStateFlow(ProfileDates.todayEpochDay())
    private val onboardingState = MutableStateFlow(OnboardingLocalState())
    private val chatMessages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    private val loadedInitial = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.observeProfile().collect { p ->
                if (!loadedInitial.value) {
                    loadedInitial.value = true
                    if (p != null && p.onboardingCompleted) {
                        chatMessages.value = listOf(
                            CoachChatMessage(
                                id = "welcome_coach",
                                fromCoach = true,
                                text = "Hey ${p.name}! Ready for today's plate (${p.dailyStepsTarget} steps · ${p.dailyWaterMl / 1000.0}L water). Tap a prompt below or ask me anything.",
                            ),
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<HealthCoachUiState> = combine(
        loadedInitial,
        repository.observeProfile(),
        todayFlow.flatMapLatest { day -> repository.observeTodayLog(day) },
        todayFlow.flatMapLatest { day -> repository.observeRecentLogs(day - 6L) },
        repository.observeWeightHistory(),
        onboardingState,
        chatMessages,
    ) { values ->
        val ready = values[0] as Boolean
        val profile = values[1] as HealthCoachProfile?
        val todayLog = values[2] as DailyHealthLog
        @Suppress("UNCHECKED_CAST")
        val weekLogs = values[3] as List<DailyHealthLog>
        @Suppress("UNCHECKED_CAST")
        val weights = values[4] as List<WeightEntry>
        val local = values[5] as OnboardingLocalState
        @Suppress("UNCHECKED_CAST")
        val msgs = values[6] as List<CoachChatMessage>

        val needsOnboarding = ready && (profile == null || !profile.onboardingCompleted)
        val generatedPlan = profile?.let { HealthCoachEngine.buildPlan(it.toOnboardingInput()) }
        HealthCoachUiState(
            isLoading = !ready,
            profile = profile,
            plan = generatedPlan,
            todayEpochDay = todayLog.epochDay,
            todayLog = todayLog,
            weekLogs = weekLogs,
            weightHistory = weights,
            isOnboardingOpen = needsOnboarding || local.isEditing,
            onboardingStep = local.step,
            onboardingDraft = local.draft,
            onboardingErrors = local.errors,
            previewPlan = local.preview,
            coachMessages = msgs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HealthCoachUiState(),
    )

    fun refreshToday(day: Long = ProfileDates.todayEpochDay()) {
        todayFlow.value = day
    }

    fun startOnboardingFromWelcome() {
        onboardingState.update { it.copy(step = OnboardingStep.BODY_AND_GOAL, errors = emptyMap()) }
    }

    fun updateDraft(draft: HealthOnboardingDraft) {
        onboardingState.update { it.copy(draft = draft, errors = emptyMap()) }
    }

    fun goToStep(step: OnboardingStep) {
        onboardingState.update { it.copy(step = step, errors = emptyMap()) }
    }

    fun proceedFromBodyStep() {
        val draft = onboardingState.value.draft
        val errors = HealthCoachEngine.validateBodyStep(draft)
        if (errors.isNotEmpty()) {
            onboardingState.update { it.copy(errors = errors) }
            return
        }
        onboardingState.update { it.copy(step = OnboardingStep.FOOD_AND_ROUTINE, errors = emptyMap()) }
    }

    fun generatePlanPreview() {
        val draft = onboardingState.value.draft
        val input = HealthCoachEngine.toValidInput(draft)
        if (input == null) {
            onboardingState.update {
                it.copy(
                    step = OnboardingStep.BODY_AND_GOAL,
                    errors = HealthCoachEngine.validateBodyStep(draft),
                )
            }
            return
        }
        val plan = HealthCoachEngine.buildPlan(input)
        onboardingState.update {
            it.copy(step = OnboardingStep.TARGET_PREVIEW, preview = plan, errors = emptyMap())
        }
    }

    fun lockPlanAndStart() {
        val plan = onboardingState.value.preview ?: run {
            val input = HealthCoachEngine.toValidInput(onboardingState.value.draft) ?: return
            HealthCoachEngine.buildPlan(input)
        }
        val day = todayFlow.value
        viewModelScope.launch {
            repository.saveGeneratedPlan(plan, day)
            onboardingState.value = OnboardingLocalState(isEditing = false)
            chatMessages.value = listOf(
                CoachChatMessage(
                    id = "plan_locked_${System.currentTimeMillis()}",
                    fromCoach = true,
                    text = "Plan locked, ${plan.input.name}! Daily plate: ${plan.dailyCalories} kcal · ${plan.dailyProteinG}g protein · ${plan.dailyStepsTarget} steps · ${plan.dailyWaterMl / 1000.0}L water.",
                ),
            )
        }
    }

    fun openEditProfile() {
        val profile = uiState.value.profile ?: return
        val draft = HealthOnboardingDraft(
            name = profile.name,
            sex = profile.sex,
            age = profile.age.toString(),
            heightCm = profile.heightCm.toInt().toString(),
            currentWeightKg = profile.currentWeightKg.toString(),
            targetWeightKg = profile.targetWeightKg.toString(),
            durationMonths = profile.durationMonths.toString(),
            dietType = profile.dietType,
            mealPattern = profile.mealPattern,
            foodEnvironment = profile.foodEnvironment,
            activityLevel = profile.activityLevel,
            jointFilter = profile.jointFilter,
            wakeTime = profile.wakeTime,
            sleepTime = profile.sleepTime,
            cutouts = profile.cutouts,
            coachStyle = profile.coachStyle,
        )
        onboardingState.value = OnboardingLocalState(
            isEditing = true,
            step = OnboardingStep.BODY_AND_GOAL,
            draft = draft,
        )
    }

    fun cancelEditProfile() {
        onboardingState.value = OnboardingLocalState(isEditing = false)
    }

    fun addWater(deltaMl: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.addWater(day, deltaMl) }
    }

    fun addSteps(deltaSteps: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.addSteps(day, deltaSteps) }
    }

    fun setSteps(steps: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.setSteps(day, steps) }
    }

    fun toggleMeal(slot: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleMeal(day, slot) }
    }

    fun saveMealNote(note: String) {
        val day = todayFlow.value
        viewModelScope.launch { repository.updateMealNotes(day, note) }
    }

    fun toggleWorkout() {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleWorkout(day) }
    }

    fun toggleCutout(rule: CutoutRule) {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleCutout(day, rule) }
    }

    fun logSleep(hours: Double) {
        val day = todayFlow.value
        viewModelScope.launch { repository.logSleep(day, hours) }
    }

    fun logWeightKg(weightKg: Double) {
        viewModelScope.launch { repository.logWeightKg(weightKg) }
    }

    fun updateWeightEntry(id: String, weightKg: Double) {
        viewModelScope.launch { repository.updateWeightEntry(id, weightKg) }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun submitNightCheckIn(moodScore: Int, note: String) {
        val day = todayFlow.value
        viewModelScope.launch { repository.submitNightCheckIn(day, moodScore, note) }
    }

    fun askCoach(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val state = uiState.value
        val profile = state.profile ?: return
        val reply = HealthCoachEngine.generateMentorReply(
            query = clean,
            profile = profile,
            todayLog = state.todayLog,
            weekLogs = state.weekLogs,
        )
        val ts = System.currentTimeMillis()
        chatMessages.update { prev ->
            prev + CoachChatMessage("u_$ts", fromCoach = false, text = clean) +
                CoachChatMessage("c_$ts", fromCoach = true, text = reply)
        }
    }
}

class HealthCoachViewModelFactory(
    private val repository: HealthCoachRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(HealthCoachViewModel::class.java))
        return HealthCoachViewModel(repository) as T
    }
}
