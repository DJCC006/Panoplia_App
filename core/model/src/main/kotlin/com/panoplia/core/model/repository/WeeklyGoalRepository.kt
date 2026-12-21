package com.panoplia.core.model.repository

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Meta semanal de versículos nuevos. [weekStart] es siempre un lunes. */
interface WeeklyGoalRepository {
    /** Meta fijada para esa semana, o null si se usa la meta por defecto de los ajustes. */
    fun observeTarget(weekStart: LocalDate): Flow<Int?>
    suspend fun setTarget(weekStart: LocalDate, target: Int)
}
