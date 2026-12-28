package com.steffy.reclaim.data.workout

import android.content.Context
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.database.WorkoutLogEntity
import com.steffy.reclaim.database.WorkoutTemplateEntity
import com.steffy.reclaim.domain.WorkoutCategory
import com.steffy.reclaim.domain.WorkoutEngine
import com.steffy.reclaim.domain.WorkoutIntensity
import com.steffy.reclaim.domain.WorkoutLog
import com.steffy.reclaim.domain.WorkoutTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

interface WorkoutRepository {
    fun observeTemplates(): Flow<List<WorkoutTemplate>>
    fun observeLogsForDay(epochDay: Long): Flow<List<WorkoutLog>>

    suspend fun ensureCatalogSeeded()
    suspend fun loadTemplate(id: String): WorkoutTemplate?
    suspend fun loadRecentLogs(limit: Int = 30): List<WorkoutLog>
    suspend fun saveLog(log: WorkoutLog)
    suspend fun addCustomTemplate(name: String, category: WorkoutCategory, durationMin: Int, focus: String): WorkoutTemplate
}

class RoomWorkoutRepository(
    private val database: ReclaimDatabase,
    private val context: Context? = null,
) : WorkoutRepository {
    private val dao = database.workoutDao()

    override fun observeTemplates(): Flow<List<WorkoutTemplate>> =
        dao.observeTemplates().map { list -> list.map { it.toDomain() } }

    override fun observeLogsForDay(epochDay: Long): Flow<List<WorkoutLog>> =
        dao.observeLogsForDay(epochDay).map { list -> list.map { it.toDomain() } }

    override suspend fun ensureCatalogSeeded() {
        val existing = dao.loadTemplates()
        if (existing.isNotEmpty()) return
        val seeded = loadCatalogFromAssets().map { item ->
            WorkoutTemplateEntity(
                id = item.id,
                name = item.name,
                category = item.category.name,
                focus = item.focus,
                description = item.description,
                durationMin = item.durationMin,
                intensity = item.intensity.name,
                jointSafe = item.jointSafe,
                caloriesApprox = item.caloriesApprox,
                isCustom = false,
                createdAt = 0L,
            )
        }
        dao.insertTemplates(seeded)
    }

    override suspend fun loadTemplate(id: String): WorkoutTemplate? = dao.loadTemplate(id)?.toDomain()

    override suspend fun loadRecentLogs(limit: Int): List<WorkoutLog> =
        dao.loadRecentLogs(limit).map { it.toDomain() }

    override suspend fun saveLog(log: WorkoutLog) {
        dao.upsertLog(
            WorkoutLogEntity(
                id = log.id,
                templateId = log.templateId,
                templateName = log.templateName,
                epochDay = log.epochDay,
                startedAt = log.startedAt,
                completedAt = log.completedAt,
                durationSec = log.durationSec,
                exercisesDone = log.exercisesDone,
                swapped = log.swapped,
                notes = log.notes,
                completed = log.completed,
            ),
        )
    }

    override suspend fun addCustomTemplate(
        name: String,
        category: WorkoutCategory,
        durationMin: Int,
        focus: String,
    ): WorkoutTemplate {
        val entity = WorkoutTemplateEntity(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim().take(60).ifEmpty { "My Routine" },
            category = category.name,
            focus = focus.trim().take(80).ifEmpty { "Custom routine" },
            description = "Custom routine created on this device.",
            durationMin = durationMin.coerceIn(5, 120),
            intensity = WorkoutIntensity.GENTLE.name,
            jointSafe = true,
            caloriesApprox = WorkoutEngine.calorieEstimate(durationMin.coerceIn(5, 120), WorkoutIntensity.GENTLE),
            isCustom = true,
            createdAt = System.currentTimeMillis(),
        )
        dao.upsertTemplate(entity)
        return entity.toDomain()
    }

    private fun loadCatalogFromAssets(): List<WorkoutTemplate> {
        val assetManager = context?.assets ?: return emptyList()
        val raw = runCatching {
            assetManager.open("catalogs/workouts_v1.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val items = runCatching { JSONObject(raw).getJSONArray("items") }.getOrNull() ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            val obj = items.optJSONObject(index) ?: return@mapNotNull null
            WorkoutTemplate(
                id = obj.optString("id"),
                name = obj.optString("name"),
                category = categoryOf(obj.optString("category")),
                focus = obj.optString("focus"),
                description = obj.optString("description"),
                durationMin = obj.optInt("durationMin", 20),
                intensity = intensityOf(obj.optString("intensity")),
                jointSafe = obj.optBoolean("jointSafe", false),
                caloriesApprox = obj.optInt("caloriesApprox", 100),
            )
        }
    }

    private fun categoryOf(raw: String): WorkoutCategory =
        WorkoutCategory.entries.firstOrNull { it.name == raw } ?: WorkoutCategory.WALKING

    private fun intensityOf(raw: String): WorkoutIntensity =
        WorkoutIntensity.entries.firstOrNull { it.name == raw } ?: WorkoutIntensity.MODERATE
}

private fun WorkoutTemplateEntity.toDomain() = WorkoutTemplate(
    id = id,
    name = name,
    category = WorkoutCategory.entries.firstOrNull { it.name == category } ?: WorkoutCategory.WALKING,
    focus = focus,
    description = description,
    durationMin = durationMin,
    intensity = WorkoutIntensity.entries.firstOrNull { it.name == intensity } ?: WorkoutIntensity.MODERATE,
    jointSafe = jointSafe,
    caloriesApprox = caloriesApprox,
    isCustom = isCustom,
)

private fun WorkoutLogEntity.toDomain() = WorkoutLog(
    id = id,
    templateId = templateId,
    templateName = templateName,
    epochDay = epochDay,
    startedAt = startedAt,
    completedAt = completedAt,
    durationSec = durationSec,
    exercisesDone = exercisesDone,
    swapped = swapped,
    notes = notes,
    completed = completed,
)
