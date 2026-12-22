package com.steffy.reclaim.data.reclaim

import androidx.room.withTransaction
import com.steffy.reclaim.database.AppMetaEntity
import com.steffy.reclaim.database.GoalEntity
import com.steffy.reclaim.database.MirrorEntryEntity
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.database.TaskEntity
import com.steffy.reclaim.database.WeightEntryEntity
import com.steffy.reclaim.database.XpEventEntity
import com.steffy.reclaim.domain.AppMeta
import com.steffy.reclaim.domain.EnergyLevel
import com.steffy.reclaim.domain.GeneratedPlan
import com.steffy.reclaim.domain.Goal
import com.steffy.reclaim.domain.GoalStatus
import com.steffy.reclaim.domain.MentorTone
import com.steffy.reclaim.domain.MirrorAnswer
import com.steffy.reclaim.domain.MirrorEntry
import com.steffy.reclaim.domain.Pillar
import com.steffy.reclaim.domain.PlanTemplateId
import com.steffy.reclaim.domain.ReclaimTask
import com.steffy.reclaim.domain.TaskStatus
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.domain.XpEvent
import com.steffy.reclaim.weight.WeightTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToLong

interface ReclaimRepository {
    fun observeGoals(): Flow<List<Goal>>
    fun observeTasks(): Flow<List<ReclaimTask>>
    fun observeXpEvents(): Flow<List<XpEvent>>
    fun observeMirrorForDay(epochDay: Long): Flow<MirrorEntry?>
    fun observeMeta(): Flow<AppMeta?>

    suspend fun ensureInitialized(todayEpochDay: Long)
    suspend fun completeTask(taskId: String, todayEpochDay: Long): Boolean
    suspend fun undoTask(taskId: String): Boolean
    suspend fun markTaskMissed(taskId: String)
    suspend fun shrinkTask(taskId: String)
    suspend fun moveTaskToTomorrow(taskId: String, todayEpochDay: Long)
    suspend fun addTask(
        goalId: String,
        title: String,
        why: String,
        gpReward: Int,
        metricDelta: Double,
        durationMin: Int,
        energy: EnergyLevel,
        plannedEpochDay: Long,
    )
    suspend fun applyPlan(plan: GeneratedPlan, addTasksToToday: Boolean, todayEpochDay: Long)
    suspend fun logGoalMetric(goalId: String, newValue: Double, todayEpochDay: Long): Boolean
    suspend fun syncHealthWeightFromTracker(weightKg: Double)
    suspend fun togglePauseGoal(goalId: String)
    suspend fun deleteGoal(goalId: String)
    suspend fun saveMirror(epochDay: Long, answer: MirrorAnswer, note: String): Boolean
    suspend fun resolveComeback(reason: String, anchorTaskId: String?, todayEpochDay: Long)
    suspend fun simulateAbsence(daysAway: Long, todayEpochDay: Long)
    suspend fun updatePreferences(
        tone: MentorTone? = null,
        theme: ThemeMode? = null,
        dailyCapacityMin: Int? = null,
        bufferPercent: Int? = null,
        zeroDayActive: Boolean? = null,
    )
    suspend fun exportAsJson(): String
}

