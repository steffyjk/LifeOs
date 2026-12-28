package com.steffy.reclaim.data.coach

import androidx.compose.runtime.Immutable
import com.steffy.reclaim.database.CoachMessageEntity
import com.steffy.reclaim.database.ReclaimDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

@Immutable
data class CoachChatMessage(
    val id: String,
    val fromCoach: Boolean,
    val text: String,
    val intent: String = "",
    val createdAt: Long = 0L,
)

interface CoachChatRepository {
    fun observeMessages(): Flow<List<CoachChatMessage>>
    suspend fun appendUserMessage(text: String): CoachChatMessage
    suspend fun appendCoachMessage(text: String, intent: String): CoachChatMessage
    suspend fun clearHistory()
    suspend fun pruneOlderThanDays(days: Int = 90)
}

class RoomCoachChatRepository(private val database: ReclaimDatabase) : CoachChatRepository {
    private val dao = database.coachMessageDao()

    override fun observeMessages(): Flow<List<CoachChatMessage>> =
        dao.observeMessages().map { list -> list.map { it.toUi() } }

    override suspend fun appendUserMessage(text: String): CoachChatMessage {
        val now = System.currentTimeMillis()
        val entity = CoachMessageEntity(
            id = "u_${UUID.randomUUID()}",
            role = ROLE_USER,
            text = text.trim().take(600),
            intent = "",
            createdAt = now,
        )
        dao.upsertMessage(entity)
        return entity.toUi()
    }

    override suspend fun appendCoachMessage(text: String, intent: String): CoachChatMessage {
        val now = System.currentTimeMillis()
        val entity = CoachMessageEntity(
            id = "c_${UUID.randomUUID()}",
            role = ROLE_COACH,
            text = text.trim().take(2000),
            intent = intent,
            createdAt = now,
        )
        dao.upsertMessage(entity)
        return entity.toUi()
    }

    override suspend fun clearHistory() {
        dao.clearMessages()
    }

    override suspend fun pruneOlderThanDays(days: Int) {
        val cutoff = System.currentTimeMillis() - days.coerceAtLeast(1) * 86_400_000L
        dao.deleteMessagesBefore(cutoff)
    }

    private fun CoachMessageEntity.toUi() = CoachChatMessage(
        id = id,
        fromCoach = role == ROLE_COACH,
        text = text,
        intent = intent,
        createdAt = createdAt,
    )

    private companion object {
        const val ROLE_USER = "USER"
        const val ROLE_COACH = "COACH"
    }
}
