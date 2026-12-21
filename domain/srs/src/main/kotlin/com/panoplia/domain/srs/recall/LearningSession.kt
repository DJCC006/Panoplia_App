package com.panoplia.domain.srs.recall

import com.panoplia.core.model.Card
import com.panoplia.core.model.RecallMode

/** Pasos de la sesión de aprendizaje del primer día (sección 5), en orden. */
enum class LearningStep {
    READ_ALOUD,
    CLOZE_25,
    CLOZE_50,
    FIRST_LETTERS,
    WRITE_FROM_MEMORY,
    ;

    val next: LearningStep? get() = entries.getOrNull(ordinal + 1)
    val number: Int get() = ordinal + 1

    companion object {
        val total: Int get() = entries.size
    }
}

data class LearningConfig(
    /** Veces que se lee en voz alta el versículo con su referencia. */
    val readAloudRepetitions: Int = 3,
    /** Precisión mínima en "escribir de memoria" para darlo por bien escrito. */
    val writePassAccuracy: Double = 0.9,
) {
    init {
        require(readAloudRepetitions >= 1) { "readAloudRepetitions debe ser >= 1" }
        require(writePassAccuracy in 0.0..1.0) { "writePassAccuracy entre 0 y 1" }
    }
}

/**
 * Elige el sentido del repaso: normalmente referencia → texto; una de cada tres veces,
 * cuando la tarjeta ya tiene dos repasos buenos, el sentido inverso (texto → referencia).
 */
object RecallModePicker {
    fun pick(card: Card): RecallMode =
        if (card.repetitions >= 2 && Math.floorMod(card.id + card.repetitions, 3L) == 0L) {
            RecallMode.TEXT_TO_REFERENCE
        } else {
            RecallMode.REFERENCE_TO_TEXT
        }
}
