package com.panoplia.domain.srs

/**
 * Parámetros del SM-2 simplificado. Son valores iniciales: deben poder ajustarse
 * sin cambiar el algoritmo (sección 0).
 */
data class Sm2Config(
    val initialEase: Double = 2.5,
    val minEase: Double = 1.3,
    val maxEase: Double = 3.5,
    /** Intervalo tras terminar la sesión de aprendizaje. */
    val firstIntervalDays: Int = 1,
    /** "Otra vez" reinicia a este intervalo. */
    val againIntervalDays: Int = 1,
    val againEasePenalty: Double = 0.20,
    val hardEasePenalty: Double = 0.15,
    val easyEaseBonus: Double = 0.15,
    /** "Difícil" crece con este multiplicador en lugar del factor de facilidad. */
    val hardMultiplier: Double = 1.2,
    /** "Fácil" multiplica además por este bonus. */
    val easyBonus: Double = 1.3,
    /** Un intervalo de este tamaño o mayor marca el versículo como Dominado. */
    val masteredIntervalDays: Int = 60,
    val maxIntervalDays: Int = 365,
) {
    init {
        require(minEase in 1.0..maxEase) { "minEase debe estar entre 1.0 y maxEase" }
        require(initialEase in minEase..maxEase) { "initialEase fuera de rango" }
        require(firstIntervalDays >= 1 && againIntervalDays >= 1) { "Los intervalos mínimos son de 1 día" }
        require(hardMultiplier >= 1.0 && easyBonus >= 1.0) { "Los multiplicadores deben ser >= 1" }
        require(masteredIntervalDays in 1..maxIntervalDays) { "masteredIntervalDays fuera de rango" }
    }
}
