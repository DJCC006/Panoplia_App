package com.panoplia.domain.progression

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    /** Premios de XP del más reciente al más antiguo. */
    val history: List<XpAward>,
) {
    fun piece(id: ArmorPieceId): PieceStatus = pieces.first { it.id == id }
}

/** Calcula la armadura a partir del registro de eventos (niveles, rango, XP de hoy, historial). */
class ObserveArmorStatus @Inject constructor(
    private val repository: ProgressEventRepository,
    private val calculator: XpCalculator,
    private val curve: LevelCurve,
    private val timeProvider: TimeProvider,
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
            history = awards.asReversed(),
        )
    }.distinctUntilChanged()
}
