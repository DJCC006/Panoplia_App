package com.panoplia.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.domain.srs.NewVerseDecision
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface TodayUiState {
    data object Loading : TodayUiState
    data class Ready(val summary: TodaySummary) : TodayUiState {
        /** Misiones completadas: lectura, repaso y oración. */
        val completedMissions: Int
            get() = listOf(summary.readingDone, summary.dueReviews == 0, summary.prayerMinutes > 0).count { it }

        /** Se ofrece un versículo nuevo solo si no se llegó a la meta y no hay exceso de repasos. */
        val offerNewVerse: Boolean get() = summary.newVerseDecision == NewVerseDecision.ALLOWED

        /** Lo que hace "Empezar sesión": el primer paso pendiente, o null si el día está completo. */
        val nextAction: TodayAction?
            get() = when {
                !summary.readingDone -> TodayAction.READ
                summary.dueReviews > 0 -> TodayAction.REVIEW
                summary.prayerMinutes == 0 -> TodayAction.PRAY
                offerNewVerse -> TodayAction.LEARN_NEW
                else -> null
            }
    }
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    observeToday: ObserveTodayUseCase,
) : ViewModel() {

    val uiState: StateFlow<TodayUiState> = observeToday()
        .map<TodaySummary, TodayUiState> { TodayUiState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayUiState.Loading,
        )
}
