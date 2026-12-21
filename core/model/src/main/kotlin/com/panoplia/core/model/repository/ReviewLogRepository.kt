package com.panoplia.core.model.repository

import com.panoplia.core.model.ReviewLog

interface ReviewLogRepository {
    suspend fun log(entry: ReviewLog): Long
    suspend fun logsForCard(cardId: Long): List<ReviewLog>
}
