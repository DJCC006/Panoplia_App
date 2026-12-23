package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.ProgressEventDao
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import javax.inject.Inject

/** Guarda cada evento de progreso en el registro (solo se agrega). */
class RoomProgressEventSink @Inject constructor(
    private val dao: ProgressEventDao,
) : ProgressEventSink {

    override suspend fun emit(event: ProgressEvent) {
        dao.insert(event.toEntity(System.currentTimeMillis()))
    }
}

internal object ProgressEventTypes {
    const val READING_COMPLETED = "reading_completed"
    const val REVIEW_GRADED = "review_graded"
    const val VERSE_LEARNED = "verse_learned"
    const val VERSE_MASTERED = "verse_mastered"
    const val PRAYER_LOGGED = "prayer_logged"
    const val LIFE_RULES_CHECKED_IN = "life_rules_checked_in"
    const val DAILY_MISSIONS_COMPLETED = "daily_missions_completed"
    const val PRAYER_ANSWERED = "prayer_answered"
    const val GRATITUDE_LOGGED = "gratitude_logged"
    const val SERVICE_ACTION_DONE = "service_action_done"
    const val WEEKLY_REFLECTION_WRITTEN = "weekly_reflection_written"
    const val BLOCK_FREE_DAY = "block_free_day"
}

internal fun ProgressEvent.toEntity(createdAt: Long): ProgressEventEntity {
    val base = ProgressEventEntity(date = date.toEpochDay(), type = "", createdAtEpochMillis = createdAt)
    return when (this) {
        is ProgressEvent.ReadingCompleted -> base.copy(type = ProgressEventTypes.READING_COMPLETED, minutes = minutes, hasNote = hasNote)
        is ProgressEvent.ReviewGraded -> base.copy(type = ProgressEventTypes.REVIEW_GRADED, verseId = verseId, grade = grade.name)
        is ProgressEvent.VerseLearned -> base.copy(type = ProgressEventTypes.VERSE_LEARNED, verseId = verseId)
        is ProgressEvent.VerseMastered -> base.copy(type = ProgressEventTypes.VERSE_MASTERED, verseId = verseId, armorPieceId = armorPieceId?.value)
        is ProgressEvent.PrayerLogged -> base.copy(type = ProgressEventTypes.PRAYER_LOGGED, minutes = minutes)
        is ProgressEvent.LifeRulesCheckedIn -> base.copy(type = ProgressEventTypes.LIFE_RULES_CHECKED_IN, keptCount = kept, ruleCount = total)
        is ProgressEvent.DailyMissionsCompleted -> base.copy(type = ProgressEventTypes.DAILY_MISSIONS_COMPLETED, onTime = monkModeOnTime)
        is ProgressEvent.PrayerAnswered -> base.copy(type = ProgressEventTypes.PRAYER_ANSWERED, requestId = requestId)
        is ProgressEvent.GratitudeLogged -> base.copy(type = ProgressEventTypes.GRATITUDE_LOGGED)
        is ProgressEvent.ServiceActionDone -> base.copy(type = ProgressEventTypes.SERVICE_ACTION_DONE)
        is ProgressEvent.WeeklyReflectionWritten -> base.copy(type = ProgressEventTypes.WEEKLY_REFLECTION_WRITTEN)
        is ProgressEvent.BlockFreeDay -> base.copy(type = ProgressEventTypes.BLOCK_FREE_DAY)
    }
}
