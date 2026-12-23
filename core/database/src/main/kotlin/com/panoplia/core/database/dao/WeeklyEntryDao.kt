package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.panoplia.core.database.entity.WeeklyEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyEntryDao {
    @Query("SELECT * FROM weekly_entries WHERE week_start = :weekStart")
    fun observe(weekStart: Long): Flow<WeeklyEntryEntity?>

    @Query("SELECT * FROM weekly_entries WHERE week_start = :weekStart")
    suspend fun get(weekStart: Long): WeeklyEntryEntity?

    @Upsert
    suspend fun upsert(entry: WeeklyEntryEntity)
}
