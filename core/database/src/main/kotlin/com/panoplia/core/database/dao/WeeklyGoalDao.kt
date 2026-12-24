package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.panoplia.core.database.entity.PlannedVerseEntity
import com.panoplia.core.database.entity.WeeklyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyGoalDao {
    @Query("SELECT * FROM weekly_goals WHERE week_start = :weekStart")
    fun observe(weekStart: Long): Flow<WeeklyGoalEntity?>

    @Query("SELECT * FROM weekly_goals WHERE week_start = :weekStart")
    suspend fun get(weekStart: Long): WeeklyGoalEntity?

    @Upsert
    suspend fun upsert(goal: WeeklyGoalEntity)

    @Query("SELECT verse_id FROM planned_verses WHERE week_start = :weekStart ORDER BY position")
    fun observePlanned(weekStart: Long): Flow<List<Long>>

    @Query("DELETE FROM planned_verses WHERE week_start = :weekStart")
    suspend fun clearPlanned(weekStart: Long)

    @Insert
    suspend fun insertPlanned(items: List<PlannedVerseEntity>)
}
