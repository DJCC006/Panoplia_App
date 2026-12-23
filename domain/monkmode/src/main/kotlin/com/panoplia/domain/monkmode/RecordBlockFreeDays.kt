package com.panoplia.domain.monkmode

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * Al empezar cada día (con la app viva) revisa el anterior: si había algo que bloquear, el
 * servicio estaba activo y no hubo ningún intento, registra [ProgressEvent.BlockFreeDay]
 * (XP a la Coraza, sección 8.5). Solo mira ayer (D-060).
 */
class RecordBlockFreeDays @Inject constructor(
    private val repository: MonkModeRepository,
    private val blocker: BlockerController,
    private val events: ProgressEventRepository,
    private val sink: ProgressEventSink,
    private val timeProvider: TimeProvider,
) {
    suspend fun run() {
        timeProvider.observeToday().collect { today -> evaluate(today.minusDays(1)) }
    }

    internal suspend fun evaluate(day: LocalDate) {
        if (!blocker.isServiceEnabled()) return
        val hasSomethingToBlock = repository.observeConfig().first().enabled ||
            repository.observeRules().first().isNotEmpty() ||
            repository.observeSiteRules().first().isNotEmpty()
        if (!hasSomethingToBlock) return
        if (repository.observeAttempts(day, day).first().isNotEmpty()) return
        if (events.observeAll().first().any { it is ProgressEvent.BlockFreeDay && it.date == day }) return
        sink.emit(ProgressEvent.BlockFreeDay(day))
    }
}
