package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.GratitudeEntryEntity
import com.panoplia.core.database.entity.PrayerRequestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerJournalDao {
    @Query("SELECT * FROM prayer_requests WHERE archived = 0 ORDER BY answered_on IS NOT NULL, COALESCE(answered_on, created_on) DESC, id DESC")
    fun observeRequests(): Flow<List<PrayerRequestEntity>>

    @Insert
    suspend fun insertRequest(request: PrayerRequestEntity): Long

    /** Devuelve las filas cambiadas: 0 si ya estaba respondida. */
    @Query("UPDATE prayer_requests SET answered_on = :epochDay, answer_note = :note WHERE id = :id AND answered_on IS NULL")
    suspend fun markAnswered(id: Long, epochDay: Long, note: String?): Int

    @Query("UPDATE prayer_requests SET archived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("SELECT * FROM gratitude_entries ORDER BY date DESC, id DESC LIMIT :limit")
    fun observeGratitude(limit: Int): Flow<List<GratitudeEntryEntity>>

    @Insert
    suspend fun insertGratitude(entry: GratitudeEntryEntity): Long

    @Query("DELETE FROM gratitude_entries WHERE id = :id")
    suspend fun deleteGratitude(id: Long)
}
