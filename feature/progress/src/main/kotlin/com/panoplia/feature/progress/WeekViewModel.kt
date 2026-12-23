package com.panoplia.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.WeeklyEntryRepository
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.IsoFields
import javax.inject.Inject

data class WeekUiState(
    val loading: Boolean = true,
    val weekStart: LocalDate? = null,
    val learned: Int = 0,
    val target: Int = 0,
    val saved: WeeklyEntry? = null,
    /** Lo que se ve en el formulario: lo editado o lo guardado. */
    val serviceKind: ServiceKind? = null,
    val serviceNote: String = "",
    val reflection: String = "",
    /** Índice de la pregunta de la reflexión; cambia cada semana. */
    val promptIndex: Int = 0,
    val serviceDirty: Boolean = false,
    val reflectionDirty: Boolean = false,
    val saving: Boolean = false,
    /** Intentos de abrir lo bloqueado esta semana, por objetivo, de más a menos. */
    val attempts: List<AttemptCount> = emptyList(),
) {
    val totalAttempts: Int get() = attempts.sumOf { it.count }
}

/** Intentos de abrir una app ([kind] APP, [target] es el paquete) o un sitio (dominio). */
data class AttemptCount(val target: String, val kind: BlockTargetKind, val count: Int)

/** null en un campo = "usar lo guardado". Se descarta al cambiar de semana. */
private data class WeekDraft(
    val weekStart: LocalDate? = null,
    val serviceKind: ServiceKind? = null,
    val serviceNote: String? = null,
    val reflection: String? = null,
    val saving: Boolean = false,
)

/**
 * Esta semana: meta de versículos, acción de servicio (Calzado) y reflexión (Yelmo). Es el
 * comienzo de la revisión semanal de la Fase 3.
 */
@HiltViewModel
class WeekViewModel @Inject constructor(
    private val repository: WeeklyEntryRepository,
    private val monkModeRepository: MonkModeRepository,
    private val sink: ProgressEventSink,
    observeWeeklyGoalStatus: ObserveWeeklyGoalStatus,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val draft = MutableStateFlow(WeekDraft())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<WeekUiState> = timeProvider.observeToday().flatMapLatest { today ->
        val week = today.weekStart()
        combine(repository.observe(week), observeWeeklyGoalStatus(), monkModeRepository.observeAttempts(week, week.plusDays(6)), draft) { saved, goal, attempts, raw ->
            val d = if (raw.weekStart == week) raw else WeekDraft(saving = raw.saving)
            val kind = d.serviceKind ?: saved.serviceKind
            val note = d.serviceNote ?: saved.serviceNote.orEmpty()
            val reflection = d.reflection ?: saved.reflection.orEmpty()
            WeekUiState(
                loading = false,
                weekStart = week,
                learned = goal.learned,
                target = goal.target,
                saved = saved,
                serviceKind = kind,
                serviceNote = note,
                reflection = reflection,
                promptIndex = week.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) % PROMPT_COUNT,
                serviceDirty = kind != saved.serviceKind || note.trim() != saved.serviceNote.orEmpty(),
                reflectionDirty = reflection.trim() != saved.reflection.orEmpty(),
                saving = d.saving,
                attempts = attempts.groupBy { it.target to it.kind }
                    .map { (key, list) -> AttemptCount(key.first, key.second, list.size) }
                    .sortedWith(compareByDescending<AttemptCount> { it.count }.thenBy { it.target }),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeekUiState())

    private fun editDraft(transform: (WeekDraft) -> WeekDraft) {
        val week = state.value.weekStart ?: return
        draft.update { d -> transform(if (d.weekStart == week) d else WeekDraft(weekStart = week)) }
    }

    fun selectServiceKind(kind: ServiceKind) = editDraft { it.copy(serviceKind = kind) }
    fun onServiceNoteChange(text: String) = editDraft { it.copy(serviceNote = text.take(WeeklyEntry.NOTE_MAX_LENGTH)) }
    fun onReflectionChange(text: String) = editDraft { it.copy(reflection = text.take(WeeklyEntry.REFLECTION_MAX_LENGTH)) }

    fun saveService() {
        val current = state.value
        val week = current.weekStart ?: return
        val kind = current.serviceKind ?: return
        if (current.saving) return
        draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val today = timeProvider.today()
            repository.saveServiceAction(week, kind, current.serviceNote, today)
            // El XP cuenta una vez por semana; corregir el tipo o la nota no emite otro evento.
            if (current.saved?.serviceDone != true) sink.emit(ProgressEvent.ServiceActionDone(today))
            draft.update { it.copy(serviceKind = null, serviceNote = null, saving = false) }
        }
    }

    fun saveReflection() {
        val current = state.value
        val week = current.weekStart ?: return
        val text = current.reflection.trim()
        if (text.isEmpty() || current.saving) return
        draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val today = timeProvider.today()
            repository.saveReflection(week, text, today)
            if (current.saved?.reflectionDone != true) sink.emit(ProgressEvent.WeeklyReflectionWritten(today))
            draft.update { it.copy(reflection = null, saving = false) }
        }
    }

    companion object {
        const val PROMPT_COUNT = 4
    }
}
