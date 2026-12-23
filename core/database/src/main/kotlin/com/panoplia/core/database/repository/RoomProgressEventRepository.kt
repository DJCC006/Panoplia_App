package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.ProgressEventDao
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/** Lee el registro de eventos de progreso; los tipos o datos que no reconoce se ignoran. */
class RoomProgressEventRepository @Inject constructor(
    private val dao: ProgressEventDao,
) : ProgressEventRepository {
    override fun observeAll(): Flow<List<ProgressEvent>> = dao.observeAll().map { list -> list.mapNotNull { it.toModel() } }
}

internal fun ProgressEventEntity.toModel(): ProgressEvent? {
    val day = LocalDate.ofEpochDay(date)
    return when (type) {
        ProgressEventTypes.READING_COMPLETED -> ProgressEvent.ReadingCompleted(day, minutes ?: 0, hasNote ?: false)
        ProgressEventTypes.REVIEW_GRADED -> {
            val parsed = Grade.entries.firstOrNull { it.name == grade }
            if (verseId == null || parsed == null) null else ProgressEvent.ReviewGraded(day, verseId, parsed)
        }
        ProgressEventTypes.VERSE_LEARNED -> verseId?.let { ProgressEvent.VerseLearned(day, it) }
        ProgressEventTypes.VERSE_MASTERED -> verseId?.let { ProgressEvent.VerseMastered(day, it, armorPieceId?.let(::ArmorPieceId)) }
        ProgressEventTypes.PRAYER_LOGGED -> ProgressEvent.PrayerLogged(day, minutes ?: 0)
        ProgressEventTypes.LIFE_RULES_CHECKED_IN -> ProgressEvent.LifeRulesCheckedIn(day, keptCount ?: 0, ruleCount ?: 0)
        ProgressEventTypes.DAILY_MISSIONS_COMPLETED -> ProgressEvent.DailyMissionsCompleted(day, onTime ?: false)
        ProgressEventTypes.PRAYER_ANSWERED -> requestId?.let { ProgressEvent.PrayerAnswered(day, it) }
        ProgressEventTypes.GRATITUDE_LOGGED -> ProgressEvent.GratitudeLogged(day)
        ProgressEventTypes.SERVICE_ACTION_DONE -> ProgressEvent.ServiceActionDone(day)
        ProgressEventTypes.WEEKLY_REFLECTION_WRITTEN -> ProgressEvent.WeeklyReflectionWritten(day)
        ProgressEventTypes.BLOCK_FREE_DAY -> ProgressEvent.BlockFreeDay(day)
        else -> null
    }
}
