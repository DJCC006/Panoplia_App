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
 *   tarjeta y por facilidad × bonus, respectivamente). Siempre crece al menos un día y se
 *   garantiza Difícil < Bien < Fácil, para que cada botón signifique algo distinto.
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
                intervalDays = intervals(base, ease).hard,
                easeFactor = clampEase(ease - config.hardEasePenalty),
                repetitions = card.repetitions + 1,
            )
            Grade.GOOD -> card.copy(
                intervalDays = intervals(base, ease).good,
                repetitions = card.repetitions + 1,
            )
            Grade.EASY -> card.copy(
                intervalDays = intervals(base, ease).easy,
                easeFactor = clampEase(ease + config.easyEaseBonus),
                repetitions = card.repetitions + 1,
            )
        }
        return next.copy(
            stage = stageFor(next.intervalDays),
            dueDate = today.plusDays(next.intervalDays.toLong()),
        )
    }

    private data class Intervals(val hard: Int, val good: Int, val easy: Int)

    /**
     * Intervalos de Difícil, Bien y Fácil. Siempre Difícil < Bien < Fácil (cada uno al menos un
     * día más que el anterior), salvo cuando todos llegan al máximo configurado.
     */
    private fun intervals(base: Int, ease: Double): Intervals {
        val hard = max(base + 1, (base * config.hardMultiplier).roundToInt())
        val good = max(hard + 1, (base * ease).roundToInt())
        val easyEase = clampEase(ease + config.easyEaseBonus)
        val easy = max(good + 1, (base * easyEase * config.easyBonus).roundToInt())
        val cap = config.maxIntervalDays
        return Intervals(min(hard, cap), min(good, cap), min(easy, cap))
    }

    private fun clampEase(value: Double): Double = value.coerceIn(config.minEase, config.maxEase)

    private fun stageFor(intervalDays: Int): CardStage =
        if (intervalDays >= config.masteredIntervalDays) CardStage.MASTERED else CardStage.REVIEW
}
