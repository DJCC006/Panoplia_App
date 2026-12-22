package com.panoplia.core.database.backup

import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.WeeklyGoalEntity
import kotlinx.serialization.Serializable

/**
 * Formato del respaldo JSON. Es independiente de las entidades de Room: si el esquema
 * cambia, se sube [CURRENT_VERSION] y se convierte aquí. Los campos nuevos deben ser
 * opcionales para poder leer respaldos antiguos.
 */
@Serializable
internal data class BackupFile(
    val format: String = FORMAT_ID,
    val version: Int = CURRENT_VERSION,
    val exportedAtEpochMillis: Long,
    val settings: SettingsDto? = null,
    val verses: List<VerseDto> = emptyList(),
    val cards: List<CardDto> = emptyList(),
    val reviewLogs: List<ReviewLogDto> = emptyList(),
    val readingLogs: List<ReadingLogDto> = emptyList(),
    val weeklyGoals: List<WeeklyGoalDto> = emptyList(),
    val progressEvents: List<ProgressEventDto> = emptyList(),
) {
    companion object {
        const val FORMAT_ID = "panoplia-backup"
        const val CURRENT_VERSION = 1
    }
}

@Serializable
internal data class VerseDto(
    val id: Long, val reference: String, val text: String, val version: String,
    val category: String, val armorPieceId: String? = null, val createdAt: Long,
)

@Serializable
internal data class CardDto(
    val id: Long, val verseId: Long, val stage: String, val dueEpochDay: Long? = null,
    val intervalDays: Int, val easeFactor: Double, val repetitions: Int, val lapses: Int,
    val learnedEpochDay: Long? = null,
)

@Serializable
internal data class ReviewLogDto(
    val id: Long, val cardId: Long, val reviewedAt: Long, val grade: String,
    val recallMode: String, val durationMillis: Long,
)

@Serializable
internal data class ReadingLogDto(
    val id: Long, val epochDay: Long, val passage: String, val minutes: Int, val note: String? = null,
)

@Serializable
internal data class SettingsDto(
    val bibleVersion: String, val planType: String, val planBookId: Int? = null,
    val planStartEpochDay: Long? = null, val weeklyGoalDefault: Int, val onboardingCompleted: Boolean,
    val reminderEnabled: Boolean = false, val reminderMinuteOfDay: Int = SettingsEntity.DEFAULT_REMINDER_MINUTE, val reminderHabit: String = "",
)

@Serializable
internal data class WeeklyGoalDto(val weekStartEpochDay: Long, val target: Int, val serviceActionDone: Boolean = false)

@Serializable
internal data class ProgressEventDto(
    val id: Long, val epochDay: Long, val type: String, val verseId: Long? = null, val minutes: Int? = null,
    val grade: String? = null, val hasNote: Boolean? = null, val armorPieceId: String? = null, val createdAt: Long,
)

internal fun VerseEntity.toDto() = VerseDto(id, reference, text, version, category, armorPieceId, createdAtEpochMillis)
internal fun VerseDto.toEntity() = VerseEntity(id, reference, text, version, category, armorPieceId, createdAt)

internal fun CardEntity.toDto() = CardDto(id, verseId, stage, dueEpochDay, intervalDays, easeFactor, repetitions, lapses, learnedEpochDay)
internal fun CardDto.toEntity() = CardEntity(id, verseId, stage, dueEpochDay, intervalDays, easeFactor, repetitions, lapses, learnedEpochDay)

internal fun ReviewLogEntity.toDto() = ReviewLogDto(id, cardId, reviewedAtEpochMillis, grade, recallMode, durationMillis)
internal fun ReviewLogDto.toEntity() = ReviewLogEntity(id, cardId, reviewedAt, grade, recallMode, durationMillis)

internal fun ReadingLogEntity.toDto() = ReadingLogDto(id, epochDay, passage, minutes, note)
internal fun ReadingLogDto.toEntity() = ReadingLogEntity(id, epochDay, passage, minutes, note)

internal fun SettingsEntity.toDto() = SettingsDto(
    bibleVersion, planType, planBookId, planStartEpochDay, weeklyGoalDefault, onboardingCompleted,
    reminderEnabled, reminderMinuteOfDay, reminderHabit,
)
internal fun SettingsDto.toEntity() = SettingsEntity(
    bibleVersion = bibleVersion, planType = planType, planBookId = planBookId,
    planStartEpochDay = planStartEpochDay, weeklyGoalDefault = weeklyGoalDefault, onboardingCompleted = onboardingCompleted,
    reminderEnabled = reminderEnabled, reminderMinuteOfDay = reminderMinuteOfDay, reminderHabit = reminderHabit,
)

internal fun WeeklyGoalEntity.toDto() = WeeklyGoalDto(weekStartEpochDay, target, serviceActionDone)
internal fun WeeklyGoalDto.toEntity() = WeeklyGoalEntity(weekStartEpochDay, target, serviceActionDone)

internal fun ProgressEventEntity.toDto() = ProgressEventDto(id, date, type, verseId, minutes, grade, hasNote, armorPieceId, createdAtEpochMillis)
internal fun ProgressEventDto.toEntity() = ProgressEventEntity(id, epochDay, type, verseId, minutes, grade, hasNote, armorPieceId, createdAt)
