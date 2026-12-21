package com.panoplia.feature.memorization.review

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.Card
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.srs.Scheduler
import com.panoplia.domain.srs.becameMastered
import javax.inject.Inject

/** Aplica una calificación: reprograma, registra el repaso y emite los eventos de progreso. */
class GradeReviewUseCase @Inject constructor(
    private val verseRepository: VerseRepository,
    private val reviewLogRepository: ReviewLogRepository,
    private val scheduler: Scheduler,
    private val progressEventSink: ProgressEventSink,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(item: VerseWithCard, grade: Grade, mode: RecallMode, durationMillis: Long): Card {
        val today = timeProvider.today()
        val before = item.card
        val after = scheduler.review(before, grade, today)
        verseRepository.updateCard(after)
        reviewLogRepository.log(
            ReviewLog(
                cardId = before.id,
                reviewedAtEpochMillis = timeProvider.now().toEpochMilli(),
                grade = grade,
                recallMode = mode,
                durationMillis = durationMillis.coerceAtLeast(0),
            ),
        )
        progressEventSink.emit(ProgressEvent.ReviewGraded(date = today, verseId = item.verse.id, grade = grade))
        if (becameMastered(before, after)) {
            progressEventSink.emit(ProgressEvent.VerseMastered(date = today, verseId = item.verse.id, armorPieceId = item.verse.armorPieceId))
        }
        return after
    }

    /** Intervalo que tendría la tarjeta con cada calificación (para mostrarlo en los botones). */
    fun previewIntervals(card: Card): Map<Grade, Int> {
        val today = timeProvider.today()
        return Grade.entries.associateWith { scheduler.review(card, it, today).intervalDays }
    }
}
