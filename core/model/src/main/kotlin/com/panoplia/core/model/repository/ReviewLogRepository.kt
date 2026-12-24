package com.panoplia.core.model.repository

import com.panoplia.core.model.ReviewLog
import kotlinx.coroutines.flow.Flow

interface ReviewLogRepository {
    suspend fun log(entry: ReviewLog): Long
    suspend fun logsForCard(cardId: Long): List<ReviewLog>

    /** Repasos hechos desde [fromEpochMillis] (incluido) hasta [toEpochMillis] (excluido). */
    fun observeBetween(fromEpochMillis: Long, toEpochMillis: Long): Flow<List<ReviewLog>>
}
