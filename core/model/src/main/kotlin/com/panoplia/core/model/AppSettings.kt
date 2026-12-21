package com.panoplia.core.model

/** Ajustes del usuario (tabla única). Valores iniciales según la sección 9. */
data class AppSettings(
    val bibleVersion: String = DEFAULT_BIBLE_VERSION,
    val readingPlan: ReadingPlanConfig = ReadingPlanConfig(),
    /** Meta de versículos nuevos por semana para semanas sin meta propia (1 a 5). */
    val weeklyGoalDefault: Int = 2,
    val onboardingCompleted: Boolean = false,
) {
    companion object {
        const val DEFAULT_BIBLE_VERSION = "RVR1960"
    }
}
