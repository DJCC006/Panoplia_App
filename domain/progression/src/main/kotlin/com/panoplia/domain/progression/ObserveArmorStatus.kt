package com.panoplia.domain.progression

import com.panoplia.core.common.DispatcherProvider
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

data class PieceStatus(
    val id: ArmorPieceId,
    val totalXp: Int,
    val progress: LevelProgress,
)

data class ArmorStatus(
    /** Siempre las siete piezas, en el orden de [ArmorPieces.ALL]. */
    val pieces: List<PieceStatus>,
    val rank: Rank,
    val averageLevel: Double,
    val totalXp: Int,
    val todayXp: Int,
    /** Solo los últimos [HISTORY_SIZE] premios de XP, del más reciente al más antiguo (D-057). */
    val history: List<XpAward>,
    /** XP ganado por cada pieza en la semana actual (lunes a hoy); siempre las siete. */
    val weekXp: Map<ArmorPieceId, Int> = emptyMap(),
) {
    fun piece(id: ArmorPieceId): PieceStatus = pieces.first { it.id == id }

    /** La pieza que más XP ganó esta semana, o null si ninguna ganó (revisión semanal). */
    val strongestThisWeek: PieceStatus?
        get() = pieces.filter { (weekXp[it.id] ?: 0) > 0 }
            .maxWithOrNull(compareBy<PieceStatus> { weekXp[it.id] ?: 0 }.thenBy { it.totalXp })

    /** La que menos ganó esta semana; a igualdad, la de menos XP total. */
    val weakestThisWeek: PieceStatus?
        get() = pieces.minWithOrNull(compareBy<PieceStatus> { weekXp[it.id] ?: 0 }.thenBy { it.totalXp })
            ?.takeIf { it != strongestThisWeek }

    /**
     * Avance (0–1) del rango actual al siguiente. Cuenta el XP dentro de cada nivel para que el
     * avance se note antes de subir de nivel; en el rango S siempre vale 1.
     */
    val rankProgress: Float
        get() {
            val next = Rank.entries.getOrNull(rank.ordinal + 1) ?: return 1f
            if (pieces.isEmpty()) return 0f
            val effective = pieces.map { it.progress.level + it.progress.fraction.toDouble() }.average()
            val from = rank.minAverageLevel
            return ((effective - from) / (next.minAverageLevel - from)).toFloat().coerceIn(0f, 1f)
        }

    companion object {
        const val HISTORY_SIZE = 5
    }
}

/** Calcula la armadura a partir del registro de eventos (niveles, rango, XP de hoy, últimas actividades). */
class ObserveArmorStatus @Inject constructor(
    private val repository: ProgressEventRepository,
    private val calculator: XpCalculator,
    private val curve: LevelCurve,
    private val timeProvider: TimeProvider,
    private val dispatchers: DispatcherProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<ArmorStatus> = combine(repository.observeAll(), timeProvider.observeToday()) { events, today ->
        val awards = calculator.awards(events)
        val byPiece = awards.groupBy { it.piece }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val pieces = ArmorPieces.ALL.map { id ->
            val xp = byPiece[id] ?: 0
            PieceStatus(id, xp, curve.progressFor(xp))
        }
        val average = pieces.map { it.progress.level }.average()
        ArmorStatus(
            pieces = pieces,
            rank = Rank.forAverageLevel(average),
            averageLevel = average,
            totalXp = awards.sumOf { it.amount },
            todayXp = awards.filter { it.date == today }.sumOf { it.amount },
            history = awards.takeLast(ArmorStatus.HISTORY_SIZE).asReversed(),
            weekXp = awards.filter { it.date >= today.weekStart() && it.date <= today }
                .groupBy { it.piece }.mapValues { (_, list) -> list.sumOf { it.amount } }
                .let { week -> ArmorPieces.ALL.associateWith { week[it] ?: 0 } },
        )
    }
        // Recalcula todo el registro: fuera del hilo de la interfaz para que no trabe (D-057).
        .flowOn(dispatchers.default)
        .distinctUntilChanged()
}
