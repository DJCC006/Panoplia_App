package com.panoplia.feature.today

import java.time.LocalDate

/** Datos del día que la pantalla Hoy necesita, ya calculados. */
data class TodaySummary(
    val date: LocalDate,
    val readingDone: Boolean,
    val readingPassage: String?,
    val dueReviews: Int,
    val streakDays: Int,
    /** true si hoy aún no hay lectura y la racha depende de leer hoy. */
    val streakAtRisk: Boolean,
)
