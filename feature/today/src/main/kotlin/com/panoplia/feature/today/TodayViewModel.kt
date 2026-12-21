package com.panoplia.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface TodayUiState {
    data object Loading : TodayUiState
    data class Ready(val summary: TodaySummary) : TodayUiState {
        /** Misiones del MVP completadas (lectura y repaso; la oración llega en la Fase 2). */
        val completedMissions: Int
            get() = listOf(summary.readingDone, summary.dueReviews == 0).count { it }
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
