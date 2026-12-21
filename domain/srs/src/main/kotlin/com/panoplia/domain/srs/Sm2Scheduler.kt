package com.panoplia.domain.srs

import com.panoplia.core.model.Card
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * SM-2 simplificado (sección 5):
 * - "Otra vez" reinicia el intervalo a [Sm2Config.againIntervalDays] y baja la facilidad.
 * - "Difícil", "Bien" y "Fácil" multiplican el intervalo (por 1.2, por la facilidad de la
 *   tarjeta y por facilidad × bonus, respectivamente). Siempre crece al menos un día.
 * - Con un intervalo de [Sm2Config.masteredIntervalDays] o más, la tarjeta queda Dominada.
 */
class Sm2Scheduler(private val config: Sm2Config = Sm2Config()) : Scheduler {

    override fun completeLearning(card: Card, today: LocalDate): Card {
        require(card.stage == CardStage.NEW || card.stage == CardStage.LEARNING) {
            "Solo una tarjeta nueva o en aprendizaje puede terminar el aprendizaje (etapa: ${card.stage})"
        }
        val interval = config.firstIntervalDays
        return card.copy(
            stage = stageFor(interval),
            intervalDays = interval,
            dueDate = today.plusDays(interval.toLong()),
            easeFactor = card.easeFactor.coerceIn(config.minEase, config.maxEase),
        )
    }

    override fun review(card: Card, grade: Grade, today: LocalDate): Card {
        require(card.stage == CardStage.REVIEW || card.stage == CardStage.MASTERED) {
            "Solo se repasan tarjetas en Repaso o Dominadas (etapa: ${card.stage})"
        }
        val base = max(1, card.intervalDays)
        val ease = card.easeFactor

        val next: Card = when (grade) {
            Grade.AGAIN -> card.copy(
                intervalDays = config.againIntervalDays,
                easeFactor = clampEase(ease - config.againEasePenalty),
                repetitions = 0,
                lapses = card.lapses + 1,
            )
            Grade.HARD -> card.copy(
                intervalDays = grow(base, config.hardMultiplier),
                easeFactor = clampEase(ease - config.hardEasePenalty),
                repetitions = card.repetitions + 1,
            )
            Grade.GOOD -> card.copy(
                intervalDays = grow(base, ease),
                repetitions = card.repetitions + 1,
            )
            Grade.EASY -> {
                val newEase = clampEase(ease + config.easyEaseBonus)
                card.copy(
                    intervalDays = grow(base, newEase * config.easyBonus),
                    easeFactor = newEase,
                    repetitions = card.repetitions + 1,
                )
            }
        }
        return next.copy(
            stage = stageFor(next.intervalDays),
            dueDate = today.plusDays(next.intervalDays.toLong()),
        )
    }

    private fun grow(base: Int, multiplier: Double): Int {
        val grown = max(base + 1, (base * multiplier).roundToInt())
        return min(grown, config.maxIntervalDays)
    }

    private fun clampEase(value: Double): Double = value.coerceIn(config.minEase, config.maxEase)

    private fun stageFor(intervalDays: Int): CardStage =
        if (intervalDays >= config.masteredIntervalDays) CardStage.MASTERED else CardStage.REVIEW
}
