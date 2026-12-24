package com.panoplia.core.database

import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.BlockAttemptEntity
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.FocusSessionEntity
import com.panoplia.core.database.entity.SiteRuleEntity
import com.panoplia.core.database.entity.MonkModeEntity
import com.panoplia.core.database.entity.PrayerLogEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseWithCardRelation
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.EveningReminderConfig
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.Card
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.VerseWithCard
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

internal fun VerseEntity.toModel() = Verse(
    id = id,
    reference = reference,
    text = text,
    version = version,
    category = enumValueOrDefault(category, VerseCategory.OTHER),
    armorPieceId = armorPieceId?.let(::ArmorPieceId),
)

internal fun Verse.toEntity(createdAtEpochMillis: Long) = VerseEntity(
    id = id,
    reference = reference,
    text = text,
    version = version,
    category = category.name,
    armorPieceId = armorPieceId?.value,
    createdAtEpochMillis = createdAtEpochMillis,
)

internal fun CardEntity.toModel() = Card(
    id = id,
    verseId = verseId,
    stage = enumValueOrDefault(stage, CardStage.NEW),
    dueDate = dueEpochDay?.let(LocalDate::ofEpochDay),
    intervalDays = intervalDays,
    easeFactor = easeFactor,
    repetitions = repetitions,
    lapses = lapses,
    learnedAt = learnedEpochDay?.let(LocalDate::ofEpochDay),
)

internal fun Card.toEntity() = CardEntity(
    id = id,
    verseId = verseId,
    stage = stage.name,
    dueEpochDay = dueDate?.toEpochDay(),
    intervalDays = intervalDays,
    easeFactor = easeFactor,
    repetitions = repetitions,
    lapses = lapses,
    learnedEpochDay = learnedAt?.toEpochDay(),
)

internal fun ReviewLogEntity.toModel() = ReviewLog(
    id = id,
    cardId = cardId,
    reviewedAtEpochMillis = reviewedAtEpochMillis,
    grade = Grade.valueOf(grade),
    recallMode = enumValueOrDefault(recallMode, RecallMode.REFERENCE_TO_TEXT),
    durationMillis = durationMillis,
)

internal fun ReviewLog.toEntity() = ReviewLogEntity(
    id = id,
    cardId = cardId,
    reviewedAtEpochMillis = reviewedAtEpochMillis,
    grade = grade.name,
    recallMode = recallMode.name,
    durationMillis = durationMillis,
)

internal fun ReadingLogEntity.toModel() = ReadingLog(
    id = id,
    date = LocalDate.ofEpochDay(epochDay),
    passage = passage,
    minutes = minutes,
    note = note,
)

internal fun ReadingLog.toEntity() = ReadingLogEntity(
    id = id,
    epochDay = date.toEpochDay(),
    passage = passage,
    minutes = minutes,
    note = note?.takeIf { it.isNotBlank() },
)

internal fun VerseWithCardRelation.toModel(): VerseWithCard? = card?.let { VerseWithCard(verse.toModel(), it.toModel()) }

internal fun SettingsEntity.toModel() = AppSettings(
    bibleVersion = bibleVersion,
    readingPlan = ReadingPlanConfig(
        type = enumValueOrDefault(planType, ReadingPlanType.FREE),
        bookId = planBookId,
        startDate = planStartEpochDay?.let(LocalDate::ofEpochDay),
    ),
    weeklyGoalDefault = weeklyGoalDefault,
    onboardingCompleted = onboardingCompleted,
    reminder = ReminderConfig(
        enabled = reminderEnabled,
        time = minuteToTime(reminderMinuteOfDay),
        habit = reminderHabit,
    ),
    eveningReminder = EveningReminderConfig(
        enabled = eveningReminderEnabled,
        time = minuteToTime(eveningReminderMinuteOfDay),
    ),
)

