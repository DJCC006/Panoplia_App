package com.panoplia.core.model

import java.time.LocalDate

/** Etapas de un versículo: Nuevo → Aprendizaje → Repaso → Dominado (sección 5). */
enum class CardStage { NEW, LEARNING, REVIEW, MASTERED }

/** Estado de repaso espaciado de un versículo. Un versículo tiene una tarjeta. */
data class Card(
    val id: Long = 0,
    val verseId: Long,
    val stage: CardStage = CardStage.NEW,
    /** Fecha en que vence el próximo repaso; null mientras es nueva o está en aprendizaje. */
    val dueDate: LocalDate? = null,
    val intervalDays: Int = 0,
    val easeFactor: Double = DEFAULT_EASE,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    /** Día en que terminó la sesión de aprendizaje (cuenta para la meta semanal). */
    val learnedAt: LocalDate? = null,
) {
    companion object {
        const val DEFAULT_EASE = 2.5
    }
}

/** Calificación tras un intento de recuerdo. */
enum class Grade { AGAIN, HARD, GOOD, EASY }

/** Cómo se le pidió al usuario recordar el versículo. */
enum class RecallMode {
    /** Ve la referencia y produce el texto. */
    REFERENCE_TO_TEXT,
    /** Ve el texto y dice la referencia (sentido inverso). */
    TEXT_TO_REFERENCE,
    /** Ve el inicio y completa el resto. */
    FIRST_WORDS,
}

data class ReviewLog(
    val id: Long = 0,
    val cardId: Long,
    val reviewedAtEpochMillis: Long,
    val grade: Grade,
    val recallMode: RecallMode,
    val durationMillis: Long,
)
