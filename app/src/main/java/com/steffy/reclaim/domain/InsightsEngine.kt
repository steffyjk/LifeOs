package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToInt

enum class GoalPaceStatus(val label: String) {
    STARTING("Starting"),
    AHEAD("Ahead"),
    ON_TRACK("On Track"),
    BEHIND("Behind"),
    COMPLETED("Completed"),
}

@Immutable
data class GoalStanding(
    val goal: Goal,
    val progressFraction: Float,
    val progressPercent: Int,
    val daysLeft: Long,
    val status: GoalPaceStatus,
    val linkedTaskCount: Int,
    val completedTaskCount: Int,
)

@Immutable
data class PillarBalance(
    val pillar: Pillar,
    val gp: Int,
    val sharePercent: Int,
    val neglected: Boolean,
)

@Immutable
data class CapacitySummary(
    val plannedMin: Int,
    val usableMin: Int,
    val bufferMin: Int,
    val overloaded: Boolean,
) {
    val loadFraction: Float
        get() = if (usableMin > 0) (plannedMin.toFloat() / usableMin.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class DailyGpPoint(
    val epochDay: Long,
    val label: String,
    val gp: Int,
    val isToday: Boolean,
)

@Immutable
data class ReclaimInsights(
    val totalXp: Int,
    val totalGp: Int,
    val todayGp: Int,
    val rank: RankInfo,
    val absenceDays: Long,
    val capacity: CapacitySummary,
    val goalStandings: List<GoalStanding>,
    val pillarBalance: List<PillarBalance>,
    val neglectedPillars: List<Pillar>,
    val weeklyGp: List<DailyGpPoint>,
    val recommendedTask: ReclaimTask?,
    val headlineReason: String,
)

object InsightsEngine {
    fun compute(
        goals: List<Goal>,
        tasks: List<ReclaimTask>,
        xpEvents: List<XpEvent>,
        meta: AppMeta,
        todayEpochDay: Long,
        energyFilter: EnergyLevel? = null,
    ): ReclaimInsights {
        val totalXp = xpEvents.sumOf { it.points }
        val totalGp = goals.sumOf { it.gp }
        val activeGoals = goals.filter { it.status == GoalStatus.ACTIVE }
        val todayTasks = tasks.filter { it.plannedEpochDay == todayEpochDay }
        val todayGp = xpEvents.filter { it.epochDay == todayEpochDay && it.sourceType == "TASK" }.sumOf { it.points }
        val absenceDays = (todayEpochDay - meta.lastActiveEpochDay).coerceAtLeast(0L)

        // Capacity & buffer guardrail
        val usableMin = (meta.dailyCapacityMin * (1.0 - meta.bufferPercent / 100.0)).roundToInt().coerceAtLeast(15)
        val bufferMin = (meta.dailyCapacityMin - usableMin).coerceAtLeast(0)
        val plannedMin = todayTasks
            .filter { it.status == TaskStatus.PENDING || it.status == TaskStatus.DONE }
            .sumOf { it.durationMin }
        val capacity = CapacitySummary(
            plannedMin = plannedMin,
            usableMin = usableMin,
            bufferMin = bufferMin,
            overloaded = plannedMin > usableMin,
        )

        // Goal standings & pace
        val standings = activeGoals.map { goal ->
            val progress = goal.progressFraction()
            val daysLeft = (goal.targetEpochDay - todayEpochDay).coerceAtLeast(0L)
            val totalDays = (goal.targetEpochDay - goal.createdEpochDay).coerceAtLeast(1L)
            val elapsedFraction = ((todayEpochDay - goal.createdEpochDay).toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
            val status = when {
                progress >= 0.999f || goal.status == GoalStatus.COMPLETED -> GoalPaceStatus.COMPLETED
                todayEpochDay <= goal.createdEpochDay && goal.gp == 0 -> GoalPaceStatus.STARTING
                progress + 0.08f < elapsedFraction -> GoalPaceStatus.BEHIND
                progress > elapsedFraction + 0.10f -> GoalPaceStatus.AHEAD
                else -> GoalPaceStatus.ON_TRACK
            }
            val linked = tasks.filter { it.goalId == goal.id }
            GoalStanding(
                goal = goal,
                progressFraction = progress,
                progressPercent = (progress * 100f).roundToInt(),
                daysLeft = daysLeft,
                status = status,
                linkedTaskCount = linked.size,
                completedTaskCount = linked.count { it.status == TaskStatus.DONE },
            )
        }

        // Canonical 4-pillar balance
        val pillarGpMap = Pillar.entries.associateWith { pillar ->
            goals.filter { it.pillar == pillar }.sumOf { it.gp }
        }
        val balance = Pillar.entries.map { pillar ->
            val gp = pillarGpMap[pillar] ?: 0
            val share = if (totalGp > 0) ((gp.toDouble() / totalGp.toDouble()) * 100.0).roundToInt() else 0
            val neglected = totalGp > 0 && (gp == 0 || share < 12)
            PillarBalance(pillar = pillar, gp = gp, sharePercent = share, neglected = neglected)
        }
        val neglectedPillars = balance.filter { it.neglected }.map { it.pillar }

        // Rolling 7-day points series from append-only xpEvents
        val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
        val weeklyGp = (6 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val dayIdx = (((day + 3L) % 7L) + 7L).toInt() % 7 // epoch day 0 = Thursday (index 3)
            val gp = xpEvents.filter { it.epochDay == day }.sumOf { it.points }
            DailyGpPoint(
                epochDay = day,
                label = dayLabels[dayIdx],
                gp = gp,
                isToday = offset == 0,
            )
        }

        // Deterministic Next Best Action
        val pendingToday = todayTasks.filter { it.status == TaskStatus.PENDING }
        val filtered = if (energyFilter != null) {
            pendingToday.filter { it.energy == energyFilter }.ifEmpty { pendingToday }
        } else {
            pendingToday
        }
        val goalById = goals.associateBy { it.id }
        val anchorTask = meta.comebackAnchorTaskId?.let { id -> pendingToday.firstOrNull { it.id == id } }
        val recommendedTask = anchorTask ?: filtered.minByOrNull { task ->
            val g = goalById[task.goalId]
            val pillarBonus = if (g != null && g.pillar in neglectedPillars) 0 else 10
            val energyPenalty = if (energyFilter != null && task.energy == energyFilter) 0 else 5
            val durationRank = (task.durationMin / 15)
            pillarBonus + energyPenalty + durationRank
        }

        val headlineReason = when {
            absenceDays >= 2 -> "Away $absenceDays days — start with a gentle comeback check-in."
            capacity.overloaded -> "Today exceeds your usable budget by ${capacity.plannedMin - capacity.usableMin}m. Shrink or move 1 task."
            recommendedTask != null -> {
                val g = goalById[recommendedTask.goalId]
                when {
                    g != null && g.pillar in neglectedPillars -> "${g.pillar.label} needs attention — this step boosts it +${recommendedTask.gpReward} GP."
                    else -> "Best next move for +${recommendedTask.gpReward} GP (${recommendedTask.durationMin}m)."
                }
            }
            todayTasks.isNotEmpty() && pendingToday.isEmpty() -> "Every planned promise for today is complete."
            else -> "Add a small task linked to one of your 4 pillars."
        }

        return ReclaimInsights(
            totalXp = totalXp,
            totalGp = totalGp,
            todayGp = todayGp,
            rank = RankInfo.fromXp(totalXp),
            absenceDays = absenceDays,
            capacity = capacity,
            goalStandings = standings,
            pillarBalance = balance,
            neglectedPillars = neglectedPillars,
            weeklyGp = weeklyGp,
            recommendedTask = recommendedTask,
            headlineReason = headlineReason,
        )
    }

    fun projectedRemainingLabel(goal: Goal): String {
        val rem = abs(goal.targetValue - goal.currentValue)
        return goal.formatValue(rem)
    }
}
