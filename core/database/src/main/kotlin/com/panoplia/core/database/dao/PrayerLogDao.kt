package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.PrayerLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerLogDao {
    @Insert
    suspend fun insert(entry: PrayerLogEntity): Long

    @Query("SELECT * FROM prayer_logs WHERE date = :epochDay ORDER BY id")
    fun observeForDay(epochDay: Long): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs ORDER BY date DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PrayerLogEntity>>
}
