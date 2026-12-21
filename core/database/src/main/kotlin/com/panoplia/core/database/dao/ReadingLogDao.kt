package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.ReadingLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingLogDao {
    @Insert
    suspend fun insert(entry: ReadingLogEntity): Long

    @Query("SELECT * FROM reading_logs WHERE date = :epochDay ORDER BY id DESC LIMIT 1")
    fun observeForDay(epochDay: Long): Flow<ReadingLogEntity?>

    @Query("SELECT DISTINCT date FROM reading_logs")
    fun observeEpochDays(): Flow<List<Long>>
}
