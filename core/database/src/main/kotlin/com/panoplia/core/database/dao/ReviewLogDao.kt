package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.ReviewLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewLogDao {
    @Insert
    suspend fun insert(entry: ReviewLogEntity): Long

    @Query("SELECT * FROM review_logs WHERE card_id = :cardId ORDER BY reviewed_at ASC")
    suspend fun forCard(cardId: Long): List<ReviewLogEntity>

    @Query("SELECT * FROM review_logs WHERE reviewed_at >= :from AND reviewed_at < :to ORDER BY reviewed_at ASC")
    fun observeBetween(from: Long, to: Long): Flow<List<ReviewLogEntity>>
}
