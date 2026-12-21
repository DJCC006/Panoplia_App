package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.WeeklyGoalEntity

/** Lectura y escritura masiva de todas las tablas para el respaldo JSON. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM verses ORDER BY id") suspend fun verses(): List<VerseEntity>
    @Query("SELECT * FROM cards ORDER BY id") suspend fun cards(): List<CardEntity>
    @Query("SELECT * FROM review_logs ORDER BY id") suspend fun reviewLogs(): List<ReviewLogEntity>
    @Query("SELECT * FROM reading_logs ORDER BY id") suspend fun readingLogs(): List<ReadingLogEntity>
    @Query("SELECT * FROM settings") suspend fun settings(): List<SettingsEntity>
    @Query("SELECT * FROM weekly_goals ORDER BY week_start") suspend fun weeklyGoals(): List<WeeklyGoalEntity>
    @Query("SELECT * FROM progress_events ORDER BY id") suspend fun progressEvents(): List<ProgressEventEntity>

    @Insert suspend fun insertVerses(items: List<VerseEntity>)
    @Insert suspend fun insertCards(items: List<CardEntity>)
    @Insert suspend fun insertReviewLogs(items: List<ReviewLogEntity>)
    @Insert suspend fun insertReadingLogs(items: List<ReadingLogEntity>)
    @Insert suspend fun insertSettings(items: List<SettingsEntity>)
    @Insert suspend fun insertWeeklyGoals(items: List<WeeklyGoalEntity>)
    @Insert suspend fun insertProgressEvents(items: List<ProgressEventEntity>)

    @Query("DELETE FROM review_logs") suspend fun clearReviewLogs()
    @Query("DELETE FROM cards") suspend fun clearCards()
    @Query("DELETE FROM verses") suspend fun clearVerses()
    @Query("DELETE FROM reading_logs") suspend fun clearReadingLogs()
    @Query("DELETE FROM settings") suspend fun clearSettings()
    @Query("DELETE FROM weekly_goals") suspend fun clearWeeklyGoals()
    @Query("DELETE FROM progress_events") suspend fun clearProgressEvents()
}
