package com.panoplia.feature.memorization.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import com.panoplia.core.common.weekStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import com.panoplia.domain.srs.WeeklyGoalStatus
import com.panoplia.domain.srs.isDue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Ready(
        val today: LocalDate,
        val verses: List<VerseWithCard>,
        val weeklyStatus: WeeklyGoalStatus,
        /** Versículos elegidos en la revisión semanal para esta semana. */
        val planned: Set<Long> = emptySet(),
    ) : LibraryUiState {
        val dueCount: Int get() = weeklyStatus.pendingReviews
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    verseRepository: VerseRepository,
    observeWeeklyGoalStatus: ObserveWeeklyGoalStatus,
    timeProvider: TimeProvider,
    weeklyGoalRepository: WeeklyGoalRepository,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val planned = timeProvider.observeToday()
        .flatMapLatest { weeklyGoalRepository.observePlannedVerses(it.weekStart()) }
        .map { it.toSet() }

    val state: StateFlow<LibraryUiState> = combine(
        verseRepository.observeVersesWithCards(),
        observeWeeklyGoalStatus(),
        timeProvider.observeToday(),
        planned,
    ) { verses, status, today, planned ->
        LibraryUiState.Ready(today = today, verses = sortForLibrary(verses, today, planned), weeklyStatus = status, planned = planned)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState.Loading)

    companion object {
        /**
         * Primero lo que pide acción (vencidos, elegidos para esta semana sin aprender, en
         * aprendizaje, nuevos), después el resto.
         */
        internal fun sortForLibrary(verses: List<VerseWithCard>, today: LocalDate, planned: Set<Long> = emptySet()): List<VerseWithCard> =
            verses.sortedWith(
                compareBy<VerseWithCard> {
                    val unlearned = it.card.stage == CardStage.NEW || it.card.stage == CardStage.LEARNING
                    when {
                        it.card.isDue(today) -> 0
                        unlearned && it.verse.id in planned -> 1
                        it.card.stage == CardStage.LEARNING -> 2
                        it.card.stage == CardStage.NEW -> 3
                        it.card.stage == CardStage.REVIEW -> 4
                        else -> 5
                    }
                }.thenBy { it.card.dueDate ?: LocalDate.MAX }.thenByDescending { it.verse.id },
            )
    }
}
