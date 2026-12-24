package com.panoplia.core.database.backup

import com.panoplia.core.database.entity.BlockAttemptEntity
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.FocusSessionEntity
import com.panoplia.core.database.entity.SiteRuleEntity
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.EmergencyExitEntity
import com.panoplia.core.database.entity.GratitudeEntryEntity
import com.panoplia.core.database.entity.LifeRuleEntity
import com.panoplia.core.database.entity.MonkModeEntity
import com.panoplia.core.database.entity.PlannedVerseEntity
import com.panoplia.core.database.entity.PrayerLogEntity
import com.panoplia.core.database.entity.PrayerRequestEntity
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.RuleCheckEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.WeeklyEntryEntity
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
    val prayerLogs: List<PrayerLogDto> = emptyList(),
    val monkMode: MonkModeDto? = null,
    val blockRules: List<BlockRuleDto> = emptyList(),
    val emergencyExits: List<EmergencyExitDto> = emptyList(),
    val lifeRules: List<LifeRuleDto> = emptyList(),
    val ruleChecks: List<RuleCheckDto> = emptyList(),
    val prayerRequests: List<PrayerRequestDto> = emptyList(),
    val gratitudeEntries: List<GratitudeEntryDto> = emptyList(),
    val weeklyEntries: List<WeeklyEntryDto> = emptyList(),
    val siteRules: List<SiteRuleDto> = emptyList(),
    val focusSessions: List<FocusSessionDto> = emptyList(),
    val blockAttempts: List<BlockAttemptDto> = emptyList(),
    val plannedVerses: List<PlannedVerseDto> = emptyList(),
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
    val eveningReminderEnabled: Boolean = false, val eveningReminderMinuteOfDay: Int = SettingsEntity.DEFAULT_EVENING_MINUTE,
)

@Serializable
internal data class PlannedVerseDto(val weekStartEpochDay: Long, val verseId: Long, val position: Int)

@Serializable
internal data class WeeklyGoalDto(val weekStartEpochDay: Long, val target: Int, val serviceActionDone: Boolean = false)

@Serializable
internal data class ProgressEventDto(
    val id: Long, val epochDay: Long, val type: String, val verseId: Long? = null, val minutes: Int? = null,
    val grade: String? = null, val hasNote: Boolean? = null, val armorPieceId: String? = null, val createdAt: Long,
    val keptCount: Int? = null, val ruleCount: Int? = null, val onTime: Boolean? = null, val requestId: Long? = null,
)

@Serializable
internal data class PrayerLogDto(val id: Long, val epochDay: Long, val minutes: Int, val note: String? = null)

@Serializable
internal data class MonkModeDto(
    val enabled: Boolean, val startMinute: Int, val deadlineMinute: Int,
    val minReadingMinutes: Int, val minPrayerMinutes: Int, val allowedPackages: String = "",
)

@Serializable
internal data class BlockRuleDto(
    val id: Long, val packageName: String, val appName: String, val startMinute: Int, val endMinute: Int,
    val daysMask: Int, val enabled: Boolean,
)

@Serializable
internal data class EmergencyExitDto(val epochDay: Long, val createdAt: Long)

@Serializable
internal data class LifeRuleDto(val id: Long, val text: String, val active: Boolean, val position: Int, val createdAt: Long)

@Serializable
internal data class RuleCheckDto(val epochDay: Long, val ruleId: Long, val kept: Boolean)

@Serializable
internal data class PrayerRequestDto(
    val id: Long, val text: String, val createdOnEpochDay: Long, val answeredOnEpochDay: Long? = null,
    val answerNote: String? = null, val archived: Boolean = false,
)

@Serializable
internal data class GratitudeEntryDto(val id: Long, val epochDay: Long, val text: String)

@Serializable
internal data class SiteRuleDto(val id: Long, val domain: String, val startMinute: Int, val endMinute: Int, val daysMask: Int, val enabled: Boolean)

@Serializable
internal data class FocusSessionDto(val id: Long, val startedAt: Long, val endsAt: Long)

@Serializable
internal data class BlockAttemptDto(val id: Long, val epochDay: Long, val at: Long, val target: String, val kind: String)

@Serializable
internal data class WeeklyEntryDto(
    val weekStartEpochDay: Long, val serviceKind: String? = null, val serviceNote: String? = null,
    val serviceDoneOnEpochDay: Long? = null, val reflection: String? = null, val reflectionOnEpochDay: Long? = null,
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
    reminderEnabled, reminderMinuteOfDay, reminderHabit, eveningReminderEnabled, eveningReminderMinuteOfDay,
)
internal fun SettingsDto.toEntity() = SettingsEntity(
    bibleVersion = bibleVersion, planType = planType, planBookId = planBookId,
    planStartEpochDay = planStartEpochDay, weeklyGoalDefault = weeklyGoalDefault, onboardingCompleted = onboardingCompleted,
    reminderEnabled = reminderEnabled, reminderMinuteOfDay = reminderMinuteOfDay, reminderHabit = reminderHabit,
    eveningReminderEnabled = eveningReminderEnabled, eveningReminderMinuteOfDay = eveningReminderMinuteOfDay,
)

