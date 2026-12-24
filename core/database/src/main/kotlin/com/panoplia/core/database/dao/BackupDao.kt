package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.panoplia.core.database.entity.BlockAttemptEntity
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.FocusSessionEntity
import com.panoplia.core.database.entity.SiteRuleEntity
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.EmergencyExitEntity
import com.panoplia.core.database.entity.GratitudeEntryEntity
import com.panoplia.core.database.entity.LifeRuleEntity
import com.panoplia.core.database.entity.MonkModeEntity
import com.panoplia.core.database.entity.PrayerLogEntity
import com.panoplia.core.database.entity.PrayerRequestEntity
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.RuleCheckEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.PlannedVerseEntity
import com.panoplia.core.database.entity.WeeklyEntryEntity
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
    @Query("SELECT * FROM prayer_logs") suspend fun prayerLogs(): List<PrayerLogEntity>
    @Query("SELECT * FROM monk_mode") suspend fun monkMode(): List<MonkModeEntity>
    @Query("SELECT * FROM block_rules") suspend fun blockRules(): List<BlockRuleEntity>
    @Query("SELECT * FROM emergency_exits") suspend fun emergencyExits(): List<EmergencyExitEntity>
    @Query("SELECT * FROM life_rules ORDER BY id") suspend fun lifeRules(): List<LifeRuleEntity>
    @Query("SELECT * FROM rule_checks ORDER BY date, rule_id") suspend fun ruleChecks(): List<RuleCheckEntity>
    @Query("SELECT * FROM prayer_requests ORDER BY id") suspend fun prayerRequests(): List<PrayerRequestEntity>
    @Query("SELECT * FROM gratitude_entries ORDER BY id") suspend fun gratitudeEntries(): List<GratitudeEntryEntity>
    @Query("SELECT * FROM weekly_entries ORDER BY week_start") suspend fun weeklyEntries(): List<WeeklyEntryEntity>
    @Query("SELECT * FROM planned_verses ORDER BY week_start, position") suspend fun plannedVerses(): List<PlannedVerseEntity>
    @Query("SELECT * FROM site_rules ORDER BY id") suspend fun siteRules(): List<SiteRuleEntity>
    @Query("SELECT * FROM focus_sessions ORDER BY id") suspend fun focusSessions(): List<FocusSessionEntity>
    @Query("SELECT * FROM block_attempts ORDER BY id") suspend fun blockAttempts(): List<BlockAttemptEntity>

    @Insert suspend fun insertVerses(items: List<VerseEntity>)
    @Insert suspend fun insertCards(items: List<CardEntity>)
    @Insert suspend fun insertReviewLogs(items: List<ReviewLogEntity>)
    @Insert suspend fun insertReadingLogs(items: List<ReadingLogEntity>)
    @Insert suspend fun insertSettings(items: List<SettingsEntity>)
    @Insert suspend fun insertWeeklyGoals(items: List<WeeklyGoalEntity>)
    @Insert suspend fun insertProgressEvents(items: List<ProgressEventEntity>)
    @Insert suspend fun insertPrayerLogs(items: List<PrayerLogEntity>)
    @Insert suspend fun insertMonkMode(items: List<MonkModeEntity>)
    @Insert suspend fun insertBlockRules(items: List<BlockRuleEntity>)
    @Insert suspend fun insertEmergencyExits(items: List<EmergencyExitEntity>)
    @Insert suspend fun insertLifeRules(items: List<LifeRuleEntity>)
    @Insert suspend fun insertRuleChecks(items: List<RuleCheckEntity>)
    @Insert suspend fun insertPrayerRequests(items: List<PrayerRequestEntity>)
    @Insert suspend fun insertGratitudeEntries(items: List<GratitudeEntryEntity>)
    @Insert suspend fun insertWeeklyEntries(items: List<WeeklyEntryEntity>)
    @Insert suspend fun insertPlannedVerses(items: List<PlannedVerseEntity>)
    @Insert suspend fun insertSiteRules(items: List<SiteRuleEntity>)
    @Insert suspend fun insertFocusSessions(items: List<FocusSessionEntity>)
    @Insert suspend fun insertBlockAttempts(items: List<BlockAttemptEntity>)

    @Query("DELETE FROM review_logs") suspend fun clearReviewLogs()
    @Query("DELETE FROM cards") suspend fun clearCards()
    @Query("DELETE FROM verses") suspend fun clearVerses()
    @Query("DELETE FROM reading_logs") suspend fun clearReadingLogs()
    @Query("DELETE FROM settings") suspend fun clearSettings()
    @Query("DELETE FROM weekly_goals") suspend fun clearWeeklyGoals()
    @Query("DELETE FROM progress_events") suspend fun clearProgressEvents()
    @Query("DELETE FROM prayer_logs") suspend fun clearPrayerLogs()
    @Query("DELETE FROM monk_mode") suspend fun clearMonkMode()
    @Query("DELETE FROM block_rules") suspend fun clearBlockRules()
    @Query("DELETE FROM emergency_exits") suspend fun clearEmergencyExits()
    @Query("DELETE FROM rule_checks") suspend fun clearRuleChecks()
    @Query("DELETE FROM life_rules") suspend fun clearLifeRules()
    @Query("DELETE FROM prayer_requests") suspend fun clearPrayerRequests()
    @Query("DELETE FROM gratitude_entries") suspend fun clearGratitudeEntries()
    @Query("DELETE FROM weekly_entries") suspend fun clearWeeklyEntries()
    @Query("DELETE FROM planned_verses") suspend fun clearPlannedVerses()
    @Query("DELETE FROM site_rules") suspend fun clearSiteRules()
    @Query("DELETE FROM focus_sessions") suspend fun clearFocusSessions()
    @Query("DELETE FROM block_attempts") suspend fun clearBlockAttempts()
}
