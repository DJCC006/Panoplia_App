package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Acción de servicio y reflexión de la semana. Tabla aparte de weekly_goals porque allí una
 * fila significa "meta fijada para esa semana" (D-054). Añadida en la versión 7.
 */
@Entity(tableName = "weekly_entries")
data class WeeklyEntryEntity(
    /** Lunes de la semana (epochDay). */
    @PrimaryKey @ColumnInfo(name = "week_start") val weekStartEpochDay: Long,
    /** Nombre del enum ServiceKind. */
    @ColumnInfo(name = "service_kind") val serviceKind: String? = null,
    @ColumnInfo(name = "service_note") val serviceNote: String? = null,
    @ColumnInfo(name = "service_done_on") val serviceDoneOn: Long? = null,
    val reflection: String? = null,
    @ColumnInfo(name = "reflection_on") val reflectionOn: Long? = null,
)
