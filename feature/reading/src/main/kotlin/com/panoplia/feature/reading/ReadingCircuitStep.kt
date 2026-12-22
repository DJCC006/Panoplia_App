package com.panoplia.feature.reading

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.ReadingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

const val READING_STEP_ID = "reading"

/** Hecho cuando hay una lectura registrada hoy. El mínimo de minutos se exige al marcarla. */
class ReadingCircuitStep @Inject constructor(
    private val readingRepository: ReadingRepository,
    private val timeProvider: TimeProvider,
) : CircuitStep {
    override val id = READING_STEP_ID
    override val order = 1

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun isCompleted(): Flow<Boolean> = timeProvider.observeToday().flatMapLatest(readingRepository::observeLog).map { it != null }
}
