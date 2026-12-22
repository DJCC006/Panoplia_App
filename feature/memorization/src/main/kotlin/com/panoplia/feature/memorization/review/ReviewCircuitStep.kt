package com.panoplia.feature.memorization.review

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.VerseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

const val REVIEW_STEP_ID = "review"

/** Hecho cuando no quedan tarjetas vencidas hoy. */
class ReviewCircuitStep @Inject constructor(
    private val verseRepository: VerseRepository,
    private val timeProvider: TimeProvider,
) : CircuitStep {
    override val id = REVIEW_STEP_ID
    override val order = 3

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun isCompleted(): Flow<Boolean> = timeProvider.observeToday().flatMapLatest(verseRepository::observeDueCount).map { it == 0 }
}
