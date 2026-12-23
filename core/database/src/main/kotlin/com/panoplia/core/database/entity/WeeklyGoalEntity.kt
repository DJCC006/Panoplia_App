package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Meta semanal (sección 10). Los versículos logrados no se guardan: se cuentan a partir de
 * cards.learned_at. Añadida en la versión 2.
 */
@Entity(tableName = "weekly_goals")
data class WeeklyGoalEntity(
    /** Lunes de la semana (epochDay). */
    @PrimaryKey @ColumnInfo(name = "week_start") val weekStartEpochDay: Long,
    val target: Int,
    /** Sin uso: la acción de servicio vive en weekly_entries (D-054). Se conserva para no migrar a mano. */
    @ColumnInfo(name = "service_action_done") val serviceActionDone: Boolean = false,
)
