package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable

enum class Pillar(val label: String) {
    LIFE("Life"),
    HEALTH("Health"),
    RELATIONSHIPS("Relationships"),
    MONEY("Money"),
}

enum class EnergyLevel(val label: String) {
    LOW("Low"),
    STEADY("Steady"),
    DEEP("Deep"),
}

enum class TaskStatus {
    PENDING,
    DONE,
    MISSED,
    SKIPPED,
}

enum class GoalStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
}

enum class MentorTone(val label: String) {
    CALM("Calm"),
    BALANCED("Balanced"),
    FIRM("Firm"),
    ;

    fun greeting(): String = when (this) {
        CALM -> "Show up gently today. Every small kept promise counts."
        BALANCED -> "Action builds momentum. Push one real goal forward today."
        FIRM -> "No excuses today. Complete your promises and move your numbers."
    }

    fun absenceMessage(daysAway: Long): String = when (this) {
        CALM -> "You were away $daysAway days. Nothing you earned is erased. Pick one calm step back today."
        BALANCED -> "$daysAway days away. Your goals are still right where you left them. Face the gap and reclaim today."
        FIRM -> "$daysAway days silent. Comfort will not rebuild your life. Own the gap and hit your top step right now."
    }

    fun mirrorPrompt(): String = when (this) {
        CALM -> "Reflect gently — did you show care for yourself and your values today?"
        BALANCED -> "Did your actions today match the person you want to become?"
        FIRM -> "Face today straight. Did you earn your own respect today?"
    }
}

enum class ThemeMode(val label: String) {
    OBSIDIAN("Obsidian"),
    SAGE("Sage"),
    DAYLIGHT("Daylight"),
    EVENING_LAVENDER("Evening Dark Lavender"),
}

enum class MirrorAnswer(val label: String) {
    YES("Yes"),
    PARTLY("Partly"),
    NO("No"),
}

enum class PlanTemplateId(
    val pillar: Pillar,
    val title: String,
    val subtitle: String,
    val unit: String,
) {
    WEIGHT_LOSS(Pillar.HEALTH, "Weight Loss Plan", "Safe weekly kg pace + movement tasks", "kg"),
    WEIGHT_GAIN(Pillar.HEALTH, "Weight Gain Plan", "Steady healthy surplus + strength tasks", "kg"),
    JOB_SEARCH(Pillar.LIFE, "Job Search Rebuild", "Applications & portfolio work -> GP", "apps"),
    EMERGENCY_BUFFER(Pillar.MONEY, "Emergency Buffer", "Target savings + spending discipline", "₹"),
    LIFE_RESET(Pillar.LIFE, "Daily Life Reset", "Sleep, tidy space & daily promises", "days"),
    RELATIONSHIPS(Pillar.RELATIONSHIPS, "Show Up for People", "Quality moments & thoughtful check-ins", "moments"),
}

@Immutable
data class Goal(
    val id: String,
    val pillar: Pillar,
    val templateId: String,
    val title: String,
    val why: String,
    val unit: String,
    val startValue: Double,
    val currentValue: Double,
    val targetValue: Double,
    val gp: Int,
    val targetGp: Int,
    val targetEpochDay: Long,
    val createdEpochDay: Long,
    val status: GoalStatus = GoalStatus.ACTIVE,
) {
    val isWeightLoss: Boolean
        get() = templateId == PlanTemplateId.WEIGHT_LOSS.name

    val isWeightGain: Boolean
        get() = templateId == PlanTemplateId.WEIGHT_GAIN.name

    val level: Int
        get() = (gp / 100) + 1

    fun progressFraction(): Float {
        val metricFraction = when {
            isWeightLoss -> {
                val total = startValue - targetValue
                if (total > 0.0) ((startValue - currentValue) / total).coerceIn(0.0, 1.0) else 0.0
            }
            isWeightGain -> {
                val total = targetValue - startValue
                if (total > 0.0) ((currentValue - startValue) / total).coerceIn(0.0, 1.0) else 0.0
            }
            targetValue > 0.0 -> (currentValue / targetValue).coerceIn(0.0, 1.0)
            else -> (gp.toDouble() / targetGp.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        }
        val gpFraction = (gp.toDouble() / targetGp.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        return (metricFraction * 0.65 + gpFraction * 0.35).toFloat().coerceIn(0f, 1f)
    }

    fun formatValue(value: Double): String = when (unit) {
        "₹" -> "₹${value.toLong()}"
        "$" -> "$${value.toLong()}"
        "kg" -> String.format(java.util.Locale.US, "%.1f kg", value)
        else -> "${value.toLong()} $unit"
    }
}

@Immutable
data class ReclaimTask(
    val id: String,
    val goalId: String,
    val title: String,
    val why: String,
    val gpReward: Int,
    val metricDelta: Double,
    val durationMin: Int,
    val energy: EnergyLevel,
    val status: TaskStatus,
    val plannedEpochDay: Long,
    val lastCompletedEpochDay: Long? = null,
    val createdAt: Long = 0L,
)

@Immutable
data class XpEvent(
    val id: String,
    val eventKey: String,
    val sourceType: String,
    val sourceId: String,
    val points: Int,
    val label: String,
    val epochDay: Long,
    val createdAt: Long,
)

@Immutable
data class MirrorEntry(
    val epochDay: Long,
    val answer: MirrorAnswer,
    val note: String,
    val updatedAt: Long,
)

@Immutable
data class AppMeta(
    val lastActiveEpochDay: Long,
    val dailyCapacityMin: Int = 120,
    val bufferPercent: Int = 20,
    val mentorTone: MentorTone = MentorTone.BALANCED,
    val themeMode: ThemeMode = ThemeMode.DAYLIGHT,
    val zeroDayActive: Boolean = false,
    val comebackAnchorTaskId: String? = null,
    val daysShownUp: Int = 1,
    val seeded: Boolean = false,
)

@Immutable
data class RankInfo(
    val level: Int,
    val title: String,
    val xp: Int,
    val progressFraction: Float,
    val nextLevelXp: Int,
) {
    companion object {
        fun fromXp(totalXp: Int): RankInfo {
            val tiers = listOf(
                0 to "Starting Over",
                120 to "Showing Up",
                280 to "Steady",
                500 to "Disciplined",
                800 to "Reclaimer",
            )
            var current = tiers.first()
            var next: Pair<Int, String>? = tiers.getOrNull(1)
            for (i in tiers.indices) {
                if (totalXp >= tiers[i].first) {
                    current = tiers[i]
                    next = tiers.getOrNull(i + 1)
                }
            }
            val level = (totalXp / 100) + 1
            val fraction = if (next != null) {
                ((totalXp - current.first).toFloat() / (next.first - current.first).coerceAtLeast(1)).coerceIn(0f, 1f)
            } else {
                1f
            }
            return RankInfo(
                level = level,
                title = current.second,
                xp = totalXp,
                progressFraction = fraction,
                nextLevelXp = next?.first ?: totalXp,
            )
        }
    }
}
