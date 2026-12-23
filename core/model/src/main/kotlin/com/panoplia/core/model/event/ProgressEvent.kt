package com.panoplia.core.model.event

import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import java.time.LocalDate

/**
 * Hechos de progreso que emiten las features (sección 2.3). :domain:progression los
 * consume y los convierte en XP (D-043). Una feature nueva solo emite eventos; no toca el XP.
 */
sealed interface ProgressEvent {
    val date: LocalDate

    data class ReadingCompleted(
        override val date: LocalDate,
        val minutes: Int,
        val hasNote: Boolean,
    ) : ProgressEvent

    data class ReviewGraded(
        override val date: LocalDate,
        val verseId: Long,
        val grade: Grade,
    ) : ProgressEvent

    data class VerseLearned(
        override val date: LocalDate,
        val verseId: Long,
    ) : ProgressEvent

    data class VerseMastered(
        override val date: LocalDate,
        val verseId: Long,
        val armorPieceId: ArmorPieceId?,
    ) : ProgressEvent

    data class PrayerLogged(
        override val date: LocalDate,
        val minutes: Int,
    ) : ProgressEvent

    /** Una petición se marcó como respondida (cuenta una vez por petición). */
    data class PrayerAnswered(
        override val date: LocalDate,
        val requestId: Long,
    ) : ProgressEvent

    /** Una entrada de gratitud. */
    data class GratitudeLogged(
        override val date: LocalDate,
    ) : ProgressEvent

    /** Acción de servicio de la semana (cuenta una vez por semana). */
    data class ServiceActionDone(
        override val date: LocalDate,
    ) : ProgressEvent

    /** Reflexión semanal escrita (cuenta una vez por semana). */
    data class WeeklyReflectionWritten(
        override val date: LocalDate,
    ) : ProgressEvent

    /** Un día terminó sin intentos de abrir apps o sitios bloqueados (sección 8.5). */
    data class BlockFreeDay(
        override val date: LocalDate,
    ) : ProgressEvent

    /** Check-in nocturno de las reglas de vida. Si se repite el mismo día, cuenta el último. */
    data class LifeRulesCheckedIn(
        override val date: LocalDate,
        val kept: Int,
        val total: Int,
    ) : ProgressEvent

    /**
     * Las tres misiones del día (leer, repasar, orar) quedaron completas. [monkModeOnTime] es
     * true si el Modo Monje estaba activo y se completaron antes de su hora límite.
     */
    data class DailyMissionsCompleted(
        override val date: LocalDate,
        val monkModeOnTime: Boolean,
    ) : ProgressEvent
}

/** Punto de entrada para que una feature publique eventos sin conocer quién los consume. */
fun interface ProgressEventSink {
    suspend fun emit(event: ProgressEvent)
}
