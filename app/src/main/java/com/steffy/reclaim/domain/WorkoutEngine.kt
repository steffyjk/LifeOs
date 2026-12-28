package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class WorkoutCategory(val label: String) {
    WALKING("Walking"),
    MOBILITY("Mobility"),
    STRENGTH("Strength"),
    CARDIO("Cardio"),
    YOGA("Yoga"),
}

enum class WorkoutIntensity(val label: String) {
    GENTLE("Gentle"),
    MODERATE("Moderate"),
    ENERGETIC("Energetic"),
}

@Immutable
data class WorkoutTemplate(
    val id: String,
    val name: String,
    val category: WorkoutCategory,
    val focus: String,
    val description: String,
    val durationMin: Int,
    val intensity: WorkoutIntensity,
    val jointSafe: Boolean,
    val caloriesApprox: Int,
    val isCustom: Boolean = false,
)

@Immutable
data class WorkoutLog(
    val id: String,
    val templateId: String,
    val templateName: String,
    val epochDay: Long,
    val startedAt: Long,
    val completedAt: Long?,
    val durationSec: Int,
    val exercisesDone: String,
    val swapped: Boolean,
    val notes: String,
    val completed: Boolean,
)

@Immutable
data class WorkoutSessionProgress(
    val elapsedSeconds: Int,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val progressFraction: Float,
    val isFinished: Boolean,
) {
    val elapsedLabel: String get() = formatClock(elapsedSeconds)
    val remainingLabel: String get() = formatClock(remainingSeconds)
}

object WorkoutEngine {
    const val PAIN_STOP_GUIDANCE =
        "Stop immediately if you feel sharp pain, dizziness, chest discomfort or joint pain. " +
            "Choose a gentler option or rest — never push through pain."

    const val SAFETY_DISCLAIMER =
        "General wellness movement only — not medical or physiotherapy advice. " +
            "Check with a doctor before starting a new routine."

    fun sessionDurationSec(template: WorkoutTemplate): Int = template.durationMin.coerceAtLeast(1) * 60

    fun matches(template: WorkoutTemplate, jointFilter: JointFilter): Boolean =
        jointFilter != JointFilter.LOW_IMPACT || template.jointSafe

    fun filterAndSort(
        templates: List<WorkoutTemplate>,
        jointFilter: JointFilter,
        activityLevel: CoachActivityLevel,
        category: WorkoutCategory? = null,
    ): List<WorkoutTemplate> {
        val wantedIntensity = when (activityLevel) {
            CoachActivityLevel.SEDENTARY -> setOf(WorkoutIntensity.GENTLE, WorkoutIntensity.MODERATE)
            CoachActivityLevel.LIGHT -> setOf(WorkoutIntensity.GENTLE, WorkoutIntensity.MODERATE)
            CoachActivityLevel.MODERATE -> setOf(WorkoutIntensity.MODERATE, WorkoutIntensity.ENERGETIC)
        }
        return templates
            .filter { matches(it, jointFilter) }
            .filter { category == null || it.category == category }
            .sortedWith(
                compareByDescending<WorkoutTemplate> { it.intensity in wantedIntensity }
                    .thenBy { it.isCustom }
                    .thenBy { it.durationMin },
            )
    }

    fun suggestedForToday(
        templates: List<WorkoutTemplate>,
        jointFilter: JointFilter,
        activityLevel: CoachActivityLevel,
        completedToday: Boolean,
    ): WorkoutTemplate? {
        if (completedToday) return null
        return filterAndSort(templates, jointFilter, activityLevel).firstOrNull()
    }

    fun swapAlternative(
        current: WorkoutTemplate,
        templates: List<WorkoutTemplate>,
        jointFilter: JointFilter,
        activityLevel: CoachActivityLevel,
    ): WorkoutTemplate? {
        val pool = filterAndSort(templates, jointFilter, activityLevel, current.category)
            .filter { it.id != current.id }
        return pool.minByOrNull { kotlin.math.abs(it.durationMin - current.durationMin) }
            ?: templates.firstOrNull { it.id != current.id && matches(it, jointFilter) }
    }

    fun sessionProgress(template: WorkoutTemplate, elapsedSeconds: Int): WorkoutSessionProgress {
        val total = sessionDurationSec(template)
        val elapsed = elapsedSeconds.coerceIn(0, total)
        return WorkoutSessionProgress(
            elapsedSeconds = elapsed,
            totalSeconds = total,
            remainingSeconds = total - elapsed,
            progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
            isFinished = elapsed >= total,
        )
    }

    /** Friendly progression guidance based on how many sessions were completed this week. */
    fun progressionSuggestion(completedThisWeek: Int, activityLevel: CoachActivityLevel): String = when {
        completedThisWeek <= 0 -> "Start with one gentle session today. Consistency beats intensity."
        completedThisWeek == 1 -> "Great first step! Add one more short session this week."
        completedThisWeek == 2 -> "Two sessions done — keep the rhythm steady."
        completedThisWeek in 3..4 -> if (activityLevel == CoachActivityLevel.SEDENTARY) {
            "Strong week! Keep sessions at your current comfort level."
        } else {
            "Strong week! Add 5 minutes or one extra gentle session next week."
        }
        else -> "You are moving regularly this week. Prioritise rest and recovery too."
    }

    fun weeklySessionGoal(activityLevel: CoachActivityLevel): Int = when (activityLevel) {
        CoachActivityLevel.SEDENTARY -> 3
        CoachActivityLevel.LIGHT -> 4
        CoachActivityLevel.MODERATE -> 5
    }

    /** Simple breakdown shown during a session; ensures a clear structure for users. */
    fun segments(template: WorkoutTemplate): List<String> = when (template.category) {
        WorkoutCategory.WALKING -> listOf(
            "2 min easy warm-up",
            "${(template.durationMin - 4).coerceAtLeast(2)} min comfortable pace",
            "2 min slow cool-down",
        )
        WorkoutCategory.MOBILITY -> listOf(
            "Neck & shoulder circles — 1 min",
            "Hip & ankle mobility — ${(template.durationMin - 2).coerceAtLeast(2)} min",
            "Gentle cool-down stretch — 1 min",
        )
        WorkoutCategory.STRENGTH -> listOf(
            "Warm-up — 2 min",
            "Bodyweight circuit — ${(template.durationMin - 4).coerceAtLeast(3)} min (rest as needed)",
            "Cool-down stretch — 2 min",
        )
        WorkoutCategory.CARDIO -> listOf(
            "Warm-up — 2 min",
            "Steady low-impact cardio — ${(template.durationMin - 4).coerceAtLeast(3)} min",
            "Cool-down — 2 min",
        )
        WorkoutCategory.YOGA -> listOf(
            "Centering breaths — 1 min",
            "Gentle flow — ${(template.durationMin - 3).coerceAtLeast(2)} min",
            "Rest & stretch — 2 min",
        )
    }

    fun calorieEstimate(durationMin: Int, intensity: WorkoutIntensity): Int {
        val perMin = when (intensity) {
            WorkoutIntensity.GENTLE -> 3.0
            WorkoutIntensity.MODERATE -> 5.0
            WorkoutIntensity.ENERGETIC -> 7.0
        }
        return (durationMin.coerceAtLeast(1) * perMin).roundToInt()
    }

}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}
