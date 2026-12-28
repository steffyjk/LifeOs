package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import java.util.Locale

enum class CoachIntent {
    MEDICAL_TRIAGE,
    PLAN_DAY,
    ANALYZE_WEEK,
    RESET_SLIP,
    FOOD_PROTEIN,
    SLEEP,
    WEIGHT_PLATEAU,
    MOTIVATION,
    GENERAL,
}

@Immutable
data class CoachActionChip(
    val label: String,
    val query: String,
)

@Immutable
data class NluResult(
    val intent: CoachIntent,
    val reply: String,
    val actionChips: List<CoachActionChip>,
    val confidence: Double,
    val medicalTriage: Boolean,
)

object OfflineMentorNluEngine {
    private val medicalKeywords = listOf(
        "chest pain", "chest discomfort", "heart attack", "can't breathe", "cannot breathe",
        "shortness of breath", "breathless", "fainting", "fainted", "unconscious", "seizure",
        "bleeding", "blood in", "pregnant", "pregnancy", "suicide", "self harm", "kill myself",
        "eating disorder", "anorexia", "bulimia", "vomiting", "severe pain", "numbness",
        "thyroid", "diabetes", "insulin", "blood pressure", "medication", "medicine", "dosage",
        "prescription", "fever", "infection", "injury", "sprain", "fracture", "swelling",
    )

    private val intentKeywords: Map<CoachIntent, List<Pair<String, Double>>> = mapOf(
        CoachIntent.RESET_SLIP to listOf(
            "slip" to 1.0, "cheat" to 0.9, "binge" to 1.0, "failed" to 0.9, "guilt" to 0.9,
            "reset" to 0.8, "overate" to 1.0, "blew it" to 1.0, "missed" to 0.6,
        ),
        CoachIntent.PLAN_DAY to listOf(
            "plan my day" to 1.4, "today" to 0.7, "what should i eat" to 1.2, "plate" to 0.7,
            "plan" to 0.6, "schedule" to 0.6,
        ),
        CoachIntent.ANALYZE_WEEK to listOf(
            "week" to 0.9, "analyze" to 1.0, "progress" to 0.8, "summary" to 0.8,
            "trend" to 0.9, "report" to 0.8, "how am i doing" to 1.1,
        ),
        CoachIntent.FOOD_PROTEIN to listOf(
            "food" to 0.7, "meal" to 0.7, "protein" to 1.0, "hungry" to 0.9, "snack" to 0.8,
            "calorie" to 0.8, "diet" to 0.6, "eat" to 0.5,
        ),
        CoachIntent.SLEEP to listOf(
            "sleep" to 1.2, "tired" to 1.0, "insomnia" to 1.2, "night" to 0.6, "nap" to 0.7,
        ),
        CoachIntent.WEIGHT_PLATEAU to listOf(
            "plateau" to 1.3, "stuck" to 1.0, "not losing" to 1.2, "weight not" to 1.0,
            "scale" to 0.8,
        ),
        CoachIntent.MOTIVATION to listOf(
            "motivate" to 1.0, "motivation" to 1.0, "lazy" to 0.9, "give up" to 1.1,
            "hard" to 0.6, "encourage" to 0.9,
        ),
    )

    fun classify(query: String): Pair<CoachIntent, Double> {
        val q = normalize(query)
        if (isMedicalText(q)) return CoachIntent.MEDICAL_TRIAGE to 1.0
        var best = CoachIntent.GENERAL
        var bestScore = 0.0
        intentKeywords.forEach { (intent, keywords) ->
            var score = 0.0
            keywords.forEach { (kw, weight) ->
                if (q.contains(kw)) score += weight
            }
            if (score > bestScore) {
                bestScore = score
                best = intent
            }
        }
        val confidence = if (bestScore <= 0.0) 0.35 else (bestScore / 3.0).coerceIn(0.35, 0.98)
        return best to confidence
    }

    fun respond(
        query: String,
        profile: HealthCoachProfile,
        todayLog: DailyHealthLog,
        weekLogs: List<DailyHealthLog>,
        upcomingWeights: List<Double> = emptyList(),
    ): NluResult {
        val (intent, confidence) = classify(query)
        val chips = defaultChips(intent)
        if (intent == CoachIntent.MEDICAL_TRIAGE) {
            return NluResult(
                intent = CoachIntent.MEDICAL_TRIAGE,
                reply = "This sounds like something to check with a doctor or a trusted health professional — " +
                    "I cannot give medical advice or diagnose. If symptoms feel urgent or severe, please seek " +
                    "emergency care right now. I will not suggest diet or exercise changes for this; come back " +
                    "when you have spoken with a professional and we can keep your plan gentle.",
                actionChips = chips,
                confidence = confidence,
                medicalTriage = true,
            )
        }
        val reply = when (intent) {
            CoachIntent.MEDICAL_TRIAGE -> ""
            CoachIntent.PLAN_DAY -> planDayReply(profile, todayLog)
            CoachIntent.ANALYZE_WEEK -> analyzeWeekReply(profile, weekLogs, upcomingWeights)
            CoachIntent.RESET_SLIP -> resetReply(profile)
            CoachIntent.FOOD_PROTEIN -> foodReply(profile)
            CoachIntent.SLEEP -> "Sleep protects your hunger hormones and recovery. Aim for " +
                "${formatHours(profile.dailySleepHours)} before ${profile.sleepTime}. Keep the last hour screen-light, " +
                "and if you slept poorly, choose a gentle walk instead of a hard workout."
            CoachIntent.WEIGHT_PLATEAU -> plateauReply(profile, weekLogs)
            CoachIntent.MOTIVATION -> motivationReply(profile)
            CoachIntent.GENERAL -> "Here is your live snapshot, ${profile.name}: ${todayLog.completionPercent(profile)}% " +
                "of today's plate done (${todayLog.stepsCount}/${profile.dailyStepsTarget} steps, " +
                "${formatLiters(todayLog.waterMl)}/${formatLiters(profile.dailyWaterMl)} water). " +
                "Ask me to plan your day, analyze your week, or reset after a slip."
        }
        return NluResult(intent, reply, chips, confidence, medicalTriage = false)
    }

