package com.steffy.reclaim.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.steffy.reclaim.core.security.BackupCrypto
import com.steffy.reclaim.core.security.BackupCryptoException
import com.steffy.reclaim.data.coach.BackupData
import com.steffy.reclaim.data.coach.BackupFormatException
import com.steffy.reclaim.data.coach.BackupSerializer
import com.steffy.reclaim.data.coach.PreferencesStore
import com.steffy.reclaim.database.ReclaimDatabase

data class ImportSummary(
    val schemaVersion: Int,
    val profileRestored: Boolean,
    val logsRestored: Int,
    val weightsRestored: Int,
    val workoutLogsRestored: Int,
    val mealEntriesRestored: Int,
    val coachMessagesRestored: Int,
    val legacyOnly: Boolean,
)

/**
 * Transactional offline backup/restore (ADR-008). Supports v3..v7 JSON and optional `.lifeos`
 * passphrase encryption. Any failure leaves the database untouched.
 */
class RoomBackupRepository(
    private val database: ReclaimDatabase,
    private val context: Context? = null,
    private val preferences: PreferencesStore? = null,
) {
    suspend fun exportJson(): String = database.withTransaction {
        BackupSerializer.serialize(currentSnapshot(), System.currentTimeMillis())
    }

    suspend fun exportEncrypted(passphrase: String): String {
        val json = exportJson()
        return BackupCrypto.encrypt(json, passphrase)
    }

    fun isEncrypted(raw: String): Boolean = BackupCrypto.isEncrypted(raw)

    suspend fun importJson(raw: String, passphrase: String? = null): ImportSummary {
        val plain = if (BackupCrypto.isEncrypted(raw)) {
            val pass = passphrase?.takeIf { it.isNotEmpty() }
                ?: throw BackupCryptoException("This backup is encrypted. Enter its passphrase.")
            BackupCrypto.decrypt(raw, pass)
        } else {
            raw
        }
        val data = BackupSerializer.parse(plain)
        restore(data)
        return ImportSummary(
            schemaVersion = data.schemaVersion,
            profileRestored = data.profile != null,
            logsRestored = data.logs.size,
            weightsRestored = data.weights.size,
            workoutLogsRestored = data.workoutLogs.size,
            mealEntriesRestored = data.mealEntries.size,
            coachMessagesRestored = data.coachMessages.size,
            legacyOnly = data.profile == null && data.schemaVersion <= 3,
        )
    }

    /** Deletes all local app rows and preferences. Schema/migrations remain intact. */
    suspend fun wipeAllData() {
        database.clearAllTables()
        preferences?.clearAll()
    }

    private suspend fun currentSnapshot(): BackupData {
        val coachDao = database.healthCoachDao()
        val weightDao = database.weightDao()
        val workoutDao = database.workoutDao()
        val nutritionDao = database.nutritionDao()
        val habitDao = database.habitIntelDao()
        val coachMessageDao = database.coachMessageDao()
        val plannerDao = database.plannerDao()
        return BackupData(
            schemaVersion = BackupSerializer.SCHEMA_VERSION,
            profile = coachDao.loadProfile(),
            logs = coachDao.loadAllLogs(),
            weights = weightDao.loadHistory(),
            workoutTemplates = workoutDao.loadTemplates(),
            workoutLogs = workoutDao.loadAllLogs(),
            foods = nutritionDao.loadFoods(),
            mealEntries = nutritionDao.loadAllEntries(),
            streaks = habitDao.loadStreaks(),
            reviews = habitDao.loadReviews(),
            coachMessages = coachMessageDao.loadMessages(),
            planBlocks = plannerDao.loadAllBlocks(),
        )
    }

    private suspend fun restore(data: BackupData) {
        val coachDao = database.healthCoachDao()
        val weightDao = database.weightDao()
        val workoutDao = database.workoutDao()
        val nutritionDao = database.nutritionDao()
        val habitDao = database.habitIntelDao()
        val coachMessageDao = database.coachMessageDao()
        val plannerDao = database.plannerDao()

        database.withTransaction {
            coachDao.deleteProfile()
            coachDao.deleteAllLogs()
            weightDao.deleteAll()
            workoutDao.deleteAllLogs()
            workoutDao.deleteAllTemplates()
            nutritionDao.deleteAllEntries()
            nutritionDao.deleteAllFoods()
            habitDao.deleteAllStreaks()
            habitDao.deleteAllReviews()
            coachMessageDao.clearMessages()
            plannerDao.deleteAllBlocks()

            data.profile?.let { coachDao.saveProfile(it) }
            data.logs.forEach { coachDao.upsertLog(it) }
            data.weights.forEach { weightDao.insert(it) }
            if (data.workoutTemplates.isNotEmpty()) {
                workoutDao.insertTemplates(data.workoutTemplates)
            }
            data.workoutLogs.forEach { workoutDao.upsertLog(it) }
            if (data.foods.isNotEmpty()) {
                nutritionDao.insertFoods(data.foods)
            }
            data.mealEntries.forEach { nutritionDao.upsertEntry(it) }
            data.streaks.forEach { habitDao.upsertStreak(it) }
            data.reviews.forEach { habitDao.upsertReview(it) }
            data.coachMessages.forEach { coachMessageDao.upsertMessage(it) }
            data.planBlocks.forEach { plannerDao.upsertBlock(it) }

            if (data.legacyGoals.isNotEmpty()) database.goalDao().upsertAll(data.legacyGoals)
            if (data.legacyTasks.isNotEmpty()) database.taskDao().upsertAll(data.legacyTasks)
        }
    }
}

/** Re-exported helpers so UI can show friendly messages without touching crypto internals. */
fun backupErrorMessage(error: Throwable): String = when (error) {
    is BackupCryptoException -> error.message ?: "Could not decrypt the backup."
    is BackupFormatException -> error.message ?: "Backup file format is not supported."
    else -> "Could not restore the backup. Your existing data was not changed."
}
