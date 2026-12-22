package com.panoplia.domain.monkmode

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.extension.LockState
import com.panoplia.core.model.repository.MonkModeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

data class CircuitStepStatus(val id: String, val done: Boolean)

data class LockStatus(
    val state: LockState,
    val config: MonkModeConfig,
    val steps: List<CircuitStepStatus>,
    val emergencyExit: Boolean,
) {
    val isLocked: Boolean get() = state == LockState.LOCKED
}

/**
 * Estado del bloqueo matutino, siempre recalculado a partir de la hora, el circuito y los
 * ajustes. No se guarda: tras reiniciar el teléfono sale el que corresponde a la hora.
 */
class ObserveLockStatus @Inject constructor(
    private val repository: MonkModeRepository,
    private val steps: Set<@JvmSuppressWildcards CircuitStep>,
    private val timeProvider: TimeProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<LockStatus> = combine(
        timeProvider.observeMinute(),
        repository.observeConfig(),
        observeSteps(),
        timeProvider.observeToday().flatMapLatest(repository::observeEmergencyExit),
    ) { now, config, steps, emergencyExit ->
        LockStatus(
            state = BlockPolicy.lockState(config, now.toLocalTime(), circuitDone = steps.all { it.done }, emergencyExit),
            config = config,
            steps = steps,
            emergencyExit = emergencyExit,
        )
    }.distinctUntilChanged()

    private fun observeSteps(): Flow<List<CircuitStepStatus>> {
        val ordered = steps.sortedBy { it.order }
        if (ordered.isEmpty()) return flowOf(emptyList())
        return combine(ordered.map { step -> step.isCompleted().map { CircuitStepStatus(step.id, it) } }) { it.toList() }
    }
}
