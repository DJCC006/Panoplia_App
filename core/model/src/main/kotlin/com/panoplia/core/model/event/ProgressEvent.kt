package com.panoplia.core.model.event

import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import java.time.LocalDate

/**
 * Hechos de progreso que emiten las features (sección 2.3). :domain:progression los
 * consume y los convierte en XpEvent. Una feature nueva solo emite eventos; no toca el XP.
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
}

/** Punto de entrada para que una feature publique eventos sin conocer quién los consume. */
fun interface ProgressEventSink {
    suspend fun emit(event: ProgressEvent)
}
