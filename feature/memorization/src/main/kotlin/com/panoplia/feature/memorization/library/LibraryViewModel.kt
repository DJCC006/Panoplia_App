package com.panoplia.feature.memorization.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.repository.VerseRepository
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
    ) : LibraryUiState {
        val dueCount: Int get() = weeklyStatus.pendingReviews
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    verseRepository: VerseRepository,
    observeWeeklyGoalStatus: ObserveWeeklyGoalStatus,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val today = timeProvider.today()

    val state: StateFlow<LibraryUiState> = combine(
        verseRepository.observeVersesWithCards(),
        observeWeeklyGoalStatus(),
    ) { verses, status ->
        LibraryUiState.Ready(today = today, verses = sortForLibrary(verses, today), weeklyStatus = status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState.Loading)

    companion object {
        /** Primero lo que pide acción (vencidos, en aprendizaje, nuevos), después el resto. */
        internal fun sortForLibrary(verses: List<VerseWithCard>, today: LocalDate): List<VerseWithCard> =
            verses.sortedWith(
                compareBy<VerseWithCard> {
                    when {
                        it.card.isDue(today) -> 0
                        it.card.stage == CardStage.LEARNING -> 1
                        it.card.stage == CardStage.NEW -> 2
                        it.card.stage == CardStage.REVIEW -> 3
                        else -> 4
                    }
                }.thenBy { it.card.dueDate ?: LocalDate.MAX }.thenByDescending { it.verse.id },
            )
    }
}
