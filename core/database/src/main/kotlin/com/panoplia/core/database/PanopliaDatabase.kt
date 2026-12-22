package com.panoplia.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.panoplia.core.database.dao.BackupDao
import com.panoplia.core.database.dao.MonkModeDao
import com.panoplia.core.database.dao.PrayerLogDao
import com.panoplia.core.database.dao.ProgressEventDao
import com.panoplia.core.database.dao.ReadingLogDao
import com.panoplia.core.database.dao.ReviewLogDao
import com.panoplia.core.database.dao.SettingsDao
import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.dao.WeeklyGoalDao
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.EmergencyExitEntity
import com.panoplia.core.database.entity.MonkModeEntity
import com.panoplia.core.database.entity.PrayerLogEntity
import com.panoplia.core.database.entity.ProgressEventEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.SettingsEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.WeeklyGoalEntity

/**
 * Base de datos local. Los esquemas se exportan a core/database/schemas en cada build:
 * súbelos al repositorio. Cada cambio de esquema sube la versión y agrega una migración:
 * automática si Room puede deducirla, o manual en [PanopliaMigrations]. Nunca
 * fallbackToDestructiveMigration.
 *
 * Historial:
 * - v1: verses, cards, review_logs, reading_logs.
 * - v2: cards.learned_at; settings, weekly_goals, progress_events (AutoMigration).
 * - v3: recordatorio diario en settings (AutoMigration).
 * - v4: prayer_logs, monk_mode, block_rules, emergency_exits (AutoMigration).
 */
@Database(
    entities = [
        VerseEntity::class,
        CardEntity::class,
        ReviewLogEntity::class,
        ReadingLogEntity::class,
        SettingsEntity::class,
        WeeklyGoalEntity::class,
        ProgressEventEntity::class,
        PrayerLogEntity::class,
        MonkModeEntity::class,
        BlockRuleEntity::class,
        EmergencyExitEntity::class,
    ],
    version = PanopliaDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class PanopliaDatabase : RoomDatabase() {
    abstract fun verseDao(): VerseDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun readingLogDao(): ReadingLogDao
    abstract fun settingsDao(): SettingsDao
    abstract fun weeklyGoalDao(): WeeklyGoalDao
    abstract fun progressEventDao(): ProgressEventDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun monkModeDao(): MonkModeDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val VERSION = 4
        const val NAME = "panoplia.db"
    }
}

object PanopliaMigrations {
    /** Migraciones manuales en orden (las automáticas se declaran en @Database). */
    val ALL: Array<Migration> = emptyArray()
}
