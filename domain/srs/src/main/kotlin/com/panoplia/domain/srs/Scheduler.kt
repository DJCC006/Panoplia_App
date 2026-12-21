package com.panoplia.domain.srs

import com.panoplia.core.model.Card
import com.panoplia.core.model.Grade
import java.time.LocalDate

/**
 * Algoritmo de repaso espaciado. El MVP usa [Sm2Scheduler]; la interfaz permite
 * cambiar a FSRS más adelante sin tocar la memorización (sección 5).
 */
interface Scheduler {
    /** Cierra la sesión de aprendizaje del primer día: la tarjeta pasa a Repaso. */
    fun completeLearning(card: Card, today: LocalDate): Card

    /** Aplica la calificación de un repaso y devuelve la tarjeta reprogramada. */
    fun review(card: Card, grade: Grade, today: LocalDate): Card
}

/** true si la tarjeta tiene un repaso pendiente en [today] o antes. */
fun Card.isDue(today: LocalDate): Boolean = dueDate?.let { !it.isAfter(today) } ?: false

/** true si la transición de [before] a [after] corresponde a dominar el versículo. */
fun becameMastered(before: Card, after: Card): Boolean =
    before.stage != com.panoplia.core.model.CardStage.MASTERED &&
        after.stage == com.panoplia.core.model.CardStage.MASTERED