    fun isMedicalTriage(query: String): Boolean = isMedicalText(normalize(query))

    private fun isMedicalText(q: String): Boolean = medicalKeywords.any { q.contains(it) }

    private fun normalize(query: String): String = query.trim().lowercase(Locale.US)

    private fun planDayReply(profile: HealthCoachProfile, todayLog: DailyHealthLog): String {
        val stepsLeft = (profile.dailyStepsTarget - todayLog.stepsCount).coerceAtLeast(0)
        val waterLeft = (profile.dailyWaterMl - todayLog.waterMl).coerceAtLeast(0)
        val mealCount = profile.mealPattern.mealCount
        val mealsLeft = (mealCount - todayLog.mealsCompletedFor(mealCount)).coerceAtLeast(0)
        val movement = if (profile.jointFilter == JointFilter.LOW_IMPACT) {
            "a flat joint-safe walk or mobility session"
        } else {
            "a brisk walk"
        }
        return "Today's plan for ${profile.name}: $stepsLeft steps left (try $movement), " +
            "${formatLiters(waterLeft)} water remaining, and $mealsLeft clean ${profile.dietType.label.lowercase()} " +
            "meal(s) around ${profile.dailyProteinG}g protein (${profile.dailyCalories} kcal target). " +
            "Stop any movement that causes pain."
    }

    private fun analyzeWeekReply(
        profile: HealthCoachProfile,
        weekLogs: List<DailyHealthLog>,
        upcomingWeights: List<Double>,
    ): String {
        val onPlate = weekLogs.count { it.isOnPlateDay(profile) }
        val totalSteps = weekLogs.sumOf { it.stepsCount }
        val base = String.format(
            Locale.US,
            "7-Day Check: %d/7 on-plate days and %,d weekly steps. Current weight %.1f kg (%s kg %s). ",
            onPlate,
            totalSteps,
            profile.currentWeightKg,
            String.format(Locale.US, "%.1f", profile.remainingKg),
            if (profile.isWeightLoss) "to lose" else "to gain",
        )
        val tail = if (onPlate >= profile.weeklyOnPlateDays) {
            "Strong resilience — you hit your weekly target."
        } else {
            "You aimed for ${profile.weeklyOnPlateDays}/7 days. Missing a day is not a failure — next week is a fresh 7-day slate."
        }
        val alert = if (upcomingWeights.size >= 2) {
            val recent = upcomingWeights.takeLast(7)
            val pace = (recent.last() - recent.first()) / ((recent.size - 1).coerceAtLeast(1) / 7.0)
            HabitIntelligenceEngine.paceAlert(-pace)?.let { " $it" }.orEmpty()
        } else {
            ""
        }
        return base + tail + alert
    }

    private fun resetReply(profile: HealthCoachProfile): String =
        "Forget guilt — one off-plan meal never erases your progress. Do NOT cut calories to make up for it. " +
            "Next gentle step: drink 250 ml water, choose a protein-rich ${profile.dietType.label.lowercase()} " +
            "meal (${profile.dietType.proteinExamples}), and take a 10-minute walk if comfortable. " +
            "Your ${profile.dailyCalories} kcal and ${profile.dailyProteinG}g protein targets stay the same."

    private fun foodReply(profile: HealthCoachProfile): String =
        "Target ${profile.dailyCalories} kcal and ${profile.dailyProteinG}g protein " +
            "(${profile.dietType.label}, ${profile.foodEnvironment.label}). " +
            "Protein ideas: ${profile.dietType.proteinExamples}. " +
            "Drink a glass of water before assuming you are hungry, and never drop below your safe floor " +
            "${NutritionEstimatorEngine.floorFor(profile.sex)} kcal."

    private fun plateauReply(profile: HealthCoachProfile, weekLogs: List<DailyHealthLog>): String {
        val onPlate = weekLogs.count { it.isOnPlateDay(profile) }
        val sleepDays = weekLogs.filter { it.sleepHours > 0.0 }
        val avgSleep = if (sleepDays.isEmpty()) 0.0 else sleepDays.sumOf { it.sleepHours } / sleepDays.size
        return "Plateaus are normal. Check the basics: $onPlate/7 on-plate days this week and an average of " +
            "${String.format(Locale.US, "%.1f", avgSleep)}h sleep. Small weight fluctuations are water and timing, " +
            "not fat gain. Keep your steady targets — do not slash calories."
    }

    private fun motivationReply(profile: HealthCoachProfile): String =
        "You do not need to be perfect — you need to keep showing up, ${profile.name}. " +
            "One small step today: log water, complete one clean meal, or take a short walk. " +
            "Consistency at ${profile.weeklyOnPlateDays}/7 days beats perfection."

    private fun defaultChips(intent: CoachIntent): List<CoachActionChip> = when (intent) {
        CoachIntent.MEDICAL_TRIAGE -> listOf(
            CoachActionChip("Plan my day", "Plan my day"),
        )
        else -> listOf(
            CoachActionChip("Plan my day", "Plan my day"),
            CoachActionChip("Analyze my week", "Analyze my week"),
            CoachActionChip("Reset me", "Reset me after a slip"),
            CoachActionChip("Protein ideas", "What protein foods should I eat?"),
        )
    }
}
