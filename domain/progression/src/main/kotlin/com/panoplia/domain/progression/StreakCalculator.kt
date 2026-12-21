package com.panoplia.domain.progression

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class StreakConfig(
    /** Días fallados que una "racha congelada" puede proteger por semana (lunes a domingo). */
    val freezesPerWeek: Int = 1,
) {
    init {
        require(freezesPerWeek >= 0) { "freezesPerWeek no puede ser negativo" }
    }
}

data class Streak(
    /** Días con actividad que cuentan en la racha actual. */
    val days: Int,
    /** true si hoy ya hay actividad registrada. */
    val activeToday: Boolean,
    /** Días fallados que fueron cubiertos por una racha congelada. */
    val frozenDays: List<LocalDate>,
)

/**
 * Racha de días seguidos con actividad (sección 6). Reglas:
 * - Hoy sin actividad todavía no rompe la racha: el día no ha terminado.
 * - Un día fallado aislado se cubre con una racha congelada si quedan en esa semana.
 * - Dos días fallados seguidos rompen la racha.
 * - Si ayer se falló y hoy aún no hay actividad, ayer se muestra congelado de forma
 *   provisional: leer hoy mantiene la racha.
 */
class StreakCalculator(private val config: StreakConfig = StreakConfig()) {

    fun calculate(activeDates: Set<LocalDate>, today: LocalDate): Streak {
        val activeToday = today in activeDates
        var cursor = if (activeToday) today else today.minusDays(1)
        var days = 0
        val frozen = mutableListOf<LocalDate>()
        val freezesUsed = mutableMapOf<LocalDate, Int>()

        while (true) {
            if (cursor in activeDates) {
                days++
            } else {
                val week = cursor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val used = freezesUsed[week] ?: 0
                val previousDayActive = cursor.minusDays(1) in activeDates
                // Se congela si hay racha a ambos lados del hueco. Ayer también puede
                // congelarse si hoy aún no hay lectura: hoy sigue abierto.
                val protectsSomething = days > 0 || (!activeToday && cursor == today.minusDays(1))
                if (protectsSomething && previousDayActive && used < config.freezesPerWeek) {
                    freezesUsed[week] = used + 1
                    frozen += cursor
                } else {
                    break
                }
            }
            cursor = cursor.minusDays(1)
        }
        return Streak(days = days, activeToday = activeToday, frozenDays = frozen)
    }
}
