package com.panoplia.domain.srs

import com.panoplia.core.model.Card
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Sm2SchedulerTest {

    private val today = LocalDate.of(2026, 1, 10)
    private val scheduler = Sm2Scheduler()

    private fun reviewCard(interval: Int, ease: Double = 2.5, reps: Int = 2, lapses: Int = 0) = Card(
        verseId = 1,
        stage = CardStage.REVIEW,
        intervalDays = interval,
        easeFactor = ease,
        repetitions = reps,
        lapses = lapses,
        dueDate = today,
    )

    // --- Aprendizaje ---

    @Test
    fun `completar aprendizaje pasa la tarjeta nueva a repaso con vencimiento mañana`() {
        val result = scheduler.completeLearning(Card(verseId = 1), today)
        assertEquals(CardStage.REVIEW, result.stage)
        assertEquals(1, result.intervalDays)
        assertEquals(today.plusDays(1), result.dueDate)
        assertEquals(0, result.repetitions)
    }

    @Test
    fun `completar aprendizaje acepta tarjetas en etapa LEARNING`() {
        val result = scheduler.completeLearning(Card(verseId = 1, stage = CardStage.LEARNING), today)
        assertEquals(CardStage.REVIEW, result.stage)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `completar aprendizaje rechaza una tarjeta en repaso`() {
        scheduler.completeLearning(reviewCard(interval = 3), today)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `repasar rechaza una tarjeta nueva`() {
        scheduler.review(Card(verseId = 1), Grade.GOOD, today)
    }

    // --- Otra vez ---

    @Test
    fun `otra vez reinicia a un dia, baja la facilidad y cuenta un fallo`() {
        val result = scheduler.review(reviewCard(interval = 20, reps = 4, lapses = 1), Grade.AGAIN, today)
        assertEquals(1, result.intervalDays)
        assertEquals(today.plusDays(1), result.dueDate)
        assertEquals(2.3, result.easeFactor, 1e-9)
        assertEquals(0, result.repetitions)
        assertEquals(2, result.lapses)
        assertEquals(CardStage.REVIEW, result.stage)
    }

    @Test
    fun `otra vez en una tarjeta dominada la devuelve a repaso`() {
        val mastered = reviewCard(interval = 80).copy(stage = CardStage.MASTERED)
        val result = scheduler.review(mastered, Grade.AGAIN, today)
        assertEquals(CardStage.REVIEW, result.stage)
        assertFalse(becameMastered(mastered, result))
    }

    @Test
    fun `la facilidad nunca baja del minimo`() {
        var card = reviewCard(interval = 5, ease = 1.35)
        repeat(5) { card = scheduler.review(card, Grade.AGAIN, today) }
        assertEquals(1.3, card.easeFactor, 1e-9)
    }

    // --- Difícil, Bien, Fácil ---

    @Test
    fun `dificil multiplica por 1_2 y baja la facilidad`() {
        val result = scheduler.review(reviewCard(interval = 10), Grade.HARD, today)
        assertEquals(12, result.intervalDays)
        assertEquals(2.35, result.easeFactor, 1e-9)
        assertEquals(3, result.repetitions)
    }

    @Test
    fun `bien multiplica por la facilidad de la tarjeta sin cambiarla`() {
        val result = scheduler.review(reviewCard(interval = 10, ease = 2.0), Grade.GOOD, today)
        assertEquals(20, result.intervalDays)
        assertEquals(2.0, result.easeFactor, 1e-9)
        assertEquals(today.plusDays(20), result.dueDate)
    }

    @Test
    fun `facil sube la facilidad y aplica el bonus`() {
        val result = scheduler.review(reviewCard(interval = 10, ease = 2.5), Grade.EASY, today)
        // nueva facilidad 2.65; 10 × 2.65 × 1.3 = 34.45 → 34
        assertEquals(2.65, result.easeFactor, 1e-9)
        assertEquals(34, result.intervalDays)
    }

    @Test
    fun `el intervalo siempre crece al menos un dia salvo con otra vez`() {
        val card = reviewCard(interval = 1, ease = 1.3)
        for (grade in listOf(Grade.HARD, Grade.GOOD, Grade.EASY)) {
            val result = scheduler.review(card, grade, today)
            assertTrue("$grade debe crecer", result.intervalDays >= 2)
        }
    }

    @Test
    fun `los intervalos crecen estrictamente de dificil a bien a facil`() {
        for (interval in listOf(1, 2, 3, 5, 8, 13, 40)) {
            for (ease in listOf(1.3, 1.8, 2.5, 3.5)) {
                val card = reviewCard(interval = interval, ease = ease)
                val hard = scheduler.review(card, Grade.HARD, today).intervalDays
                val good = scheduler.review(card, Grade.GOOD, today).intervalDays
                val easy = scheduler.review(card, Grade.EASY, today).intervalDays
                assertTrue("intervalo $interval, facilidad $ease: $hard < $good < $easy", hard < good && good < easy)
            }
        }
    }

    @Test
    fun `tras el aprendizaje facil da mas dias que bien`() {
        val learned = scheduler.completeLearning(Card(verseId = 1), today)
        assertEquals(2, scheduler.review(learned, Grade.HARD, today).intervalDays)
        assertEquals(3, scheduler.review(learned, Grade.GOOD, today).intervalDays)
        assertEquals(4, scheduler.review(learned, Grade.EASY, today).intervalDays)
    }

    @Test
    fun `primer repaso tras el aprendizaje con bien da tres dias`() {
        val learned = scheduler.completeLearning(Card(verseId = 1), today)
        val result = scheduler.review(learned, Grade.GOOD, today.plusDays(1))
        // 1 × 2.5 = 2.5 → 3 (redondeo hacia arriba en .5)
        assertEquals(3, result.intervalDays)
        assertEquals(today.plusDays(4), result.dueDate)
    }

    @Test
    fun `la facilidad nunca supera el maximo`() {
        var card = reviewCard(interval = 1, ease = 3.4)
        card = scheduler.review(card, Grade.EASY, today)
        assertEquals(3.5, card.easeFactor, 1e-9)
    }

    @Test
    fun `el intervalo respeta el maximo configurado`() {
        val result = scheduler.review(reviewCard(interval = 300, ease = 3.0), Grade.EASY, today)
        assertEquals(365, result.intervalDays)
    }

    // --- Dominado ---

    @Test
    fun `un intervalo de 60 dias o mas marca la tarjeta como dominada`() {
        val before = reviewCard(interval = 24, ease = 2.5)
        val result = scheduler.review(before, Grade.GOOD, today)
        assertEquals(60, result.intervalDays)
        assertEquals(CardStage.MASTERED, result.stage)
        assertTrue(becameMastered(before, result))
    }

    @Test
    fun `por debajo de 60 dias sigue en repaso`() {
        val result = scheduler.review(reviewCard(interval = 23, ease = 2.5), Grade.GOOD, today)
        assertEquals(58, result.intervalDays)
        assertEquals(CardStage.REVIEW, result.stage)
    }

    @Test
    fun `seguir dominada no cuenta como dominar de nuevo`() {
        val mastered = reviewCard(interval = 70).copy(stage = CardStage.MASTERED)
        val result = scheduler.review(mastered, Grade.GOOD, today)
        assertEquals(CardStage.MASTERED, result.stage)
        assertFalse(becameMastered(mastered, result))
    }

    @Test
    fun `con bien constante una tarjeta se domina en pocos repasos`() {
        var card = scheduler.completeLearning(Card(verseId = 1), today)
        var day = today
        var reviews = 0
        while (card.stage != CardStage.MASTERED) {
            day = card.dueDate!!
            card = scheduler.review(card, Grade.GOOD, day)
            reviews++
            check(reviews < 20)
        }
        // 1 → 3 → 8 → 20 → 50 → 125
        assertEquals(5, reviews)
    }

    // --- Configuración ---

    @Test
    fun `el umbral de dominio es configurable`() {
        val custom = Sm2Scheduler(Sm2Config(masteredIntervalDays = 10))
        val result = custom.review(reviewCard(interval = 4), Grade.GOOD, today)
        assertEquals(CardStage.MASTERED, result.stage)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `configuracion invalida se rechaza`() {
        Sm2Config(minEase = 0.5)
    }

    // --- Vencimiento ---

    @Test
    fun `isDue compara la fecha de vencimiento con hoy`() {
        assertTrue(reviewCard(interval = 1).copy(dueDate = today).isDue(today))
        assertTrue(reviewCard(interval = 1).copy(dueDate = today.minusDays(3)).isDue(today))
        assertFalse(reviewCard(interval = 1).copy(dueDate = today.plusDays(1)).isDue(today))
        assertFalse(Card(verseId = 1).isDue(today))
    }
}
