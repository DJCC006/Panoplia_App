package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Registro de eventos de progreso (solo se agrega). En la Fase 2, :domain:progression
 * calculará el XP a partir de aquí. Añadida en la versión 2.
 */
@Entity(tableName = "progress_events", indices = [Index(value = ["date"])])
data class ProgressEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** epochDay. */
    val date: Long,
    /** Tipo de evento, ver ProgressEventMapper. */
    val type: String,
    @ColumnInfo(name = "verse_id") val verseId: Long? = null,
    val minutes: Int? = null,
    /** Nombre del enum Grade. */
    val grade: String? = null,
    @ColumnInfo(name = "has_note") val hasNote: Boolean? = null,
    @ColumnInfo(name = "armor_piece_id") val armorPieceId: String? = null,
    /** Reglas cumplidas en un check-in (v5). */
    @ColumnInfo(name = "kept_count") val keptCount: Int? = null,
    /** Reglas revisadas en un check-in (v5). */
    @ColumnInfo(name = "rule_count") val ruleCount: Int? = null,
    /** Misiones completas antes de la hora límite del Modo Monje (v5). */
    @ColumnInfo(name = "on_time") val onTime: Boolean? = null,
    /** Petición respondida (v6). */
    @ColumnInfo(name = "request_id") val requestId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
)
