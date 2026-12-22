package com.panoplia.feature.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.stopwatch
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.domain.monkmode.ObserveLockStatus
import com.panoplia.domain.reading.PlanSuggestion
import com.panoplia.domain.reading.ReadingPlanner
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
import java.time.LocalDate
import javax.inject.Inject

enum class ReadingError { PASSAGE_REQUIRED, MINUTES_INVALID, TIMER_REQUIRED }

data class ReadingUiState(
    val loading: Boolean = true,
    val suggestion: PlanSuggestion = PlanSuggestion.Free,
    /** Lectura ya registrada hoy, si la hay. */
    val todayLog: ReadingLog? = null,
    val passage: String = "",
    val minutes: String = "",
    val note: String = "",
    val timerRunning: Boolean = false,
    val elapsedSeconds: Long = 0,
    /** Minutos de temporizador que exige el bloqueo matutino; 0 si no está activo. */
    val requiredMinutes: Int = 0,
    val saving: Boolean = false,
    val error: ReadingError? = null,
) {
    val isDone: Boolean get() = todayLog != null
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReadingViewModel @Inject constructor(
    private val readingRepository: ReadingRepository,
    private val settingsRepository: SettingsRepository,
    private val progressEventSink: ProgressEventSink,
    private val planner: ReadingPlanner,
    private val observeLockStatus: ObserveLockStatus,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(ReadingUiState())
    val state: StateFlow<ReadingUiState> = _state.asStateFlow()

    private var passageEdited = false
    private var minutesEdited = false
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            observeLockStatus().collect { status ->
                _state.update { it.copy(requiredMinutes = if (status.isLocked) status.config.minReadingMinutes else 0) }
            }
        }
        viewModelScope.launch {
            timeProvider.observeToday().flatMapLatest { today ->
                combine(
                    settingsRepository.observe(),
                    readingRepository.observeReadingDates(),
                    readingRepository.observeLog(today),
                ) { settings, dates, log ->
                    suggestionFor(settings.readingPlan, dates, today) to log
                }
            }.collect { (suggestion, log) ->
                // Empezó otro día: lo ya registrado ayer no debe quedar en el formulario de hoy.
                // Si ayer no se registró, se conserva lo escrito.
                if (_state.value.isDone && log == null) resetForm()
                _state.update { current ->
                    val suggestedPassage = (suggestion as? PlanSuggestion.Read)?.passage?.label()
                    current.copy(
                        loading = false,
                        suggestion = suggestion,
                        todayLog = log,
                        passage = if (!passageEdited && suggestedPassage != null) suggestedPassage else current.passage,
                    )
                }
            }
        }
    }

    private fun resetForm() {
        timerJob?.cancel()
        passageEdited = false
        minutesEdited = false
        _state.update { ReadingUiState(requiredMinutes = it.requiredMinutes) }
    }

    /** El avance cuenta días con lectura desde el inicio del plan, sin contar hoy. */
    private fun suggestionFor(plan: ReadingPlanConfig, dates: Set<LocalDate>, today: LocalDate): PlanSuggestion {
        val completed = dates.count { date ->
            date.isBefore(today) && (plan.startDate == null || !date.isBefore(plan.startDate))
        }
        return planner.suggestion(plan, completed)
    }

    fun onPassageChange(value: String) {
        passageEdited = true
        _state.update { it.copy(passage = value, error = null) }
    }

    fun onMinutesChange(value: String) {
        minutesEdited = true
        _state.update { it.copy(minutes = value.filter(Char::isDigit).take(3), error = null) }
    }

    fun onNoteChange(value: String) {
        // Nota de una línea (sección 6).
        _state.update { it.copy(note = value.replace('\n', ' ').take(NOTE_MAX_LENGTH)) }
    }

    fun toggleTimer() {
        if (timerJob?.isActive == true) {
            timerJob?.cancel()
            _state.update { it.copy(timerRunning = false) }
            return
        }
        _state.update { it.copy(timerRunning = true) }
        timerJob = viewModelScope.launch {
            timeProvider.stopwatch(alreadyElapsed = _state.value.elapsedSeconds).collect { elapsed ->
                _state.update { current ->
                    current.copy(
                        elapsedSeconds = elapsed,
                        minutes = if (minutesEdited) current.minutes else minutesFor(elapsed).toString(),
                        error = current.error.takeUnless { it == ReadingError.TIMER_REQUIRED },
                    )
                }
            }
        }
    }

    fun markAsRead() {
        val current = _state.value
        if (current.saving || current.isDone) return
        val passage = current.passage.trim()
        val minutes = current.minutes.toIntOrNull()
        val error = when {
            passage.isEmpty() -> ReadingError.PASSAGE_REQUIRED
            current.elapsedSeconds < current.requiredMinutes * 60L -> ReadingError.TIMER_REQUIRED
            minutes == null || minutes !in 1..MAX_MINUTES -> ReadingError.MINUTES_INVALID
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        timerJob?.cancel()
        _state.update { it.copy(saving = true, timerRunning = false) }
        viewModelScope.launch {
            val today = timeProvider.today()
            val note = current.note.trim().ifEmpty { null }
            readingRepository.log(ReadingLog(date = today, passage = passage, minutes = minutes!!, note = note))
            progressEventSink.emit(ProgressEvent.ReadingCompleted(date = today, minutes = minutes, hasNote = note != null))
            _state.update { it.copy(saving = false) }
        }
    }

    companion object {
        const val NOTE_MAX_LENGTH = 140
        const val MAX_MINUTES = 600

        /** Minutos redondeados hacia arriba, al menos 1. */
        fun minutesFor(elapsedSeconds: Long): Int = maxOf(1, ((elapsedSeconds + 59) / 60).toInt())
    }
}
