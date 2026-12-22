package com.panoplia.feature.today

import com.panoplia.domain.srs.NewVerseDecision
import java.time.LocalDate

/** Datos del día que la pantalla Hoy necesita, ya calculados. */
data class TodaySummary(
    val date: LocalDate,
    val readingDone: Boolean,
    val readingPassage: String?,
    val dueReviews: Int,
    /** Minutos de oración registrados hoy. */
    val prayerMinutes: Int,
    val streakDays: Int,
    /** true si hoy aún no hay lectura y la racha depende de leer hoy. */
    val streakAtRisk: Boolean,
    val weeklyTarget: Int = 2,
    val weeklyLearned: Int = 0,
    val newVerseDecision: NewVerseDecision = NewVerseDecision.ALLOWED,
)

/** Siguiente paso del ciclo diario (sección 7): lectura, repaso, oración y versículo nuevo opcional. */
enum class TodayAction { READ, REVIEW, PRAY, LEARN_NEW }
