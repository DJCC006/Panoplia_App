package com.panoplia.core.model.repository

import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Acción de servicio y reflexión de cada semana. [weekStart] es siempre un lunes. */
interface WeeklyEntryRepository {
    /** La semana, vacía si aún no hay nada. */
    fun observe(weekStart: LocalDate): Flow<WeeklyEntry>

    /** Marca (o corrige) la acción de servicio; la fecha de hecho se conserva si ya estaba. */
    suspend fun saveServiceAction(weekStart: LocalDate, kind: ServiceKind, note: String?, date: LocalDate)

    /** Guarda (o corrige) la reflexión. */
    suspend fun saveReflection(weekStart: LocalDate, text: String, date: LocalDate)
}
