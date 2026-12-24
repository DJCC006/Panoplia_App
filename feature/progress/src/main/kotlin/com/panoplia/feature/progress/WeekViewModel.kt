package com.panoplia.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import com.panoplia.domain.progression.ArmorStatus
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.PieceStatus
import com.panoplia.domain.srs.NewVersePolicy
import com.panoplia.domain.srs.Retention
import com.panoplia.core.model.repository.WeeklyEntryRepository
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
    /** Repasos de esta semana en "Bien" o "Fácil" (sección 7). */
    val retention: Retention = Retention(0, 0),
    /** Pieza que más y que menos XP ganó esta semana; null si no aplica. */
    val strongest: PieceWeek? = null,
    val weakest: PieceWeek? = null,
    val plan: NextWeekPlan = NextWeekPlan(),
) {
    val totalAttempts: Int get() = attempts.sumOf { it.count }
}

data class PieceWeek(val id: ArmorPieceId, val weekXp: Int, val level: Int)

/** Versículo que se puede elegir para la próxima semana. */
data class PlanCandidate(val verseId: Long, val reference: String, val stage: CardStage)

/** Último paso de la revisión: meta y versículos de la próxima semana. */
data class NextWeekPlan(
    val weekStart: LocalDate? = null,
    /** Lo que se ve: lo editado o lo guardado (o la meta por defecto). */
    val target: Int = 2,
    val selected: List<Long> = emptyList(),
    val candidates: List<PlanCandidate> = emptyList(),
    val minTarget: Int = 1,
    val maxTarget: Int = 5,
    /** La próxima semana ya tiene meta guardada: la revisión está hecha. */
    val saved: Boolean = false,
    val dirty: Boolean = false,
)

/** Intentos de abrir una app ([kind] APP, [target] es el paquete) o un sitio (dominio). */
data class AttemptCount(val target: String, val kind: BlockTargetKind, val count: Int)

/** Borrador del plan de la próxima semana; null = usar lo guardado. */
private data class PlanDraft(
    val weekStart: LocalDate? = null,
    val target: Int? = null,
    val selected: List<Long>? = null,
)

/** null en un campo = "usar lo guardado". Se descarta al cambiar de semana. */
private data class WeekDraft(
    val weekStart: LocalDate? = null,
    val serviceKind: ServiceKind? = null,
    val serviceNote: String? = null,
    val reflection: String? = null,
    val saving: Boolean = false,
)

/**
 * Revisión semanal (sección 7): versículos contra la meta, retención, pieza más fuerte y más
 * débil, acción de servicio (Calzado), reflexión (Yelmo), intentos bloqueados y el plan de la
 * próxima semana (meta y versículos).
 */
@HiltViewModel
class WeekViewModel @Inject constructor(
    private val repository: WeeklyEntryRepository,
    private val monkModeRepository: MonkModeRepository,
    private val sink: ProgressEventSink,
    observeWeeklyGoalStatus: ObserveWeeklyGoalStatus,
    private val timeProvider: TimeProvider,
    private val reviewLogRepository: ReviewLogRepository,
    observeArmorStatus: ObserveArmorStatus,
    private val verseRepository: VerseRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val settingsRepository: SettingsRepository,
    private val policy: NewVersePolicy,
) : ViewModel() {

    private val draft = MutableStateFlow(WeekDraft())
    private val planDraft = MutableStateFlow(PlanDraft())
    private val armor = observeArmorStatus()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val planState: Flow<NextWeekPlan> = timeProvider.observeToday().flatMapLatest { today ->
        val next = today.weekStart().plusWeeks(1)
        combine(
            weeklyGoalRepository.observeTarget(next),
            weeklyGoalRepository.observePlannedVerses(next),
            settingsRepository.observe(),
            verseRepository.observeVersesWithCards(),
            planDraft,
        ) { savedTarget, savedVerses, settings, verses, raw ->
            val d = if (raw.weekStart == next) raw else PlanDraft()
            val target = d.target ?: policy.clampGoal(savedTarget ?: settings.weeklyGoalDefault)
            val selected = (d.selected ?: savedVerses).take(target)
            val candidates = verses
                .filter { it.card.stage == CardStage.NEW || it.card.stage == CardStage.LEARNING || it.verse.id in savedVerses }
                .sortedBy { it.verse.id }
                .map { PlanCandidate(it.verse.id, it.verse.reference, it.card.stage) }
            val known = candidates.map { it.verseId }.toSet()
            NextWeekPlan(
                weekStart = next,
                target = target,
                selected = selected.filter { it in known },
                candidates = candidates,
                minTarget = policy.clampGoal(Int.MIN_VALUE),
                maxTarget = policy.clampGoal(Int.MAX_VALUE),
                saved = savedTarget != null,
                dirty = savedTarget == null || target != savedTarget || selected != savedVerses.take(target),
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val weekStats: Flow<Pair<Retention, ArmorStatus>> = timeProvider.observeToday().flatMapLatest { today ->
        val zone = timeProvider.zone()
        val from = today.weekStart().atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.weekStart().plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()
        combine(reviewLogRepository.observeBetween(from, to), armor) { logs, status -> Retention.of(logs) to status }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<WeekUiState> = timeProvider.observeToday().flatMapLatest { today ->
        val week = today.weekStart()
        val core = combine(repository.observe(week), observeWeeklyGoalStatus(), monkModeRepository.observeAttempts(week, week.plusDays(6)), draft) { saved, goal, attempts, raw ->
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
        combine(core, weekStats, planState) { base, (retention, status), plan ->
            fun PieceStatus.week() = PieceWeek(id, status.weekXp[id] ?: 0, progress.level)
            base.copy(
                retention = retention,
                strongest = status.strongestThisWeek?.week(),
                weakest = status.weakestThisWeek?.week(),
                plan = plan,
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

    private fun editPlan(transform: (PlanDraft, NextWeekPlan) -> PlanDraft) {
        val plan = state.value.plan
        val next = plan.weekStart ?: return
        planDraft.update { d ->
            val base = if (d.weekStart == next) d else PlanDraft(weekStart = next)
            transform(base.copy(target = base.target ?: plan.target, selected = base.selected ?: plan.selected), plan)
        }
    }

    fun changePlanTarget(delta: Int) = editPlan { d, plan ->
        val target = (d.target!! + delta).coerceIn(plan.minTarget, plan.maxTarget)
        d.copy(target = target, selected = d.selected!!.take(target))
    }

    /** Elige o quita un versículo; no deja elegir más que la meta. */
    fun togglePlannedVerse(verseId: Long) = editPlan { d, _ ->
        val selected = d.selected!!
        when {
            verseId in selected -> d.copy(selected = selected - verseId)
            selected.size < d.target!! -> d.copy(selected = selected + verseId)
            else -> d
        }
    }

    fun savePlan() {
        val plan = state.value.plan
        val next = plan.weekStart ?: return
        viewModelScope.launch {
            weeklyGoalRepository.planWeek(next, plan.target, plan.selected)
            planDraft.value = PlanDraft()
        }
    }

    companion object {
        const val PROMPT_COUNT = 4
    }
}
