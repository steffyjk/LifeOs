package com.steffy.reclaim.data.coach

import com.steffy.reclaim.database.CoachMessageEntity
import com.steffy.reclaim.database.DailyHealthLogEntity
import com.steffy.reclaim.database.DailyPlanBlockEntity
import com.steffy.reclaim.database.FoodItemEntity
import com.steffy.reclaim.database.GoalEntity
import com.steffy.reclaim.database.HabitStreakEntity
import com.steffy.reclaim.database.HealthCoachProfileEntity
import com.steffy.reclaim.database.MealEntryEntity
import com.steffy.reclaim.database.TaskEntity
import com.steffy.reclaim.database.WeeklyReviewEntity
import com.steffy.reclaim.database.WeightEntryEntity
import com.steffy.reclaim.database.WorkoutLogEntity
import com.steffy.reclaim.database.WorkoutTemplateEntity
import com.steffy.reclaim.domain.TimeFormat
import org.json.JSONArray
import org.json.JSONObject

/** Full snapshot of active tables used for versioned offline backup/restore (v3..v7). */
data class BackupData(
    val schemaVersion: Int,
    val profile: HealthCoachProfileEntity? = null,
    val logs: List<DailyHealthLogEntity> = emptyList(),
    val weights: List<WeightEntryEntity> = emptyList(),
    val workoutTemplates: List<WorkoutTemplateEntity> = emptyList(),
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val foods: List<FoodItemEntity> = emptyList(),
    val mealEntries: List<MealEntryEntity> = emptyList(),
    val streaks: List<HabitStreakEntity> = emptyList(),
    val reviews: List<WeeklyReviewEntity> = emptyList(),
    val coachMessages: List<CoachMessageEntity> = emptyList(),
    val planBlocks: List<DailyPlanBlockEntity> = emptyList(),
    val legacyGoals: List<GoalEntity> = emptyList(),
    val legacyTasks: List<TaskEntity> = emptyList(),
)

class BackupFormatException(message: String) : Exception(message)

object BackupSerializer {
    const val APP_ID = "com.steffy.reclaim"
    const val SCHEMA_VERSION = 7
    const val MAX_BYTES = 25 * 1024 * 1024

    fun serialize(data: BackupData, exportedAtMillis: Long): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("appId", APP_ID)
        root.put("exportedAtMillis", exportedAtMillis)
        root.put("healthCoachProfile", data.profile?.let { profileToJson(it) } ?: JSONObject.NULL)

