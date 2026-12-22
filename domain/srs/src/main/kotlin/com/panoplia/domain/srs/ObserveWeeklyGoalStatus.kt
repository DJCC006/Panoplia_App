package com.panoplia.domain.srs

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekEnd
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/** Meta semanal de esta semana y si se puede empezar un versículo nuevo (sección 5). */
data class WeeklyGoalStatus(
    val target: Int,
    val learned: Int,
    val pendingReviews: Int,
    val decision: NewVerseDecision,
)

/**
 * Combina la meta de la semana (o la meta por defecto de los ajustes), los versículos
 * aprendidos esta semana y los repasos pendientes de hoy.
 */
class ObserveWeeklyGoalStatus @Inject constructor(
    private val verseRepository: VerseRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val settingsRepository: SettingsRepository,
    private val policy: NewVersePolicy,
    private val timeProvider: TimeProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<WeeklyGoalStatus> = timeProvider.observeToday().flatMapLatest { today ->
        combine(
            weeklyGoalRepository.observeTarget(today.weekStart()),
            settingsRepository.observe(),
            verseRepository.observeLearnedCount(today.weekStart(), today.weekEnd()),
            verseRepository.observeDueCount(today),
        ) { weekTarget, settings, learned, due ->
            val target = policy.clampGoal(weekTarget ?: settings.weeklyGoalDefault)
            WeeklyGoalStatus(
                target = target,
                learned = learned,
                pendingReviews = due,
                decision = policy.decide(pendingReviews = due, learnedThisWeek = learned, weeklyGoal = target),
            )
        }
    }
}
