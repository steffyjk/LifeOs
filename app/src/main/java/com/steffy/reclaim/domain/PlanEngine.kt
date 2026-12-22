package com.steffy.reclaim.domain

import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil

data class PlanInput(
    val templateId: PlanTemplateId,
    val title: String,
    val currentValue: Double,
    val targetValue: Double,
    val weeks: Int,
    val dailyMinutes: Int = 25,
    val currencySymbol: String = "₹",
)

data class GeneratedPlan(
    val goal: Goal,
    val starterTasks: List<ReclaimTask>,
    val paceLabel: String,
    val warning: String?,
    val recommendedWeeks: Int?,
    val disclaimer: String?,
)

object PlanEngine {
    const val MAX_SAFE_LOSS_KG_PER_WEEK = 0.75
    const val MAX_SAFE_GAIN_KG_PER_WEEK = 0.50

    fun preview(
        input: PlanInput,
        todayEpochDay: Long,
        goalId: String = UUID.randomUUID().toString(),
        nowMillis: Long = System.currentTimeMillis(),
    ): GeneratedPlan {
        val safeWeeks = input.weeks.coerceIn(4, 52)
        val safeMinutes = input.dailyMinutes.coerceIn(10, 90)
        val energy = when {
            safeMinutes <= 20 -> EnergyLevel.LOW
            safeMinutes <= 35 -> EnergyLevel.STEADY
            else -> EnergyLevel.DEEP
        }
        val targetEpochDay = todayEpochDay + (safeWeeks * 7L)
        val cleanTitle = input.title.trim().ifBlank { input.templateId.title }

        return when (input.templateId) {
            PlanTemplateId.WEIGHT_LOSS, PlanTemplateId.WEIGHT_GAIN -> {
                val isLoss = input.templateId == PlanTemplateId.WEIGHT_LOSS
                val cur = input.currentValue.coerceIn(25.0, 300.0)
                val tgt = input.targetValue.coerceIn(25.0, 300.0)
                val diff = abs(tgt - cur)
                val pacePerWeek = diff / safeWeeks.toDouble()
                val safeMax = if (isLoss) MAX_SAFE_LOSS_KG_PER_WEEK else MAX_SAFE_GAIN_KG_PER_WEEK
                val tooFast = diff > 0.0 && pacePerWeek > safeMax
                val recWeeks = if (tooFast) {
                    ceil(diff / if (isLoss) 0.50 else 0.35).toInt().coerceAtLeast(4)
                } else {
                    null
                }
                val sign = if (isLoss) "-" else "+"
                val paceLabel = String.format(java.util.Locale.US, "%s%.2f kg/week", sign, pacePerWeek)
                val goal = Goal(
                    id = goalId,
                    pillar = Pillar.HEALTH,
                    templateId = input.templateId.name,
                    title = cleanTitle,
                    why = if (isLoss) {
                        "Move steadily at $paceLabel without crash rules."
                    } else {
                        "Build healthy weight steadily at $paceLabel with recovery."
                    },
                    unit = "kg",
                    startValue = cur,
                    currentValue = cur,
                    targetValue = tgt,
                    gp = 0,
                    targetGp = 240,
                    targetEpochDay = targetEpochDay,
                    createdEpochDay = todayEpochDay,
                )
                val tasks = listOf(
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = if (isLoss) "${safeMinutes}m walk or home movement" else "${safeMinutes}m strength session",
                        why = "Daily body momentum beats extreme routines.",
                        gpReward = 20,
                        metricDelta = 0.0,
                        durationMin = safeMinutes,
                        energy = energy,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis,
                    ),
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = if (isLoss) "Hydrate & protein-first meal check" else "Add 1 nourishing extra meal or snack",
                        why = "Simple repeatable fuel supports steady pace.",
                        gpReward = 15,
                        metricDelta = 0.0,
                        durationMin = 10,
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis + 1,
                    ),
                )
                GeneratedPlan(
                    goal = goal,
                    starterTasks = tasks,
                    paceLabel = paceLabel,
                    warning = if (tooFast && recWeeks != null) {
                        "This pace is aggressive ($paceLabel). Try $recWeeks weeks for a safer, sustainable plan."
                    } else {
                        null
                    },
                    recommendedWeeks = recWeeks,
                    disclaimer = "Planning guide only — not medical or dietary advice.",
                )
            }

