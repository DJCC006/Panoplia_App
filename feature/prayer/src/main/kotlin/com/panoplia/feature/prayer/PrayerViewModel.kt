package com.panoplia.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.stopwatch
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.PrayerJournalRepository
import com.panoplia.core.model.repository.PrayerRepository
import com.panoplia.domain.monkmode.ObserveLockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PrayerError { MINUTES_INVALID, TIMER_REQUIRED }

data class PrayerUiState(
    val loading: Boolean = true,
    /** Minutos ya registrados hoy. */
    val todayMinutes: Int = 0,
    /** Peticiones sin responder, para la tarjeta del diario. */
    val pendingRequests: Int = 0,
    /** Minutos de temporizador que faltan para el bloqueo matutino; 0 si no está activo. */
    val requiredMinutes: Int = 0,
    val minutes: String = "",
    val note: String = "",
    val timerRunning: Boolean = false,
    val elapsedSeconds: Long = 0,
    val saving: Boolean = false,
    val error: PrayerError? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PrayerViewModel @Inject constructor(
    private val prayerRepository: PrayerRepository,
    private val journalRepository: PrayerJournalRepository,
    private val progressEventSink: ProgressEventSink,
    private val observeLockStatus: ObserveLockStatus,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(PrayerUiState())
    val state: StateFlow<PrayerUiState> = _state.asStateFlow()

    private var minutesEdited = false
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            combine(timeProvider.observeToday().flatMapLatest(prayerRepository::observeLogs), observeLockStatus()) { logs, status ->
                val done = logs.sumOf { it.minutes }
                done to if (status.isLocked) maxOf(0, status.config.minPrayerMinutes - done) else 0
            }.collect { (done, required) ->
                _state.update { it.copy(loading = false, todayMinutes = done, requiredMinutes = required) }
            }
        }
        viewModelScope.launch {
            journalRepository.observeRequests().collect { requests -> _state.update { it.copy(pendingRequests = requests.count { r -> !r.answered }) } }
        }
    }

    fun onMinutesChange(value: String) {
        minutesEdited = true
        _state.update { it.copy(minutes = value.filter(Char::isDigit).take(3), error = null) }
    }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value.take(NOTE_MAX_LENGTH)) }

    fun toggleTimer() {
        if (timerJob?.isActive == true) {
            timerJob?.cancel()
            _state.update { it.copy(timerRunning = false) }
            return
        }
        _state.update { it.copy(timerRunning = true) }
        timerJob = viewModelScope.launch {
            timeProvider.stopwatch(alreadyElapsed = _state.value.elapsedSeconds).collect { elapsed ->
                _state.update {
                    it.copy(
                        elapsedSeconds = elapsed,
                        minutes = if (minutesEdited) it.minutes else minutesFor(elapsed).toString(),
                        error = it.error.takeUnless { error -> error == PrayerError.TIMER_REQUIRED },
                    )
                }
            }
        }
    }

    fun save() {
        val current = _state.value
        if (current.saving) return
        // Con el bloqueo activo cuenta el temporizador: escribir los minutos a mano no lo salta.
        if (current.elapsedSeconds < current.requiredMinutes * 60L) {
            _state.update { it.copy(error = PrayerError.TIMER_REQUIRED) }
            return
        }
        val typed = current.minutes.toIntOrNull()
        if (typed == null || typed !in 1..MAX_MINUTES) {
            _state.update { it.copy(error = PrayerError.MINUTES_INVALID) }
            return
        }
        val minutes = maxOf(typed, current.requiredMinutes)
        timerJob?.cancel()
        _state.update { it.copy(saving = true, timerRunning = false) }
        viewModelScope.launch {
            val today = timeProvider.today()
            prayerRepository.log(PrayerLog(date = today, minutes = minutes, note = current.note.trim().ifEmpty { null }))
            progressEventSink.emit(ProgressEvent.PrayerLogged(date = today, minutes = minutes))
            minutesEdited = false
            _state.update { it.copy(saving = false, minutes = "", note = "", elapsedSeconds = 0, error = null) }
        }
    }

    companion object {
        const val NOTE_MAX_LENGTH = 500
        const val MAX_MINUTES = 600

        private fun minutesFor(elapsedSeconds: Long): Int = maxOf(1, ((elapsedSeconds + 59) / 60).toInt())
    }
}
