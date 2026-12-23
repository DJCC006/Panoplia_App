package com.panoplia.core.model

import java.time.LocalDate

/**
 * Petición de oración. Marcarla como respondida da XP al Escudo de la fe (una vez por
 * petición). Quitarla sin respuesta la archiva.
 */
data class PrayerRequest(
    val id: Long = 0,
    val text: String,
    val createdOn: LocalDate,
    val answeredOn: LocalDate? = null,
    /** Cómo se respondió, opcional. */
    val answerNote: String? = null,
    val archived: Boolean = false,
) {
    val answered: Boolean get() = answeredOn != null

    companion object {
        const val TEXT_MAX_LENGTH = 200
    }
}

/** Entrada de gratitud del día. */
data class GratitudeEntry(
    val id: Long = 0,
    val date: LocalDate,
    val text: String,
) {
    companion object {
        const val TEXT_MAX_LENGTH = 200
    }
}
