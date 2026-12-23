package com.panoplia.core.model

import java.time.LocalDate

/** Tipo de acción de servicio de la semana (sección 4, Calzado del evangelio de la paz). */
enum class ServiceKind { SERVE, RECONCILE, SHARE_VERSE }

/**
 * Lo que el usuario registra una vez por semana: la acción de servicio (Calzado) y la
 * reflexión semanal (Yelmo). [weekStart] es siempre un lunes.
 */
data class WeeklyEntry(
    val weekStart: LocalDate,
    val serviceKind: ServiceKind? = null,
    val serviceNote: String? = null,
    val serviceDoneOn: LocalDate? = null,
    val reflection: String? = null,
    val reflectionOn: LocalDate? = null,
) {
    val serviceDone: Boolean get() = serviceDoneOn != null
    val reflectionDone: Boolean get() = !reflection.isNullOrBlank()

    companion object {
        const val NOTE_MAX_LENGTH = 200
        const val REFLECTION_MAX_LENGTH = 1000
    }
}
