package com.panoplia.feature.today

import com.panoplia.core.model.ArmorPieceId
import com.panoplia.domain.progression.Rank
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
    /** Rango global de la armadura. */
    val rank: Rank = Rank.E,
    val averageLevel: Double = 1.0,
    /** XP ganado hoy en todas las piezas. */
    val todayXp: Int = 0,
    val closing: ClosingStatus = ClosingStatus(),
    /** Acción de servicio y reflexión de esta semana. */
    val serviceDone: Boolean = false,
    val reflectionDone: Boolean = false,
    /** Domingo: toca la revisión semanal (sección 7). */
    val reviewDay: Boolean = false,
    /** La próxima semana ya tiene meta: la revisión está hecha. */
    val nextWeekPlanned: Boolean = false,
    /** Nivel de cada pieza, en el orden de la armadura (cuadrícula «Stats»). */
    val pieceLevels: List<PieceLevel> = emptyList(),
    /** Avance (0–1) hacia el siguiente rango, contando el XP dentro de cada nivel (anillo del avatar). */
    val rankProgress: Float = 0f,
)

data class PieceLevel(val id: ArmorPieceId, val level: Int)

/** Check-in nocturno de las reglas de vida. Sin reglas, Hoy no muestra el cierre. */
data class ClosingStatus(val total: Int = 0, val checkedIn: Boolean = false, val kept: Int = 0)

/** Siguiente paso del ciclo diario (sección 7): lectura, repaso, oración y versículo nuevo opcional. */
enum class TodayAction { READ, REVIEW, PRAY, LEARN_NEW }
