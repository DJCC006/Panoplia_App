package com.panoplia.core.database

import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseWithCardRelation
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Card
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.VerseWithCard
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
        // Un respaldo editado a mano podría traer un valor fuera de rango.
        time = LocalTime.MIN.plusMinutes(reminderMinuteOfDay.coerceIn(0, 24 * 60 - 1).toLong()),
        habit = reminderHabit,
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
    reminderMinuteOfDay = reminder.time.hour * 60 + reminder.time.minute,
    reminderHabit = reminder.habit,
)

internal inline fun <reified E : Enum<E>> enumValueOrDefault(name: String, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