class RoomReclaimRepository(
    private val database: ReclaimDatabase,
) : ReclaimRepository {
    private val goalDao = database.goalDao()
    private val taskDao = database.taskDao()
    private val xpEventDao = database.xpEventDao()
    private val mirrorDao = database.mirrorDao()
    private val metaDao = database.appMetaDao()
    private val weightDao = database.weightDao()
    private val profileDao = database.profileDao()

    override fun observeGoals(): Flow<List<Goal>> =
        goalDao.observeAll().map { list -> list.map(GoalEntity::toDomain) }

    override fun observeTasks(): Flow<List<ReclaimTask>> =
        taskDao.observeAll().map { list -> list.map(TaskEntity::toDomain) }

    override fun observeXpEvents(): Flow<List<XpEvent>> =
        xpEventDao.observeAll().map { list -> list.map(XpEventEntity::toDomain) }

    override fun observeMirrorForDay(epochDay: Long): Flow<MirrorEntry?> =
        mirrorDao.observeForDay(epochDay).map { it?.toDomain() }

    override fun observeMeta(): Flow<AppMeta?> =
        metaDao.observe().map { it?.toDomain() }

    override suspend fun ensureInitialized(todayEpochDay: Long) {
        database.withTransaction {
            val existing = metaDao.load()
            if (existing == null) {
                metaDao.insertIfMissing(
                    AppMetaEntity(
                        id = AppMetaEntity.SINGLETON_ID,
                        lastActiveEpochDay = todayEpochDay,
                        dailyCapacityMin = 120,
                        bufferPercent = 20,
                        mentorTone = MentorTone.BALANCED.name,
                        themeMode = ThemeMode.DAYLIGHT.name,
                        zeroDayActive = false,
                        comebackAnchorTaskId = null,
                        daysShownUp = 1,
                        seeded = true,
                    ),
                )
                seedStarterWorkspace(todayEpochDay)
            } else if (!existing.seeded && goalDao.loadAll().isEmpty()) {
                seedStarterWorkspace(todayEpochDay)
                metaDao.upsert(existing.copy(seeded = true))
            }
        }
    }

    private suspend fun seedStarterWorkspace(today: Long) {
        val now = System.currentTimeMillis()
        val gLife = GoalEntity(
            id = "goal_life_1",
            pillar = Pillar.LIFE.name,
            templateId = PlanTemplateId.JOB_SEARCH.name,
            title = "Rebuild career & daily order",
            why = "One honest application and one clean step every day.",
            unit = "apps",
            startValue = 0.0,
            currentValue = 3.0,
            targetValue = 30.0,
            gp = 65,
            targetGp = 300,
            targetEpochDay = today + 54,
            createdEpochDay = today - 6,
            status = GoalStatus.ACTIVE.name,
        )
        val gHealth = GoalEntity(
            id = "goal_health_1",
            pillar = Pillar.HEALTH.name,
            templateId = PlanTemplateId.WEIGHT_LOSS.name,
            title = "Rebuild my health",
            why = "Steady energy and movement without extreme pressure.",
            unit = "kg",
            startValue = 78.0,
            currentValue = 76.8,
            targetValue = 70.0,
            gp = 55,
            targetGp = 240,
            targetEpochDay = today + 84,
            createdEpochDay = today - 6,
            status = GoalStatus.ACTIVE.name,
        )
        val gMoney = GoalEntity(
            id = "goal_money_1",
            pillar = Pillar.MONEY.name,
            templateId = PlanTemplateId.EMERGENCY_BUFFER.name,
            title = "First ₹10,000 safety buffer",
            why = "Protect calm margin by building step by step.",
            unit = "₹",
            startValue = 0.0,
            currentValue = 1000.0,
            targetValue = 10000.0,
            gp = 35,
            targetGp = 200,
            targetEpochDay = today + 110,
            createdEpochDay = today - 6,
            status = GoalStatus.ACTIVE.name,
        )
        val gRel = GoalEntity(
            id = "goal_rel_1",
            pillar = Pillar.RELATIONSHIPS.name,
            templateId = PlanTemplateId.RELATIONSHIPS.name,
            title = "Show up for people who matter",
            why = "Stay connected honestly even during hard weeks.",
            unit = "moments",
            startValue = 0.0,
            currentValue = 2.0,
            targetValue = 20.0,
            gp = 30,
            targetGp = 180,
            targetEpochDay = today + 42,
            createdEpochDay = today - 6,
            status = GoalStatus.ACTIVE.name,
        )
        goalDao.upsertAll(listOf(gLife, gHealth, gMoney, gRel))

        val tasks = listOf(
            TaskEntity(
                id = "task_life_1",
                goalId = gLife.id,
                title = "Send 1 tailored job application",
                why = "Moves you straight from stuck to active.",
                gpReward = 25,
                metricDelta = 1.0,
                durationMin = 25,
                energy = EnergyLevel.STEADY.name,
                status = TaskStatus.PENDING.name,
                plannedEpochDay = today,
                lastCompletedEpochDay = null,
                createdAt = now,
            ),
            TaskEntity(
                id = "task_health_1",
                goalId = gHealth.id,
                title = "20-min brisk walk + drink water",
                why = "Your body carries your mind. Move first.",
                gpReward = 20,
                metricDelta = 0.0,
                durationMin = 20,
                energy = EnergyLevel.LOW.name,
                status = TaskStatus.PENDING.name,
                plannedEpochDay = today,
                lastCompletedEpochDay = null,
                createdAt = now + 1,
            ),
            TaskEntity(
                id = "task_money_1",
                goalId = gMoney.id,
                title = "Spend ₹0 on extras & log expenses",
                why = "Every saved rupee buys breathing room.",
                gpReward = 20,
                metricDelta = 250.0,
                durationMin = 10,
                energy = EnergyLevel.LOW.name,
                status = TaskStatus.PENDING.name,
                plannedEpochDay = today,
                lastCompletedEpochDay = null,
                createdAt = now + 2,
            ),
            TaskEntity(
                id = "task_rel_1",
                goalId = gRel.id,
                title = "Send 1 honest check-in message",
                why = "Small presence builds real trust.",
                gpReward = 15,
                metricDelta = 1.0,
                durationMin = 10,
                energy = EnergyLevel.LOW.name,
                status = TaskStatus.PENDING.name,
                plannedEpochDay = today,
                lastCompletedEpochDay = null,
                createdAt = now + 3,
            ),
        )
        taskDao.upsertAll(tasks)

        // Append-only starter history so Insights chart immediately looks alive.
        val seedEvents = listOf(
            XpEventEntity("xp_s1", "seed:day-5", "PLAN", gLife.id, 20, "Started Life rebuild plan", today - 5, now - 500_000),
            XpEventEntity("xp_s2", "seed:day-4", "TASK", gHealth.id, 25, "Completed baseline walk", today - 4, now - 400_000),
            XpEventEntity("xp_s3", "seed:day-3", "TASK", gMoney.id, 15, "Mapped monthly spending", today - 3, now - 300_000),
            XpEventEntity("xp_s4", "seed:day-2", "TASK", gLife.id, 30, "Sent first job applications", today - 2, now - 200_000),
            XpEventEntity("xp_s5", "seed:day-1", "TASK", gRel.id, 20, "Called family honestly", today - 1, now - 100_000),
        )
        seedEvents.forEach { xpEventDao.insertOnce(it) }
    }

    override suspend fun completeTask(taskId: String, todayEpochDay: Long): Boolean = database.withTransaction {
        val task = taskDao.loadById(taskId) ?: return@withTransaction false
        if (task.status == TaskStatus.DONE.name) return@withTransaction false

        taskDao.update(
            task.copy(
                status = TaskStatus.DONE.name,
                lastCompletedEpochDay = todayEpochDay,
            ),
        )
        val goal = goalDao.loadById(task.goalId)
        if (goal != null) {
            val nextValue = adjustMetric(goal, task.metricDelta, add = true)
            goalDao.update(goal.copy(gp = goal.gp + task.gpReward, currentValue = nextValue))
        }

        // Append-only idempotent XP: duplicate completions on same task/day never stack.
        val inserted = xpEventDao.insertOnce(
            XpEventEntity(
                id = UUID.randomUUID().toString(),
                eventKey = "task:${task.id}:day:$todayEpochDay",
                sourceType = "TASK",
                sourceId = task.id,
                points = task.gpReward,
                label = "Completed: ${task.title}",
                epochDay = todayEpochDay,
                createdAt = System.currentTimeMillis(),
            ),
        ) != -1L

        val meta = metaDao.load()
        if (meta != null && meta.lastActiveEpochDay < todayEpochDay) {
            metaDao.upsert(meta.copy(lastActiveEpochDay = todayEpochDay, daysShownUp = meta.daysShownUp + 1))
        }
        inserted
    }

    override suspend fun undoTask(taskId: String): Boolean = database.withTransaction {
        val task = taskDao.loadById(taskId) ?: return@withTransaction false
        if (task.status != TaskStatus.DONE.name) return@withTransaction false

        taskDao.update(task.copy(status = TaskStatus.PENDING.name))
        // Revert linked Goal GP & metric so Goal bars remain truthful; NEVER delete XP!
        val goal = goalDao.loadById(task.goalId)
        if (goal != null) {
            val nextValue = adjustMetric(goal, task.metricDelta, add = false)
            goalDao.update(
                goal.copy(
                    gp = (goal.gp - task.gpReward).coerceAtLeast(0),
                    currentValue = nextValue,
                ),
            )
        }
        true
    }

    override suspend fun markTaskMissed(taskId: String) {
        database.withTransaction {
            val task = taskDao.loadById(taskId) ?: return@withTransaction
            taskDao.update(task.copy(status = TaskStatus.MISSED.name))
        }
    }

    override suspend fun shrinkTask(taskId: String) {
        database.withTransaction {
            val task = taskDao.loadById(taskId) ?: return@withTransaction
            taskDao.update(task.copy(durationMin = 10, energy = EnergyLevel.LOW.name))
        }
    }

    override suspend fun moveTaskToTomorrow(taskId: String, todayEpochDay: Long) {
        database.withTransaction {
            val task = taskDao.loadById(taskId) ?: return@withTransaction
            taskDao.update(
                task.copy(
                    plannedEpochDay = todayEpochDay + 1L,
                    status = TaskStatus.PENDING.name,
                ),
            )
        }
    }

    override suspend fun addTask(
        goalId: String,
        title: String,
        why: String,
        gpReward: Int,
        metricDelta: Double,
        durationMin: Int,
        energy: EnergyLevel,
        plannedEpochDay: Long,
    ) {
        taskDao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                goalId = goalId,
                title = title.trim(),
                why = why.trim().ifBlank { "Linked directly to your goal." },
                gpReward = gpReward.coerceIn(5, 100),
                metricDelta = metricDelta.coerceAtLeast(0.0),
                durationMin = durationMin.coerceIn(5, 180),
                energy = energy.name,
                status = TaskStatus.PENDING.name,
                plannedEpochDay = plannedEpochDay,
                lastCompletedEpochDay = null,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun applyPlan(plan: GeneratedPlan, addTasksToToday: Boolean, todayEpochDay: Long) {
        database.withTransaction {
            goalDao.upsert(plan.goal.toEntity())
            if (addTasksToToday) {
                taskDao.upsertAll(plan.starterTasks.map { it.copy(plannedEpochDay = todayEpochDay).toEntity() })
            }
            xpEventDao.insertOnce(
                XpEventEntity(
                    id = UUID.randomUUID().toString(),
                    eventKey = "plan:${plan.goal.id}:created",
                    sourceType = "PLAN",
                    sourceId = plan.goal.id,
                    points = 15,
                    label = "Created plan: ${plan.goal.title}",
                    epochDay = todayEpochDay,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun logGoalMetric(goalId: String, newValue: Double, todayEpochDay: Long): Boolean =
        database.withTransaction {
            val goal = goalDao.loadById(goalId) ?: return@withTransaction false
            val awarded = xpEventDao.insertOnce(
                XpEventEntity(
                    id = UUID.randomUUID().toString(),
                    eventKey = "metric:${goal.id}:day:$todayEpochDay",
                    sourceType = "METRIC",
                    sourceId = goal.id,
                    points = 10,
                    label = "Check-in: ${goal.title}",
                    epochDay = todayEpochDay,
                    createdAt = System.currentTimeMillis(),
                ),
            ) != -1L
            goalDao.update(
                goal.copy(
                    currentValue = roundMetric(goal.unit, newValue),
                    gp = if (awarded) goal.gp + 10 else goal.gp,
                ),
            )
            // Keep Weight Tracker and Profile in sync when logging kg on a Health goal.
            if (goal.unit == "kg" && newValue in 1.0..500.0) {
                val now = System.currentTimeMillis()
                val window = WeightTime.localDayWindow(now)
                val todayEntry = weightDao.loadForLocalDay(window.startInclusive, window.endExclusive)
                if (todayEntry != null) {
                    weightDao.update(todayEntry.copy(weightKg = roundMetric("kg", newValue), recordedAt = now))
                } else {
                    weightDao.insert(
                        WeightEntryEntity(
                            id = UUID.randomUUID().toString(),
                            weightKg = roundMetric("kg", newValue),
                            recordedAt = now,
                            createdAt = now,
                        ),
                    )
                }
                profileDao.loadProfile()?.let { profile ->
                    profileDao.saveProfile(profile.copy(currentWeightKg = roundMetric("kg", newValue)))
                }
            }
            awarded
        }

    override suspend fun syncHealthWeightFromTracker(weightKg: Double) {
        if (!weightKg.isFinite() || weightKg !in 1.0..500.0) return
        val rounded = roundMetric("kg", weightKg)
        database.withTransaction {
            goalDao.loadAll()
                .filter { it.pillar == Pillar.HEALTH.name && it.unit == "kg" }
                .forEach { goal ->
                    if (goal.currentValue != rounded) {
                        goalDao.update(goal.copy(currentValue = rounded))
                    }
                }
        }
    }

    override suspend fun togglePauseGoal(goalId: String) {
        database.withTransaction {
            val goal = goalDao.loadById(goalId) ?: return@withTransaction
            val nextStatus = if (goal.status == GoalStatus.PAUSED.name) {
                GoalStatus.ACTIVE.name
            } else {
                GoalStatus.PAUSED.name
            }
            goalDao.update(goal.copy(status = nextStatus))
        }
    }

    override suspend fun deleteGoal(goalId: String) {
        database.withTransaction {
            goalDao.deleteById(goalId)
        }
    }

    override suspend fun saveMirror(epochDay: Long, answer: MirrorAnswer, note: String): Boolean =
        database.withTransaction {
            mirrorDao.upsert(
                MirrorEntryEntity(
                    epochDay = epochDay,
                    answer = answer.name,
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            xpEventDao.insertOnce(
                XpEventEntity(
                    id = UUID.randomUUID().toString(),
                    eventKey = "mirror:day:$epochDay",
                    sourceType = "MIRROR",
                    sourceId = epochDay.toString(),
                    points = 15,
                    label = "Evening Mirror: ${answer.label}",
                    epochDay = epochDay,
                    createdAt = System.currentTimeMillis(),
                ),
            ) != -1L
        }

    override suspend fun resolveComeback(reason: String, anchorTaskId: String?, todayEpochDay: Long) {
        database.withTransaction {
            val meta = metaDao.load() ?: return@withTransaction
            if (anchorTaskId != null) {
                val anchor = taskDao.loadById(anchorTaskId)
                if (anchor != null) {
                    taskDao.update(
                        anchor.copy(
                            plannedEpochDay = todayEpochDay,
                            status = TaskStatus.PENDING.name,
                            durationMin = anchor.durationMin.coerceAtMost(15),
                            energy = EnergyLevel.LOW.name,
                        ),
                    )
                }
            }
            metaDao.upsert(
                meta.copy(
                    lastActiveEpochDay = todayEpochDay,
                    zeroDayActive = true,
                    comebackAnchorTaskId = anchorTaskId,
                    daysShownUp = meta.daysShownUp + 1,
                ),
            )
            xpEventDao.insertOnce(
                XpEventEntity(
                    id = UUID.randomUUID().toString(),
                    eventKey = "comeback:day:$todayEpochDay",
                    sourceType = "COMEBACK",
                    sourceId = reason,
                    points = 10,
                    label = "Returned gently ($reason)",
                    epochDay = todayEpochDay,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun simulateAbsence(daysAway: Long, todayEpochDay: Long) {
        database.withTransaction {
            val meta = metaDao.load() ?: return@withTransaction
            metaDao.upsert(meta.copy(lastActiveEpochDay = todayEpochDay - daysAway.coerceAtLeast(2L)))
        }
    }

    override suspend fun updatePreferences(
        tone: MentorTone?,
        theme: ThemeMode?,
        dailyCapacityMin: Int?,
        bufferPercent: Int?,
        zeroDayActive: Boolean?,
    ) {
        database.withTransaction {
            val meta = metaDao.load() ?: return@withTransaction
            metaDao.upsert(
                meta.copy(
                    mentorTone = tone?.name ?: meta.mentorTone,
                    themeMode = theme?.name ?: meta.themeMode,
                    dailyCapacityMin = dailyCapacityMin?.coerceIn(30, 360) ?: meta.dailyCapacityMin,
                    bufferPercent = bufferPercent?.coerceIn(10, 40) ?: meta.bufferPercent,
                    zeroDayActive = zeroDayActive ?: meta.zeroDayActive,
                ),
            )
        }
    }

    override suspend fun exportAsJson(): String = database.withTransaction {
        val root = JSONObject()
        root.put("schemaVersion", 3)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val goalsJson = JSONArray()
        goalDao.loadAll().forEach { g ->
            goalsJson.put(
                JSONObject()
                    .put("id", g.id)
                    .put("pillar", g.pillar)
                    .put("title", g.title)
                    .put("gp", g.gp)
                    .put("currentValue", g.currentValue)
                    .put("targetValue", g.targetValue)
                    .put("unit", g.unit),
            )
        }
        root.put("goals", goalsJson)

        val tasksJson = JSONArray()
        taskDao.loadAll().forEach { t ->
            tasksJson.put(
                JSONObject()
                    .put("id", t.id)
                    .put("goalId", t.goalId)
                    .put("title", t.title)
                    .put("gpReward", t.gpReward)
                    .put("status", t.status)
                    .put("plannedEpochDay", t.plannedEpochDay),
            )
        }
        root.put("tasks", tasksJson)

        val xpJson = JSONArray()
        xpEventDao.loadAll().forEach { e ->
            xpJson.put(
                JSONObject()
                    .put("eventKey", e.eventKey)
                    .put("sourceType", e.sourceType)
                    .put("points", e.points)
                    .put("label", e.label)
                    .put("epochDay", e.epochDay),
            )
        }
        root.put("xpEvents", xpJson)

        val mirrorJson = JSONArray()
        mirrorDao.loadAll().forEach { m ->
            mirrorJson.put(
                JSONObject()
                    .put("epochDay", m.epochDay)
                    .put("answer", m.answer)
                    .put("note", m.note)
                    .put("updatedAt", m.updatedAt),
            )
        }
        root.put("mirrorEntries", mirrorJson)

        val weightsJson = JSONArray()
        weightDao.loadHistory().forEach { w ->
            weightsJson.put(
                JSONObject()
                    .put("id", w.id)
                    .put("weightKg", w.weightKg)
                    .put("recordedAt", w.recordedAt),
            )
        }
        root.put("weightEntries", weightsJson)

        metaDao.load()?.let { meta ->
            root.put(
                "meta",
                JSONObject()
                    .put("lastActiveEpochDay", meta.lastActiveEpochDay)
                    .put("dailyCapacityMin", meta.dailyCapacityMin)
                    .put("bufferPercent", meta.bufferPercent)
                    .put("mentorTone", meta.mentorTone)
                    .put("themeMode", meta.themeMode)
                    .put("daysShownUp", meta.daysShownUp),
            )
        }
        root.toString(2)
    }

    private fun roundMetric(unit: String, value: Double): Double =
        if (unit == "kg") (value * 10.0).roundToLong() / 10.0 else value.coerceAtLeast(0.0)

    private fun adjustMetric(goal: GoalEntity, delta: Double, add: Boolean): Double {
        if (delta == 0.0) return goal.currentValue
        val signed = if (add) delta else -delta
        return roundMetric(goal.unit, (goal.currentValue + signed).coerceAtLeast(0.0))
    }
}

private fun GoalEntity.toDomain() = Goal(
    id = id,
    pillar = Pillar.entries.firstOrNull { it.name == pillar } ?: Pillar.LIFE,
    templateId = templateId,
    title = title,
    why = why,
    unit = unit,
    startValue = startValue,
    currentValue = currentValue,
    targetValue = targetValue,
    gp = gp,
    targetGp = targetGp,
    targetEpochDay = targetEpochDay,
    createdEpochDay = createdEpochDay,
    status = GoalStatus.entries.firstOrNull { it.name == status } ?: GoalStatus.ACTIVE,
)

private fun Goal.toEntity() = GoalEntity(
    id = id,
    pillar = pillar.name,
    templateId = templateId,
    title = title,
    why = why,
    unit = unit,
    startValue = startValue,
    currentValue = currentValue,
    targetValue = targetValue,
    gp = gp,
    targetGp = targetGp,
    targetEpochDay = targetEpochDay,
    createdEpochDay = createdEpochDay,
    status = status.name,
)

private fun TaskEntity.toDomain() = ReclaimTask(
    id = id,
    goalId = goalId,
    title = title,
    why = why,
    gpReward = gpReward,
    metricDelta = metricDelta,
    durationMin = durationMin,
    energy = EnergyLevel.entries.firstOrNull { it.name == energy } ?: EnergyLevel.STEADY,
    status = TaskStatus.entries.firstOrNull { it.name == status } ?: TaskStatus.PENDING,
    plannedEpochDay = plannedEpochDay,
    lastCompletedEpochDay = lastCompletedEpochDay,
    createdAt = createdAt,
)

private fun ReclaimTask.toEntity() = TaskEntity(
    id = id,
    goalId = goalId,
    title = title,
    why = why,
    gpReward = gpReward,
    metricDelta = metricDelta,
    durationMin = durationMin,
    energy = energy.name,
    status = status.name,
    plannedEpochDay = plannedEpochDay,
    lastCompletedEpochDay = lastCompletedEpochDay,
    createdAt = createdAt,
)

private fun XpEventEntity.toDomain() = XpEvent(
    id = id,
    eventKey = eventKey,
    sourceType = sourceType,
    sourceId = sourceId,
    points = points,
    label = label,
    epochDay = epochDay,
    createdAt = createdAt,
)

private fun MirrorEntryEntity.toDomain() = MirrorEntry(
    epochDay = epochDay,
    answer = MirrorAnswer.entries.firstOrNull { it.name == answer } ?: MirrorAnswer.PARTLY,
    note = note,
    updatedAt = updatedAt,
)

private fun AppMetaEntity.toDomain() = AppMeta(
    lastActiveEpochDay = lastActiveEpochDay,
    dailyCapacityMin = dailyCapacityMin,
    bufferPercent = bufferPercent,
    mentorTone = MentorTone.entries.firstOrNull { it.name == mentorTone } ?: MentorTone.BALANCED,
    themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.DAYLIGHT,
    zeroDayActive = zeroDayActive,
    comebackAnchorTaskId = comebackAnchorTaskId,
    daysShownUp = daysShownUp,
    seeded = seeded,
)
