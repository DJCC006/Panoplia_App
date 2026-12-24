package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Versículo elegido en la revisión semanal para aprender esa semana. Añadida en la versión 9. */
@Entity(
    tableName = "planned_verses",
    primaryKeys = ["week_start", "verse_id"],
    foreignKeys = [
        ForeignKey(
            entity = VerseEntity::class,
            parentColumns = ["id"],
            childColumns = ["verse_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["verse_id"])],
)
data class PlannedVerseEntity(
    /** Lunes de la semana (epochDay). */
    @ColumnInfo(name = "week_start") val weekStartEpochDay: Long,
    @ColumnInfo(name = "verse_id") val verseId: Long,
    /** Orden en que se eligió. */
    val position: Int,
)
