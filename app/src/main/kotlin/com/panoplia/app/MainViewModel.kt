package com.panoplia.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.domain.monkmode.ObserveLockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Solo decide la pantalla inicial: primera vez o Hoy. */
sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val showOnboarding: Boolean) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    observeLockStatus: ObserveLockStatus,
) : ViewModel() {
    /** Se lee una vez: terminar el flujo de primera vez no debe reconstruir la navegación. */
    val state: StateFlow<MainUiState> = flow {
        emit(MainUiState.Ready(showOnboarding = !settingsRepository.observe().first().onboardingCompleted))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    /** Bloqueo matutino activo: :app lleva al circuito y muestra un aviso para volver a él. */
    val locked: StateFlow<Boolean> = observeLockStatus().map { it.isLocked }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
