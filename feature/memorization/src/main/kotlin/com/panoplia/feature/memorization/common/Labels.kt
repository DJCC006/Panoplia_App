package com.panoplia.feature.memorization.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.panoplia.core.model.Card
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.VerseCategory
import com.panoplia.feature.memorization.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
internal fun categoryLabel(category: VerseCategory): String = stringResource(
    when (category) {
        VerseCategory.TRUTH -> R.string.category_truth
        VerseCategory.RIGHTEOUSNESS -> R.string.category_righteousness
        VerseCategory.PEACE -> R.string.category_peace
        VerseCategory.PROMISE -> R.string.category_promise
        VerseCategory.IDENTITY -> R.string.category_identity
        VerseCategory.HOPE -> R.string.category_hope
        VerseCategory.PRAYER -> R.string.category_prayer
        VerseCategory.OTHER -> R.string.category_other
    },
)

@Composable
internal fun stageLabel(stage: CardStage): String = stringResource(
    when (stage) {
        CardStage.NEW -> R.string.stage_new
        CardStage.LEARNING -> R.string.stage_learning
        CardStage.REVIEW -> R.string.stage_review
        CardStage.MASTERED -> R.string.stage_mastered
    },
)

@Composable
internal fun gradeLabel(grade: Grade): String = stringResource(
    when (grade) {
        Grade.AGAIN -> R.string.grade_again
        Grade.HARD -> R.string.grade_hard
        Grade.GOOD -> R.string.grade_good
        Grade.EASY -> R.string.grade_easy
    },
)

/** "Repaso hoy", "Repaso mañana", "Repaso en 5 días". Null si la tarjeta no tiene repaso. */
@Composable
internal fun nextReviewLabel(card: Card, today: LocalDate): String? {
    val due = card.dueDate ?: return null
    val days = ChronoUnit.DAYS.between(today, due).toInt()
    return when {
        days <= 0 -> stringResource(R.string.next_review_today)
        days == 1 -> stringResource(R.string.next_review_tomorrow)
        else -> pluralStringResource(R.plurals.next_review_in_days, days, days)
    }
}

@Composable
internal fun intervalLabel(days: Int): String = pluralStringResource(R.plurals.interval_days, days, days)
