package com.steffy.reclaim.data.coach

import com.steffy.reclaim.database.DailyHealthLogEntity
import com.steffy.reclaim.database.HealthCoachProfileEntity
import com.steffy.reclaim.database.WeightEntryEntity
import org.json.JSONArray
import org.json.JSONObject

/** Builds the offline LifeOs backup envelope (schemaVersion 4) from Room v4 tables. */
object BackupSerializer {
    const val APP_ID = "com.steffy.reclaim"
    const val SCHEMA_VERSION = 4

    fun serializeV4(
        profile: HealthCoachProfileEntity?,
        logs: List<DailyHealthLogEntity>,
        weights: List<WeightEntryEntity>,
        exportedAtMillis: Long,
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("appId", APP_ID)
        root.put("exportedAtMillis", exportedAtMillis)

        root.put(
            "healthCoachProfile",
            profile?.let { p ->
                JSONObject()
                    .put("onboardingCompleted", p.onboardingCompleted)
                    .put("name", p.name)
                    .put("sex", p.sex)
                    .put("age", p.age)
                    .put("heightCm", p.heightCm)
                    .put("startingWeightKg", p.startingWeightKg)
                    .put("currentWeightKg", p.currentWeightKg)
                    .put("targetWeightKg", p.targetWeightKg)
                    .put("durationMonths", p.durationMonths)
                    .put("journeyStartEpochDay", p.journeyStartEpochDay)
                    .put("dietType", p.dietType)
                    .put("mealPattern", p.mealPattern)
                    .put("foodEnvironment", p.foodEnvironment)
                    .put("activityLevel", p.activityLevel)
                    .put("jointFilter", p.jointFilter)
                    .put("wakeTime", p.wakeTime)
                    .put("sleepTime", p.sleepTime)
                    .put("cutoutsCsv", p.cutoutsCsv)
                    .put("coachStyle", p.coachStyle)
                    .put("dailyCalories", p.dailyCalories)
                    .put("dailyProteinG", p.dailyProteinG)
                    .put("dailyWaterMl", p.dailyWaterMl)
                    .put("dailyStepsTarget", p.dailyStepsTarget)
                    .put("dailySleepHours", p.dailySleepHours)
                    .put("weeklyOnPlateDays", p.weeklyOnPlateDays)
                    .put("paceKgPerWeek", p.paceKgPerWeek)
            } ?: JSONObject.NULL,
        )

        val logsJson = JSONArray()
        logs.forEach { log ->
            logsJson.put(
                JSONObject()
                    .put("epochDay", log.epochDay)
                    .put("stepsCount", log.stepsCount)
                    .put("waterMl", log.waterMl)
                    .put("breakfastDone", log.breakfastDone)
                    .put("lunchDone", log.lunchDone)
                    .put("dinnerDone", log.dinnerDone)
                    .put("mealNotes", log.mealNotes)
                    .put("sleepHours", log.sleepHours)
                    .put("workoutDone", log.workoutDone)
                    .put("sugarFree", log.sugarFree)
                    .put("noJunk", log.noJunk)
                    .put("noLateEating", log.noLateEating)
                    .put("submittedAt", log.submittedAt ?: JSONObject.NULL)
                    .put("moodScore", log.moodScore)
                    .put("nightNote", log.nightNote),
            )
        }
        root.put("dailyHealthLogs", logsJson)

        val weightsJson = JSONArray()
        weights.forEach { w ->
            weightsJson.put(
                JSONObject()
                    .put("id", w.id)
                    .put("weightKg", w.weightKg)
                    .put("recordedAt", w.recordedAt)
                    .put("createdAt", w.createdAt),
            )
        }
        root.put("weightEntries", weightsJson)

        root.put(
            "legacyPreserved",
            JSONObject().put("note", "Legacy v1-v3 tables stay in the local database and are not exported."),
        )

        return root.toString(2)
    }
}
