package com.panoplia.core.model

import java.time.LocalTime

/** Ajustes del usuario (tabla única). Valores iniciales según la sección 9. */
data class AppSettings(
    val bibleVersion: String = DEFAULT_BIBLE_VERSION,
    val readingPlan: ReadingPlanConfig = ReadingPlanConfig(),
    /** Meta de versículos nuevos por semana para semanas sin meta propia (1 a 5). */
    val weeklyGoalDefault: Int = 2,
    val onboardingCompleted: Boolean = false,
    val reminder: ReminderConfig = ReminderConfig(),
) {
    companion object {
        const val DEFAULT_BIBLE_VERSION = "RVR1960"
    }
}

/** Recordatorio diario a hora fija, atado a un hábito existente (sección 6). */
data class ReminderConfig(
    val enabled: Boolean = false,
    val time: LocalTime = LocalTime.of(7, 0),
    /** Hábito al que se ata, por ejemplo "Después del café". Vacío si no hay ninguno. */
    val habit: String = "",
)
