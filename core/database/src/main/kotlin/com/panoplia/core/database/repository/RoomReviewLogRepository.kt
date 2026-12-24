package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.ReviewLogDao
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.repository.ReviewLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomReviewLogRepository @Inject constructor(
    private val dao: ReviewLogDao,
) : ReviewLogRepository {
    override suspend fun log(entry: ReviewLog): Long = dao.insert(entry.toEntity())
    override suspend fun logsForCard(cardId: Long): List<ReviewLog> = dao.forCard(cardId).map { it.toModel() }
    override fun observeBetween(fromEpochMillis: Long, toEpochMillis: Long): Flow<List<ReviewLog>> =
        dao.observeBetween(fromEpochMillis, toEpochMillis).map { list -> list.map { it.toModel() } }
}
