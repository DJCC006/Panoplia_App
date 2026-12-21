package com.panoplia.feature.memorization.learn

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.Card
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.srs.Scheduler
import javax.inject.Inject

/** Cierra la sesión de aprendizaje: programa el primer repaso y cuenta para la meta semanal. */
class CompleteLearningUseCase @Inject constructor(
    private val verseRepository: VerseRepository,
    private val scheduler: Scheduler,
    private val progressEventSink: ProgressEventSink,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(card: Card): Card {
        val today = timeProvider.today()
        val learned = scheduler.completeLearning(card, today).copy(learnedAt = today)
        verseRepository.updateCard(learned)
        progressEventSink.emit(ProgressEvent.VerseLearned(date = today, verseId = card.verseId))
        return learned
    }
}
