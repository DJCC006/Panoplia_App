package com.panoplia.domain.progression

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    // 2026-01-14 es miércoles.
    private val today = LocalDate.of(2026, 1, 14)
    private val calculator = StreakCalculator()

    private fun daysAgo(vararg offsets: Long): Set<LocalDate> = offsets.map { today.minusDays(it) }.toSet()

    @Test
    fun `sin actividad la racha es cero`() {
        val streak = calculator.calculate(emptySet(), today)
        assertEquals(0, streak.days)
        assertFalse(streak.activeToday)
    }

    @Test
    fun `cuenta dias seguidos terminando hoy`() {
        val streak = calculator.calculate(daysAgo(0, 1, 2), today)
        assertEquals(3, streak.days)
        assertTrue(streak.activeToday)
    }

    @Test
    fun `hoy sin leer todavia no rompe la racha`() {
        val streak = calculator.calculate(daysAgo(1, 2), today)
        assertEquals(2, streak.days)
        assertFalse(streak.activeToday)
    }

    @Test
    fun `un dia fallado aislado se protege con la racha congelada`() {
        // Lunes 12 fallado; martes 13 y domingo 11 leídos.
        val streak = calculator.calculate(daysAgo(0, 1, 3, 4), today)
        assertEquals(4, streak.days)
        assertEquals(listOf(today.minusDays(2)), streak.frozenDays)
    }

    @Test
    fun `dos dias fallados seguidos rompen la racha`() {
        val streak = calculator.calculate(daysAgo(0, 3, 4, 5), today)
        assertEquals(1, streak.days)
        assertTrue(streak.frozenDays.isEmpty())
    }

    @Test
    fun `solo una racha congelada por semana`() {
        // Semana del lunes 12: fallos el lunes 12 (hace 2) y... usamos la semana anterior:
        // Semana 5-11 ene: fallos el jueves 8 (hace 6) y el sábado 10 (hace 4).
        val active = daysAgo(0, 1, 2, 3, 5, 7, 8, 9)
        val streak = calculator.calculate(active, today)
        // Cuenta 0..3 (4 días), congela sábado 10, cuenta viernes 9 (5),
        // jueves 8 fallado: misma semana, sin congelaciones → se rompe.
        assertEquals(5, streak.days)
        assertEquals(listOf(today.minusDays(4)), streak.frozenDays)
    }

    @Test
    fun `congelaciones en semanas distintas se pueden usar ambas`() {
        // Fallo martes 13 (semana del 12) y fallo sábado 10 (semana del 5).
        val active = daysAgo(0, 2, 3, 5, 6)
        val streak = calculator.calculate(active, today)
        assertEquals(5, streak.days)
        assertEquals(2, streak.frozenDays.size)
    }

    @Test
    fun `sin congelaciones configuradas un fallo rompe la racha`() {
        val strict = StreakCalculator(StreakConfig(freezesPerWeek = 0))
        val streak = strict.calculate(daysAgo(0, 1, 3, 4), today)
        assertEquals(2, streak.days)
    }

    @Test
    fun `ayer fallado se congela provisionalmente mientras hoy sigue abierto`() {
        val streak = calculator.calculate(daysAgo(2, 3), today)
        assertEquals(2, streak.days)
        assertEquals(listOf(today.minusDays(1)), streak.frozenDays)
    }

    @Test
    fun `dos dias sin leer antes de hoy rompen la racha aunque hoy siga abierto`() {
        val streak = calculator.calculate(daysAgo(3, 4), today)
        assertEquals(0, streak.days)
    }
}
