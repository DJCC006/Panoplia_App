package com.panoplia.feature.armor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.domain.progression.ArmorStatus
import com.panoplia.domain.progression.ObserveArmorStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface ArmorUiState {
    data object Loading : ArmorUiState
    data class Ready(val status: ArmorStatus) : ArmorUiState {
        /** Solo los premios más recientes: el historial completo se recalcula siempre desde los eventos. */
        val recentHistory get() = status.history.take(HISTORY_LIMIT)
    }

    companion object {
        const val HISTORY_LIMIT = 30
    }
}

@HiltViewModel
class ArmorViewModel @Inject constructor(
    observeArmorStatus: ObserveArmorStatus,
) : ViewModel() {
    val uiState: StateFlow<ArmorUiState> = observeArmorStatus()
        .map<ArmorStatus, ArmorUiState> { ArmorUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArmorUiState.Loading)
}
