package com.panoplia.domain.progression

/** Nivel alcanzado con una cantidad de XP y cuánto falta para el siguiente. */
data class LevelProgress(
    val level: Int,
    /** XP acumulado dentro del nivel actual. */
    val xpIntoLevel: Int,
    /** XP que cuesta pasar del nivel actual al siguiente. */
    val xpForNextLevel: Int,
) {
    val fraction: Float get() = if (xpForNextLevel == 0) 0f else xpIntoLevel.toFloat() / xpForNextLevel
}

/** Curva de niveles (sección 4): pasar del nivel n al n+1 cuesta `xpPerLevelStep × n`. */
data class LevelCurve(val xpPerLevelStep: Int = 100) {
    init {
        require(xpPerLevelStep > 0) { "xpPerLevelStep debe ser positivo" }
    }

    fun costToAdvanceFrom(level: Int): Int = xpPerLevelStep * level

    fun progressFor(totalXp: Int): LevelProgress {
        var level = 1
        var remaining = totalXp.coerceAtLeast(0)
        while (remaining >= costToAdvanceFrom(level)) {
            remaining -= costToAdvanceFrom(level)
            level++
        }
        return LevelProgress(level, remaining, costToAdvanceFrom(level))
    }
}

/** Rango global, del nivel promedio de las piezas (sección 4). */
enum class Rank(val minAverageLevel: Int) {
    E(1), D(5), C(10), B(15), A(20), S(30);

    companion object {
        /** El promedio se redondea hacia abajo: el rango se gana, no se adelanta. */
        fun forAverageLevel(average: Double): Rank {
            val level = average.toInt()
            return entries.last { level >= it.minAverageLevel }
        }
    }
}
