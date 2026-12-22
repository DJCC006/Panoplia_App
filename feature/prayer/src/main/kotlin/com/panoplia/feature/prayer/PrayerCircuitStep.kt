package com.panoplia.feature.prayer

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.PrayerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

const val PRAYER_STEP_ID = "prayer"

/** Hecho cuando las sesiones de hoy suman el mínimo configurado. */
class PrayerCircuitStep @Inject constructor(
    private val prayerRepository: PrayerRepository,
    private val monkModeRepository: MonkModeRepository,
    private val timeProvider: TimeProvider,
) : CircuitStep {
    override val id = PRAYER_STEP_ID
    override val order = 2

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun isCompleted(): Flow<Boolean> = combine(
        timeProvider.observeToday().flatMapLatest(prayerRepository::observeLogs),
        monkModeRepository.observeConfig(),
    ) { logs, config -> logs.sumOf { it.minutes } >= config.minPrayerMinutes }
}
