package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.ProgressEventEntity

@Dao
interface ProgressEventDao {
    @Insert
    suspend fun insert(event: ProgressEventEntity): Long

    @Query("SELECT * FROM progress_events ORDER BY id ASC")
    suspend fun getAll(): List<ProgressEventEntity>
}
