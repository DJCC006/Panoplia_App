package com.panoplia.feature.today

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.progression.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Combina lectura, repasos pendientes y racha en el resumen del día. */
class ObserveTodayUseCase @Inject constructor(
    private val readingRepository: ReadingRepository,
    private val verseRepository: VerseRepository,
    private val streakCalculator: StreakCalculator,
    private val timeProvider: TimeProvider,
) {
    operator fun invoke(): Flow<TodaySummary> {
        val today = timeProvider.today()
        return combine(
            readingRepository.observeLog(today),
            readingRepository.observeReadingDates(),
            verseRepository.observeDueCount(today),
        ) { log, readingDates, dueCount ->
            val streak = streakCalculator.calculate(readingDates, today)
            TodaySummary(
                date = today,
                readingDone = log != null,
                readingPassage = log?.passage,
                dueReviews = dueCount,
                streakDays = streak.days,
                streakAtRisk = !streak.activeToday && streak.days > 0,
            )
        }
    }
}