            PlanTemplateId.EMERGENCY_BUFFER -> {
                val cur = input.currentValue.coerceAtLeast(0.0)
                val tgt = input.targetValue.coerceAtLeast(cur + 100.0)
                val months = (safeWeeks / 4.33).coerceAtLeast(1.0)
                val monthlyTarget = (tgt - cur) / months
                val weeklyTarget = (tgt - cur) / safeWeeks.toDouble()
                val paceLabel = "${input.currencySymbol}${monthlyTarget.toLong()}/month"
                val goal = Goal(
                    id = goalId,
                    pillar = Pillar.MONEY,
                    templateId = input.templateId.name,
                    title = cleanTitle,
                    why = "Build calm financial margin at $paceLabel.",
                    unit = input.currencySymbol,
                    startValue = cur,
                    currentValue = cur,
                    targetValue = tgt,
                    gp = 0,
                    targetGp = 200,
                    targetEpochDay = targetEpochDay,
                    createdEpochDay = todayEpochDay,
                )
                val microStep = weeklyTarget.toLong().coerceAtLeast(100L).toDouble()
                val tasks = listOf(
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "Log spending & skip 1 impulse buy",
                        why = "Every saved unit buys real breathing room.",
                        gpReward = 20,
                        metricDelta = 0.0,
                        durationMin = 10,
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis,
                    ),
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "Set aside ${input.currencySymbol}${microStep.toLong()} toward buffer",
                        why = "Small weekly transfers build momentum.",
                        gpReward = 25,
                        metricDelta = microStep,
                        durationMin = 10,
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis + 1,
                    ),
                )
                GeneratedPlan(
                    goal = goal,
                    starterTasks = tasks,
                    paceLabel = paceLabel,
                    warning = null,
                    recommendedWeeks = null,
                    disclaimer = "Personal budgeting plan only — not financial advice.",
                )
            }

            PlanTemplateId.JOB_SEARCH -> {
                val cur = input.currentValue.coerceAtLeast(0.0)
                val tgt = input.targetValue.coerceAtLeast(cur + 1.0)
                val perWeek = ceil((tgt - cur) / safeWeeks.toDouble()).toInt().coerceAtLeast(1)
                val goal = Goal(
                    id = goalId,
                    pillar = Pillar.LIFE,
                    templateId = input.templateId.name,
                    title = cleanTitle,
                    why = "Move from stuck to active with steady, honest applications.",
                    unit = "apps",
                    startValue = cur,
                    currentValue = cur,
                    targetValue = tgt,
                    gp = 0,
                    targetGp = 300,
                    targetEpochDay = targetEpochDay,
                    createdEpochDay = todayEpochDay,
                )
                val tasks = listOf(
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "Send 1 tailored job application",
                        why = "One real shot today beats ten perfect plans.",
                        gpReward = 25,
                        metricDelta = 1.0,
                        durationMin = safeMinutes,
                        energy = energy,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis,
                    ),
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "Polish 1 bullet in resume or portfolio",
                        why = "Compounding proof makes interviews easier.",
                        gpReward = 15,
                        metricDelta = 0.0,
                        durationMin = 15,
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis + 1,
                    ),
                )
                GeneratedPlan(goal, tasks, "~$perWeek apps/week", null, null, null)
            }

            PlanTemplateId.LIFE_RESET -> {
                val tgt = input.targetValue.coerceAtLeast(7.0)
                val goal = Goal(
                    id = goalId,
                    pillar = Pillar.LIFE,
                    templateId = input.templateId.name,
                    title = cleanTitle,
                    why = "Rebuild self-respect through small daily order.",
                    unit = "days",
                    startValue = 0.0,
                    currentValue = 0.0,
                    targetValue = tgt,
                    gp = 0,
                    targetGp = 180,
                    targetEpochDay = targetEpochDay,
                    createdEpochDay = todayEpochDay,
                )
                val tasks = listOf(
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "10-min desk or room reset before sleep",
                        why = "Order outside calms noise inside.",
                        gpReward = 15,
                        metricDelta = 1.0,
                        durationMin = 10,
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis,
                    ),
                )
                GeneratedPlan(goal, tasks, "1 daily promise · $safeWeeks wks", null, null, null)
            }

            PlanTemplateId.RELATIONSHIPS -> {
                val tgt = input.targetValue.coerceAtLeast(4.0)
                val goal = Goal(
                    id = goalId,
                    pillar = Pillar.RELATIONSHIPS,
                    templateId = input.templateId.name,
                    title = cleanTitle,
                    why = "Show up intentionally for the people who matter.",
                    unit = "moments",
                    startValue = 0.0,
                    currentValue = 0.0,
                    targetValue = tgt,
                    gp = 0,
                    targetGp = 180,
                    targetEpochDay = targetEpochDay,
                    createdEpochDay = todayEpochDay,
                )
                val tasks = listOf(
                    ReclaimTask(
                        id = UUID.randomUUID().toString(),
                        goalId = goalId,
                        title = "Send 1 genuine check-in or call family",
                        why = "Presence matters more than perfection.",
                        gpReward = 20,
                        metricDelta = 1.0,
                        durationMin = safeMinutes.coerceAtMost(20),
                        energy = EnergyLevel.LOW,
                        status = TaskStatus.PENDING,
                        plannedEpochDay = todayEpochDay,
                        createdAt = nowMillis,
                    ),
                )
                GeneratedPlan(goal, tasks, "Daily small gesture · $safeWeeks wks", null, null, null)
            }
        }
    }
}
