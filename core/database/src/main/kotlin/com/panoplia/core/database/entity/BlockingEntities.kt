package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Sitio web bloqueado por horario. Añadida en la versión 8, como el resto del archivo. */
@Entity(tableName = "site_rules")
data class SiteRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    @ColumnInfo(name = "start_minute") val startMinute: Int,
    @ColumnInfo(name = "end_minute") val endMinute: Int,
    /** Un bit por día: lunes = 1, martes = 2, … domingo = 64. */
    @ColumnInfo(name = "days_mask") val daysMask: Int,
    val enabled: Boolean,
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "started_at") val startedAtEpochMillis: Long,
    @ColumnInfo(name = "ends_at") val endsAtEpochMillis: Long,
)

@Entity(tableName = "block_attempts", indices = [Index(value = ["date"])])
data class BlockAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "date") val epochDay: Long,
    @ColumnInfo(name = "at") val atEpochMillis: Long,
    val target: String,
    /** Nombre del enum BlockTargetKind. */
    val kind: String,
)
