package com.panoplia.domain.progression

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.localNow
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/**
 * Registra [ProgressEvent.DailyMissionsCompleted] la primera vez que las tres misiones del día
 * (los pasos del circuito: leer, orar, repasar) están hechas. Corre mientras la app está viva;
 * como las misiones solo se completan dentro de la app, no se pierde ningún día (D-047).
 */
class RecordDailyMissions @Inject constructor(
    private val steps: Set<@JvmSuppressWildcards CircuitStep>,
    private val events: ProgressEventRepository,
    private val sink: ProgressEventSink,
    private val monkMode: MonkModeRepository,
    private val timeProvider: TimeProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun run() {
        timeProvider.observeToday()
            .flatMapLatest { today ->
                combine(allStepsDone(), alreadyRecorded(today)) { done, recorded -> if (done && !recorded) today else null }
            }
            .distinctUntilChanged()
            .collect { day -> if (day != null) record(day) }
    }

    private suspend fun record(day: LocalDate) {
        val now = timeProvider.localNow()
        val onTime = onTime(monkMode.observeConfig().first(), day, now.toLocalDate(), now.toLocalTime())
        sink.emit(ProgressEvent.DailyMissionsCompleted(day, onTime))
    }

    private fun allStepsDone(): Flow<Boolean> {
        if (steps.isEmpty()) return flowOf(false)
        return combine(steps.map { it.isCompleted() }) { done -> done.all { it } }.distinctUntilChanged()
    }

    private fun alreadyRecorded(day: LocalDate): Flow<Boolean> =
        events.observeAll().map { list -> list.any { it is ProgressEvent.DailyMissionsCompleted && it.date == day } }.distinctUntilChanged()

    companion object {
        internal fun onTime(config: MonkModeConfig, day: LocalDate, nowDate: LocalDate, nowTime: java.time.LocalTime): Boolean =
            config.enabled && nowDate == day && nowTime < config.deadline
    }
}
