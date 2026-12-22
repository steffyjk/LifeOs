package com.steffy.reclaim.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReclaimV1EngineTest {
    @Test
    fun weightLossAggressivePaceTriggersWarningAndSaferRecommendation() {
        val plan = PlanEngine.preview(
            PlanInput(
                templateId = PlanTemplateId.WEIGHT_LOSS,
                title = "Cut safely",
                currentValue = 82.0,
                targetValue = 70.0,
                weeks = 6,
                dailyMinutes = 30,
            ),
            todayEpochDay = 20_500L,
            goalId = "g_wl",
        )
        assertNotNull(plan.warning)
        assertNotNull(plan.recommendedWeeks)
        assertTrue(plan.recommendedWeeks!! >= 24)
        assertEquals(Pillar.HEALTH, plan.goal.pillar)
        assertEquals(2, plan.starterTasks.size)
        assertNotNull(plan.disclaimer)
    }

    @Test
    fun weightLossSustainablePaceHasNoWarning() {
        val plan = PlanEngine.preview(
            PlanInput(
                templateId = PlanTemplateId.WEIGHT_LOSS,
                title = "Steady loss",
                currentValue = 78.0,
                targetValue = 72.0,
                weeks = 12,
                dailyMinutes = 25,
            ),
            todayEpochDay = 20_500L,
            goalId = "g_wl_safe",
        )
        assertNull(plan.warning)
        assertNull(plan.recommendedWeeks)
        assertEquals("-0.50 kg/week", plan.paceLabel)
    }

    @Test
    fun weightGainAggressivePaceTriggersWarning() {
        val plan = PlanEngine.preview(
            PlanInput(
                templateId = PlanTemplateId.WEIGHT_GAIN,
                title = "Healthy gain",
                currentValue = 55.0,
                targetValue = 65.0,
                weeks = 8,
            ),
            todayEpochDay = 20_500L,
        )
        assertNotNull(plan.warning)
        assertTrue(plan.recommendedWeeks!! > 8)
    }

    @Test
    fun insightsDetectsNeglectedPillarOverloadAndAbsence() {
        val today = 20_500L
        val gLife = Goal("g1", Pillar.LIFE, PlanTemplateId.JOB_SEARCH.name, "Job", "why", "apps", 0.0, 5.0, 30.0, 120, 300, today + 30, today - 10)
        val gHealth = Goal("g2", Pillar.HEALTH, PlanTemplateId.WEIGHT_LOSS.name, "Health", "why", "kg", 80.0, 78.0, 72.0, 0, 200, today + 60, today - 10)
        val tLife = ReclaimTask("t1", "g1", "Apply", "why", 25, 1.0, 60, EnergyLevel.DEEP, TaskStatus.PENDING, today)
        val tHealth = ReclaimTask("t2", "g2", "Walk", "why", 20, 0.0, 50, EnergyLevel.LOW, TaskStatus.PENDING, today)
        val meta = AppMeta(lastActiveEpochDay = today - 3, dailyCapacityMin = 100, bufferPercent = 20)

        val insights = InsightsEngine.compute(
            goals = listOf(gLife, gHealth),
            tasks = listOf(tLife, tHealth),
            xpEvents = listOf(XpEvent("e1", "k1", "TASK", "t0", 120, "Done", today - 1, 1L)),
            meta = meta,
            todayEpochDay = today,
            energyFilter = EnergyLevel.LOW,
        )

        assertEquals(3L, insights.absenceDays)
        assertTrue(insights.capacity.overloaded)
        assertEquals(80, insights.capacity.usableMin)
        assertTrue(Pillar.HEALTH in insights.neglectedPillars)
        assertFalse(Pillar.LIFE in insights.neglectedPillars)
        assertEquals("t2", insights.recommendedTask?.id)
    }

    @Test
    fun comebackAnchorTakesPriorityOverOtherTasks() {
        val today = 20_500L
        val g1 = Goal("g1", Pillar.LIFE, PlanTemplateId.LIFE_RESET.name, "Reset", "why", "days", 0.0, 0.0, 30.0, 50, 150, today + 30, today)
        val t1 = ReclaimTask("t1", "g1", "Big task", "why", 30, 1.0, 45, EnergyLevel.DEEP, TaskStatus.PENDING, today)
        val t2 = ReclaimTask("t2", "g1", "Anchor", "why", 15, 1.0, 10, EnergyLevel.LOW, TaskStatus.PENDING, today)
        val meta = AppMeta(lastActiveEpochDay = today, comebackAnchorTaskId = "t2")

        val insights = InsightsEngine.compute(listOf(g1), listOf(t1, t2), emptyList(), meta, today)
        assertEquals("t2", insights.recommendedTask?.id)
    }

    @Test
    fun rankProgressionIsDeterministic() {
        assertEquals("Starting Over", RankInfo.fromXp(0).title)
        assertEquals("Showing Up", RankInfo.fromXp(120).title)
        assertEquals("Reclaimer", RankInfo.fromXp(950).title)
        assertEquals(10, RankInfo.fromXp(950).level)
    }
}