internal fun AppSettings.toEntity() = SettingsEntity(
    bibleVersion = bibleVersion,
    planType = readingPlan.type.name,
    planBookId = readingPlan.bookId,
    planStartEpochDay = readingPlan.startDate?.toEpochDay(),
    weeklyGoalDefault = weeklyGoalDefault,
    onboardingCompleted = onboardingCompleted,
    reminderEnabled = reminder.enabled,
    reminderMinuteOfDay = reminder.time.toMinute(),
    reminderHabit = reminder.habit,
    eveningReminderEnabled = eveningReminder.enabled,
    eveningReminderMinuteOfDay = eveningReminder.time.toMinute(),
)

internal fun PrayerLogEntity.toModel() = PrayerLog(id = id, date = LocalDate.ofEpochDay(epochDay), minutes = minutes, note = note)

internal fun PrayerLog.toEntity() = PrayerLogEntity(id = id, epochDay = date.toEpochDay(), minutes = minutes, note = note?.takeIf { it.isNotBlank() })

internal fun MonkModeEntity.toModel() = MonkModeConfig(
    enabled = enabled,
    start = minuteToTime(startMinute),
    deadline = minuteToTime(deadlineMinute),
    minReadingMinutes = minReadingMinutes,
    minPrayerMinutes = minPrayerMinutes,
    allowedPackages = allowedPackages.lines().filter { it.isNotBlank() }.toSet(),
)

internal fun MonkModeConfig.toEntity() = MonkModeEntity(
    enabled = enabled,
    startMinute = start.toMinute(),
    deadlineMinute = deadline.toMinute(),
    minReadingMinutes = minReadingMinutes,
    minPrayerMinutes = minPrayerMinutes,
    allowedPackages = allowedPackages.sorted().joinToString("\n"),
)

internal fun BlockRuleEntity.toModel() = BlockRule(
    id = id,
    packageName = packageName,
    appName = appName,
    start = minuteToTime(startMinute),
    end = minuteToTime(endMinute),
    days = DayOfWeek.entries.filter { daysMask and (1 shl it.ordinal) != 0 }.toSet(),
    enabled = enabled,
)

internal fun BlockRule.toEntity() = BlockRuleEntity(
    id = id,
    packageName = packageName,
    appName = appName,
    startMinute = start.toMinute(),
    endMinute = end.toMinute(),
    daysMask = days.sumOf { 1 shl it.ordinal },
    enabled = enabled,
)

internal fun SiteRuleEntity.toModel() = SiteRule(
    id = id,
    domain = domain,
    start = minuteToTime(startMinute),
    end = minuteToTime(endMinute),
    days = DayOfWeek.entries.filter { daysMask and (1 shl it.ordinal) != 0 }.toSet(),
    enabled = enabled,
)

internal fun SiteRule.toEntity() = SiteRuleEntity(
    id = id,
    domain = domain,
    startMinute = start.toMinute(),
    endMinute = end.toMinute(),
    daysMask = days.sumOf { 1 shl it.ordinal },
    enabled = enabled,
)

internal fun FocusSessionEntity.toModel() = FocusSession(id, Instant.ofEpochMilli(startedAtEpochMillis), Instant.ofEpochMilli(endsAtEpochMillis))
internal fun FocusSession.toEntity() = FocusSessionEntity(id, startedAt.toEpochMilli(), endsAt.toEpochMilli())

internal fun BlockAttemptEntity.toModel() = BlockAttempt(
    id = id,
    date = LocalDate.ofEpochDay(epochDay),
    atEpochMillis = atEpochMillis,
    target = target,
    kind = BlockTargetKind.entries.firstOrNull { it.name == kind } ?: BlockTargetKind.APP,
)
internal fun BlockAttempt.toEntity() = BlockAttemptEntity(id, date.toEpochDay(), atEpochMillis, target, kind.name)

private fun LocalTime.toMinute(): Int = hour * 60 + minute

/** Un respaldo editado a mano podría traer un valor fuera de rango. */
private fun minuteToTime(minuteOfDay: Int): LocalTime = LocalTime.MIN.plusMinutes(minuteOfDay.coerceIn(0, 24 * 60 - 1).toLong())

internal inline fun <reified E : Enum<E>> enumValueOrDefault(name: String, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