        root.put("dailyHealthLogs", JSONArray().apply { data.logs.forEach { put(logToJson(it)) } })
        root.put("weightEntries", JSONArray().apply { data.weights.forEach { put(weightToJson(it)) } })
        root.put("workoutTemplates", JSONArray().apply { data.workoutTemplates.forEach { put(workoutTemplateToJson(it)) } })
        root.put("workoutLogs", JSONArray().apply { data.workoutLogs.forEach { put(workoutLogToJson(it)) } })
        root.put("foodItems", JSONArray().apply { data.foods.forEach { put(foodToJson(it)) } })
        root.put("mealEntries", JSONArray().apply { data.mealEntries.forEach { put(mealToJson(it)) } })
        root.put("habitStreaks", JSONArray().apply { data.streaks.forEach { put(streakToJson(it)) } })
        root.put("weeklyReviews", JSONArray().apply { data.reviews.forEach { put(reviewToJson(it)) } })
        root.put("coachMessages", JSONArray().apply { data.coachMessages.forEach { put(coachMessageToJson(it)) } })
        root.put("dailyPlanBlocks", JSONArray().apply { data.planBlocks.forEach { put(planBlockToJson(it)) } })
        root.put(
            "legacyPreserved",
            JSONObject().put("note", "Legacy v1-v3 tables stay in the local database and are preserved."),
        )
        return root.toString(2)
    }

    /** Backward-compatible v4-shaped helper. */
    fun serializeV4(
        profile: HealthCoachProfileEntity?,
        logs: List<DailyHealthLogEntity>,
        weights: List<WeightEntryEntity>,
        exportedAtMillis: Long,
    ): String = serialize(BackupData(4, profile = profile, logs = logs, weights = weights), exportedAtMillis)

    fun parse(rawJson: String): BackupData {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            throw BackupFormatException("Backup file is too large.")
        }
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            throw BackupFormatException("Backup file is not valid JSON.")
        }
        val appId = root.optString("appId", "")
        if (appId.isNotEmpty() && appId != APP_ID) {
            throw BackupFormatException("This backup belongs to a different app.")
        }
        val version = root.optInt("schemaVersion", 3)
        if (version < 3 || version > SCHEMA_VERSION) {
            throw BackupFormatException("Unsupported backup version: $version.")
        }
        val profile = root.optJSONObject("healthCoachProfile")?.let { parseProfile(it) }
        val logs = root.optJSONArray("dailyHealthLogs")?.let { parseArray(it) { o -> parseLog(o) } }.orEmpty()
        val weights = root.optJSONArray("weightEntries")?.let { parseArray(it) { o -> parseWeight(o) } }.orEmpty()
        val templates = root.optJSONArray("workoutTemplates")?.let { parseArray(it) { o -> parseWorkoutTemplate(o) } }.orEmpty()
        val workoutLogs = root.optJSONArray("workoutLogs")?.let { parseArray(it) { o -> parseWorkoutLog(o) } }.orEmpty()
        val foods = root.optJSONArray("foodItems")?.let { parseArray(it) { o -> parseFood(o) } }.orEmpty()
        val meals = root.optJSONArray("mealEntries")?.let { parseArray(it) { o -> parseMeal(o) } }.orEmpty()
        val streaks = root.optJSONArray("habitStreaks")?.let { parseArray(it) { o -> parseStreak(o) } }.orEmpty()
        val reviews = root.optJSONArray("weeklyReviews")?.let { parseArray(it) { o -> parseReview(o) } }.orEmpty()
        val messages = root.optJSONArray("coachMessages")?.let { parseArray(it) { o -> parseCoachMessage(o) } }.orEmpty()
        val blocks = root.optJSONArray("dailyPlanBlocks")?.let { parseArray(it) { o -> parsePlanBlock(o) } }.orEmpty()
        val goals = root.optJSONArray("goals")?.let { parseArray(it) { o -> parseGoal(o) } }.orEmpty()
        val tasks = root.optJSONArray("tasks")?.let { parseArray(it) { o -> parseTask(o) } }.orEmpty()
        if (version >= 4 && profile == null && logs.isEmpty() && weights.isEmpty() && templates.isEmpty()) {
            throw BackupFormatException("Backup file has no LifeOs health data.")
        }
        return BackupData(
            schemaVersion = version,
            profile = profile,
            logs = logs,
            weights = weights,
            workoutTemplates = templates,
            workoutLogs = workoutLogs,
            foods = foods,
            mealEntries = meals,
            streaks = streaks,
            reviews = reviews,
            coachMessages = messages,
            planBlocks = blocks,
            legacyGoals = goals,
            legacyTasks = tasks,
        )
    }

    private fun <T> parseArray(array: JSONArray, mapper: (JSONObject) -> T?): List<T> =
        (0 until array.length()).mapNotNull { idx -> array.optJSONObject(idx)?.let(mapper) }

    private fun profileToJson(p: HealthCoachProfileEntity) = JSONObject()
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
        .put("wakeMinutes", p.wakeMinutes)
        .put("sleepMinutes", p.sleepMinutes)
        .put("cutoutsCsv", p.cutoutsCsv)
        .put("coachStyle", p.coachStyle)
        .put("dailyCalories", p.dailyCalories)
        .put("dailyProteinG", p.dailyProteinG)
        .put("dailyWaterMl", p.dailyWaterMl)
        .put("dailyStepsTarget", p.dailyStepsTarget)
        .put("dailySleepHours", p.dailySleepHours)
        .put("weeklyOnPlateDays", p.weeklyOnPlateDays)
        .put("paceKgPerWeek", p.paceKgPerWeek)

    private fun parseProfile(o: JSONObject): HealthCoachProfileEntity {
        val wakeTime = o.optString("wakeTime", "07:00")
        val sleepTime = o.optString("sleepTime", "23:00")
        return HealthCoachProfileEntity(
            id = HealthCoachProfileEntity.SINGLETON_ID,
            onboardingCompleted = o.optBoolean("onboardingCompleted", true),
            name = o.optString("name", "Friend"),
            sex = o.optString("sex", "MALE"),
            age = o.optInt("age", 26),
            heightCm = o.optDouble("heightCm", 172.0),
            startingWeightKg = o.optDouble("startingWeightKg", 80.0),
            currentWeightKg = o.optDouble("currentWeightKg", 80.0),
            targetWeightKg = o.optDouble("targetWeightKg", 70.0),
            durationMonths = o.optInt("durationMonths", 4),
            journeyStartEpochDay = o.optLong("journeyStartEpochDay", 0L),
            dietType = o.optString("dietType", "PURE_VEG"),
            mealPattern = o.optString("mealPattern", "THREE_CLEAN_MEALS"),
            foodEnvironment = o.optString("foodEnvironment", "HOME_COOKED"),
            activityLevel = o.optString("activityLevel", "LIGHT"),
            jointFilter = o.optString("jointFilter", "STANDARD"),
            wakeTime = wakeTime,
            sleepTime = sleepTime,
            wakeMinutes = o.optInt("wakeMinutes", TimeFormat.parseHhMm(wakeTime) ?: TimeFormat.DEFAULT_WAKE_MINUTES),
            sleepMinutes = o.optInt("sleepMinutes", TimeFormat.parseHhMm(sleepTime) ?: TimeFormat.DEFAULT_SLEEP_MINUTES),
            cutoutsCsv = o.optString("cutoutsCsv", ""),
            coachStyle = o.optString("coachStyle", "DIRECT"),
            dailyCalories = o.optInt("dailyCalories", 1800),
            dailyProteinG = o.optInt("dailyProteinG", 100),
            dailyWaterMl = o.optInt("dailyWaterMl", 3000),
            dailyStepsTarget = o.optInt("dailyStepsTarget", 8500),
            dailySleepHours = o.optDouble("dailySleepHours", 7.5),
            weeklyOnPlateDays = o.optInt("weeklyOnPlateDays", 6),
            paceKgPerWeek = o.optDouble("paceKgPerWeek", 0.75),
        )
    }

    private fun logToJson(l: DailyHealthLogEntity) = JSONObject()
        .put("epochDay", l.epochDay).put("stepsCount", l.stepsCount).put("waterMl", l.waterMl)
        .put("breakfastDone", l.breakfastDone).put("lunchDone", l.lunchDone).put("dinnerDone", l.dinnerDone)
        .put("mealNotes", l.mealNotes).put("sleepHours", l.sleepHours).put("workoutDone", l.workoutDone)
        .put("sugarFree", l.sugarFree).put("noJunk", l.noJunk).put("noLateEating", l.noLateEating)
        .put("submittedAt", l.submittedAt ?: JSONObject.NULL).put("moodScore", l.moodScore)
        .put("nightNote", l.nightNote).put("highProteinDone", l.highProteinDone).put("isLocked", l.isLocked)

    private fun parseLog(o: JSONObject) = DailyHealthLogEntity(
        epochDay = o.optLong("epochDay", 0L),
        stepsCount = o.optInt("stepsCount", 0),
        waterMl = o.optInt("waterMl", 0),
        breakfastDone = o.optBoolean("breakfastDone", false),
        lunchDone = o.optBoolean("lunchDone", false),
        dinnerDone = o.optBoolean("dinnerDone", false),
        mealNotes = o.optString("mealNotes", ""),
        sleepHours = o.optDouble("sleepHours", 0.0),
        workoutDone = o.optBoolean("workoutDone", false),
        sugarFree = o.optBoolean("sugarFree", false),
        noJunk = o.optBoolean("noJunk", false),
        noLateEating = o.optBoolean("noLateEating", false),
        submittedAt = if (o.isNull("submittedAt")) null else o.optLong("submittedAt"),
        moodScore = o.optInt("moodScore", 4),
        nightNote = o.optString("nightNote", ""),
        highProteinDone = o.optBoolean("highProteinDone", false),
        isLocked = o.optBoolean("isLocked", false),
    )

    private fun weightToJson(w: WeightEntryEntity) = JSONObject()
        .put("id", w.id).put("weightKg", w.weightKg).put("recordedAt", w.recordedAt).put("createdAt", w.createdAt)

    private fun parseWeight(o: JSONObject) = WeightEntryEntity(
        id = o.optString("id", "w_${System.nanoTime()}"),
        weightKg = o.optDouble("weightKg", 70.0),
        recordedAt = o.optLong("recordedAt", 0L),
        createdAt = o.optLong("createdAt", o.optLong("recordedAt", 0L)),
    )

    private fun workoutTemplateToJson(t: WorkoutTemplateEntity) = JSONObject()
        .put("id", t.id).put("name", t.name).put("category", t.category).put("focus", t.focus)
        .put("description", t.description).put("durationMin", t.durationMin).put("intensity", t.intensity)
        .put("jointSafe", t.jointSafe).put("caloriesApprox", t.caloriesApprox)
        .put("isCustom", t.isCustom).put("createdAt", t.createdAt)

    private fun parseWorkoutTemplate(o: JSONObject) = WorkoutTemplateEntity(
        id = o.optString("id", "w_${System.nanoTime()}"),
        name = o.optString("name", "Routine"),
        category = o.optString("category", "WALKING"),
        focus = o.optString("focus", ""),
        description = o.optString("description", ""),
        durationMin = o.optInt("durationMin", 20),
        intensity = o.optString("intensity", "MODERATE"),
        jointSafe = o.optBoolean("jointSafe", false),
        caloriesApprox = o.optInt("caloriesApprox", 100),
        isCustom = o.optBoolean("isCustom", false),
        createdAt = o.optLong("createdAt", 0L),
    )

    private fun workoutLogToJson(l: WorkoutLogEntity) = JSONObject()
        .put("id", l.id).put("templateId", l.templateId).put("templateName", l.templateName)
        .put("epochDay", l.epochDay).put("startedAt", l.startedAt)
        .put("completedAt", l.completedAt ?: JSONObject.NULL).put("durationSec", l.durationSec)
        .put("exercisesDone", l.exercisesDone).put("swapped", l.swapped)
        .put("notes", l.notes).put("completed", l.completed)

    private fun parseWorkoutLog(o: JSONObject) = WorkoutLogEntity(
        id = o.optString("id", "wl_${System.nanoTime()}"),
        templateId = o.optString("templateId", ""),
        templateName = o.optString("templateName", ""),
        epochDay = o.optLong("epochDay", 0L),
        startedAt = o.optLong("startedAt", 0L),
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
        durationSec = o.optInt("durationSec", 0),
        exercisesDone = o.optString("exercisesDone", ""),
        swapped = o.optBoolean("swapped", false),
        notes = o.optString("notes", ""),
        completed = o.optBoolean("completed", false),
    )

    private fun foodToJson(f: FoodItemEntity) = JSONObject()
        .put("id", f.id).put("name", f.name).put("category", f.category).put("dietType", f.dietType)
        .put("servingLabel", f.servingLabel).put("servingGrams", f.servingGrams)
        .put("calories", f.calories).put("proteinG", f.proteinG).put("carbsG", f.carbsG).put("fatG", f.fatG)
        .put("isCustom", f.isCustom).put("createdAt", f.createdAt)

    private fun parseFood(o: JSONObject) = FoodItemEntity(
        id = o.optString("id", "food_${System.nanoTime()}"),
        name = o.optString("name", "Food"),
        category = o.optString("category", "Custom"),
        dietType = o.optString("dietType", "ALL"),
        servingLabel = o.optString("servingLabel", "1 serving"),
        servingGrams = o.optDouble("servingGrams", 100.0),
        calories = o.optInt("calories", 0),
        proteinG = o.optDouble("proteinG", 0.0),
        carbsG = o.optDouble("carbsG", 0.0),
        fatG = o.optDouble("fatG", 0.0),
        isCustom = o.optBoolean("isCustom", false),
        createdAt = o.optLong("createdAt", 0L),
    )

    private fun mealToJson(m: MealEntryEntity) = JSONObject()
        .put("id", m.id).put("epochDay", m.epochDay).put("mealSlot", m.mealSlot)
        .put("foodItemId", m.foodItemId ?: JSONObject.NULL).put("foodName", m.foodName)
        .put("servingLabel", m.servingLabel).put("servings", m.servings)
        .put("calories", m.calories).put("proteinG", m.proteinG).put("carbsG", m.carbsG)
        .put("fatG", m.fatG).put("createdAt", m.createdAt)

    private fun parseMeal(o: JSONObject) = MealEntryEntity(
        id = o.optString("id", "me_${System.nanoTime()}"),
        epochDay = o.optLong("epochDay", 0L),
        mealSlot = o.optInt("mealSlot", 1),
        foodItemId = if (o.isNull("foodItemId")) null else o.optString("foodItemId"),
        foodName = o.optString("foodName", "Meal"),
        servingLabel = o.optString("servingLabel", "1 serving"),
        servings = o.optDouble("servings", 1.0),
        calories = o.optInt("calories", 0),
        proteinG = o.optDouble("proteinG", 0.0),
        carbsG = o.optDouble("carbsG", 0.0),
        fatG = o.optDouble("fatG", 0.0),
        createdAt = o.optLong("createdAt", 0L),
    )

    private fun streakToJson(s: HabitStreakEntity) = JSONObject()
        .put("weekStartEpochDay", s.weekStartEpochDay).put("onPlateDays", s.onPlateDays)
        .put("targetDays", s.targetDays).put("achieved", s.achieved).put("updatedAt", s.updatedAt)

    private fun parseStreak(o: JSONObject) = HabitStreakEntity(
        weekStartEpochDay = o.optLong("weekStartEpochDay", 0L),
        onPlateDays = o.optInt("onPlateDays", 0),
        targetDays = o.optInt("targetDays", 6),
        achieved = o.optBoolean("achieved", false),
        updatedAt = o.optLong("updatedAt", 0L),
    )

    private fun reviewToJson(r: WeeklyReviewEntity) = JSONObject()
        .put("weekStartEpochDay", r.weekStartEpochDay).put("avgWeightKg", r.avgWeightKg)
        .put("minWeightKg", r.minWeightKg).put("maxWeightKg", r.maxWeightKg)
        .put("weeklyPaceKg", r.weeklyPaceKg).put("onPlateDays", r.onPlateDays)
        .put("avgSleepHours", r.avgSleepHours).put("avgSteps", r.avgSteps)
        .put("avgAdherence", r.avgAdherence).put("notes", r.notes).put("generatedAt", r.generatedAt)

    private fun parseReview(o: JSONObject) = WeeklyReviewEntity(
        weekStartEpochDay = o.optLong("weekStartEpochDay", 0L),
        avgWeightKg = o.optDouble("avgWeightKg", 0.0),
        minWeightKg = o.optDouble("minWeightKg", 0.0),
        maxWeightKg = o.optDouble("maxWeightKg", 0.0),
        weeklyPaceKg = o.optDouble("weeklyPaceKg", 0.0),
        onPlateDays = o.optInt("onPlateDays", 0),
        avgSleepHours = o.optDouble("avgSleepHours", 0.0),
        avgSteps = o.optInt("avgSteps", 0),
        avgAdherence = o.optDouble("avgAdherence", 0.0),
        notes = o.optString("notes", ""),
        generatedAt = o.optLong("generatedAt", 0L),
    )

    private fun coachMessageToJson(m: CoachMessageEntity) = JSONObject()
        .put("id", m.id).put("role", m.role).put("text", m.text)
        .put("intent", m.intent).put("createdAt", m.createdAt)

    private fun parseCoachMessage(o: JSONObject) = CoachMessageEntity(
        id = o.optString("id", "cm_${System.nanoTime()}"),
        role = o.optString("role", "COACH"),
        text = o.optString("text", ""),
        intent = o.optString("intent", ""),
        createdAt = o.optLong("createdAt", 0L),
    )

    private fun planBlockToJson(b: DailyPlanBlockEntity) = JSONObject()
        .put("id", b.id).put("epochDay", b.epochDay).put("title", b.title)
        .put("startMinutes", b.startMinutes).put("durationMin", b.durationMin)
        .put("category", b.category).put("done", b.done).put("note", b.note)
        .put("createdAt", b.createdAt)

    private fun parsePlanBlock(o: JSONObject) = DailyPlanBlockEntity(
        id = o.optString("id", "pb_${System.nanoTime()}"),
        epochDay = o.optLong("epochDay", 0L),
        title = o.optString("title", ""),
        startMinutes = o.optInt("startMinutes", 0),
        durationMin = o.optInt("durationMin", 30),
        category = o.optString("category", "GENERAL"),
        done = o.optBoolean("done", false),
        note = o.optString("note", ""),
        createdAt = o.optLong("createdAt", 0L),
    )

    private fun parseGoal(o: JSONObject) = GoalEntity(
        id = o.optString("id", "g_${System.nanoTime()}"),
        pillar = o.optString("pillar", "HEALTH"),
        templateId = o.optString("templateId", "WEIGHT_LOSS"),
        title = o.optString("title", "Goal"),
        why = o.optString("why", ""),
        unit = o.optString("unit", "kg"),
        startValue = o.optDouble("startValue", 0.0),
        currentValue = o.optDouble("currentValue", 0.0),
        targetValue = o.optDouble("targetValue", 0.0),
        gp = o.optInt("gp", 0),
        targetGp = o.optInt("targetGp", 100),
        targetEpochDay = o.optLong("targetEpochDay", 0L),
        createdEpochDay = o.optLong("createdEpochDay", 0L),
        status = o.optString("status", "ACTIVE"),
    )

    private fun parseTask(o: JSONObject) = TaskEntity(
        id = o.optString("id", "t_${System.nanoTime()}"),
        goalId = o.optString("goalId", ""),
        title = o.optString("title", "Task"),
        why = o.optString("why", ""),
        gpReward = o.optInt("gpReward", 0),
        metricDelta = o.optDouble("metricDelta", 0.0),
        durationMin = o.optInt("durationMin", 10),
        energy = o.optString("energy", "STEADY"),
        status = o.optString("status", "PENDING"),
        plannedEpochDay = o.optLong("plannedEpochDay", 0L),
        lastCompletedEpochDay = if (o.isNull("lastCompletedEpochDay")) null else o.optLong("lastCompletedEpochDay"),
        createdAt = o.optLong("createdAt", 0L),
    )
}