internal fun PlannedVerseEntity.toDto() = PlannedVerseDto(weekStartEpochDay, verseId, position)
internal fun PlannedVerseDto.toEntity() = PlannedVerseEntity(weekStartEpochDay, verseId, position)

internal fun WeeklyGoalEntity.toDto() = WeeklyGoalDto(weekStartEpochDay, target, serviceActionDone)
internal fun WeeklyGoalDto.toEntity() = WeeklyGoalEntity(weekStartEpochDay, target, serviceActionDone)

internal fun ProgressEventEntity.toDto() =
    ProgressEventDto(id, date, type, verseId, minutes, grade, hasNote, armorPieceId, createdAtEpochMillis, keptCount, ruleCount, onTime, requestId)
internal fun ProgressEventDto.toEntity() =
    ProgressEventEntity(id, epochDay, type, verseId, minutes, grade, hasNote, armorPieceId, keptCount, ruleCount, onTime, requestId, createdAt)

internal fun PrayerLogEntity.toDto() = PrayerLogDto(id, epochDay, minutes, note)
internal fun PrayerLogDto.toEntity() = PrayerLogEntity(id, epochDay, minutes, note)

internal fun MonkModeEntity.toDto() = MonkModeDto(enabled, startMinute, deadlineMinute, minReadingMinutes, minPrayerMinutes, allowedPackages)
internal fun MonkModeDto.toEntity() = MonkModeEntity(
    enabled = enabled, startMinute = startMinute, deadlineMinute = deadlineMinute,
    minReadingMinutes = minReadingMinutes, minPrayerMinutes = minPrayerMinutes, allowedPackages = allowedPackages,
)

internal fun BlockRuleEntity.toDto() = BlockRuleDto(id, packageName, appName, startMinute, endMinute, daysMask, enabled)
internal fun BlockRuleDto.toEntity() = BlockRuleEntity(id, packageName, appName, startMinute, endMinute, daysMask, enabled)

internal fun EmergencyExitEntity.toDto() = EmergencyExitDto(epochDay, createdAtEpochMillis)
internal fun EmergencyExitDto.toEntity() = EmergencyExitEntity(epochDay, createdAt)

internal fun LifeRuleEntity.toDto() = LifeRuleDto(id, text, active, position, createdAtEpochMillis)
internal fun LifeRuleDto.toEntity() = LifeRuleEntity(id, text, active, position, createdAt)

internal fun RuleCheckEntity.toDto() = RuleCheckDto(epochDay, ruleId, kept)
internal fun RuleCheckDto.toEntity() = RuleCheckEntity(epochDay, ruleId, kept)

internal fun PrayerRequestEntity.toDto() = PrayerRequestDto(id, text, createdOn, answeredOn, answerNote, archived)
internal fun PrayerRequestDto.toEntity() = PrayerRequestEntity(id, text, createdOnEpochDay, answeredOnEpochDay, answerNote, archived)

internal fun GratitudeEntryEntity.toDto() = GratitudeEntryDto(id, epochDay, text)
internal fun GratitudeEntryDto.toEntity() = GratitudeEntryEntity(id, epochDay, text)

internal fun WeeklyEntryEntity.toDto() = WeeklyEntryDto(weekStartEpochDay, serviceKind, serviceNote, serviceDoneOn, reflection, reflectionOn)
internal fun WeeklyEntryDto.toEntity() = WeeklyEntryEntity(weekStartEpochDay, serviceKind, serviceNote, serviceDoneOnEpochDay, reflection, reflectionOnEpochDay)

internal fun SiteRuleEntity.toDto() = SiteRuleDto(id, domain, startMinute, endMinute, daysMask, enabled)
internal fun SiteRuleDto.toEntity() = SiteRuleEntity(id, domain, startMinute, endMinute, daysMask, enabled)

internal fun FocusSessionEntity.toDto() = FocusSessionDto(id, startedAtEpochMillis, endsAtEpochMillis)
internal fun FocusSessionDto.toEntity() = FocusSessionEntity(id, startedAt, endsAt)

internal fun BlockAttemptEntity.toDto() = BlockAttemptDto(id, epochDay, atEpochMillis, target, kind)
internal fun BlockAttemptDto.toEntity() = BlockAttemptEntity(id, epochDay, at, target, kind)
