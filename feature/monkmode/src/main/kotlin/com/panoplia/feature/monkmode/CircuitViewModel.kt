package com.panoplia.feature.monkmode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.stopwatch
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.domain.monkmode.LockStatus
import com.panoplia.domain.monkmode.ObserveLockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import javax.inject.Inject

/** Salida de emergencia en curso: espera y frase de compromiso. */
data class EmergencyState(val secondsLeft: Int, val typed: String = "", val mismatch: Boolean = false) {
    val canConfirm: Boolean get() = secondsLeft == 0
}

data class CircuitUiState(
    val status: LockStatus? = null,
    val emergency: EmergencyState? = null,
)

@HiltViewModel
class CircuitViewModel @Inject constructor(
    private val repository: MonkModeRepository,
    private val observeLockStatus: ObserveLockStatus,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(CircuitUiState())
    val state: StateFlow<CircuitUiState> = _state.asStateFlow()
    private var countdown: Job? = null

    init {
        viewModelScope.launch {
            observeLockStatus().collect { status ->
                if (!status.isLocked) cancelEmergency()
                _state.update { it.copy(status = status) }
            }
        }
    }

    /** Empieza la espera. Cancelar y volver a empezar la reinicia. */
    fun startEmergency() {
        if (_state.value.status?.isLocked != true || _state.value.emergency != null) return
        _state.update { it.copy(emergency = EmergencyState(EMERGENCY_WAIT_SECONDS)) }
        countdown = viewModelScope.launch {
            timeProvider.stopwatch().collect { elapsed ->
                val left = maxOf(0, EMERGENCY_WAIT_SECONDS - elapsed.toInt())
                _state.update { it.copy(emergency = it.emergency?.copy(secondsLeft = left)) }
                if (left == 0) countdown?.cancel()
            }
        }
    }

    fun onPhraseChange(value: String) = _state.update { it.copy(emergency = it.emergency?.copy(typed = value, mismatch = false)) }

    fun cancelEmergency() {
        countdown?.cancel()
        _state.update { it.copy(emergency = null) }
    }

    fun confirmEmergency(phrase: String) {
        val emergency = _state.value.emergency ?: return
        if (!emergency.canConfirm) return
        if (normalize(emergency.typed) != normalize(phrase)) {
            _state.update { it.copy(emergency = emergency.copy(mismatch = true)) }
            return
        }
        viewModelScope.launch { repository.registerEmergencyExit(timeProvider.today(), timeProvider.now().toEpochMilli()) }
    }

    companion object {
        const val EMERGENCY_WAIT_SECONDS = 60

        /** Ignora mayúsculas, tildes, puntuación y espacios de más: la fricción es escribirla, no la ortografía. */
        private fun normalize(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .replace(Regex("[^a-z]+"), " ")
                .trim()
    }
}
