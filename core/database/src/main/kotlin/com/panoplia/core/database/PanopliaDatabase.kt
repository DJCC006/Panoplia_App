package com.panoplia.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.panoplia.core.database.dao.ReadingLogDao
import com.panoplia.core.database.dao.ReviewLogDao
import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.ReadingLogEntity
import com.panoplia.core.database.entity.ReviewLogEntity
import com.panoplia.core.database.entity.VerseEntity

/**
 * Base de datos local. Los esquemas se exportan a core/database/schemas en cada build:
 * súbelos al repositorio. Cada cambio de esquema sube la versión y agrega una Migration
 * en [PanopliaMigrations] (nunca fallbackToDestructiveMigration).
 */
@Database(
    entities = [
        VerseEntity::class,
        CardEntity::class,
        ReviewLogEntity::class,
        ReadingLogEntity::class,
    ],
    version = PanopliaDatabase.VERSION,
    exportSchema = true,
)
abstract class PanopliaDatabase : RoomDatabase() {
    abstract fun verseDao(): VerseDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun readingLogDao(): ReadingLogDao

    companion object {
        const val VERSION = 1
        const val NAME = "panoplia.db"
    }
}

object PanopliaMigrations {
    /** Migraciones manuales en orden. Vacío mientras la versión sea 1. */
    val ALL: Array<Migration> = emptyArray()
}
