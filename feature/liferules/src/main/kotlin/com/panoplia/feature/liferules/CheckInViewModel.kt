package com.panoplia.feature.liferules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.LifeRuleRepository
import com.panoplia.domain.progression.ObserveArmorStatus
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
import javax.inject.Inject

data class CheckInUiState(
    val loading: Boolean = true,
    val date: LocalDate? = null,
    val rules: List<LifeRule> = emptyList(),
    /** Lo que se ve marcado: lo editado, o lo guardado, o "no". */
    val kept: Map<Long, Boolean> = emptyMap(),
    /** true si hoy ya se guardó un check-in. */
    val checkedIn: Boolean = false,
    /** true si hay cambios sin guardar. */
    val dirty: Boolean = false,
    val todayXp: Int = 0,
    val saving: Boolean = false,
    val justSaved: Boolean = false,
) {
    val keptCount: Int get() = rules.count { kept[it.id] == true }
}

private data class Edits(val date: LocalDate? = null, val values: Map<Long, Boolean> = emptyMap(), val saving: Boolean = false, val justSaved: Boolean = false)

/** Check-in nocturno (sección 7, cierre del día): qué reglas de vida se cumplieron hoy. */
@HiltViewModel
class CheckInViewModel @Inject constructor(
    private val repository: LifeRuleRepository,
    private val sink: ProgressEventSink,
    observeArmorStatus: ObserveArmorStatus,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val edits = MutableStateFlow(Edits())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<CheckInUiState> = timeProvider.observeToday().flatMapLatest { today ->
        combine(repository.observeActiveRules(), repository.observeChecks(today), observeArmorStatus(), edits) { rules, saved, armor, e ->
            // Las ediciones de otro día no cuentan.
            val pending = if (e.date == today) e.values else emptyMap()
            val ids = rules.map { it.id }.toSet()
            CheckInUiState(
                loading = false,
                date = today,
                rules = rules,
                kept = rules.associate { it.id to (pending[it.id] ?: saved[it.id] ?: false) },
                checkedIn = saved.keys.any { it in ids },
                dirty = pending.any { (id, value) -> id in ids && value != (saved[id] ?: false) },
                todayXp = armor.todayXp,
                saving = e.saving,
                justSaved = e.justSaved && e.date == today,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckInUiState())

    fun toggle(ruleId: Long) {
        val current = state.value
        val date = current.date ?: return
        val value = !(current.kept[ruleId] ?: false)
        edits.update { e ->
            val base = if (e.date == date) e.values else emptyMap()
            Edits(date = date, values = base + (ruleId to value))
        }
    }

    fun save() {
        val current = state.value
        val date = current.date ?: return
        if (current.saving || current.rules.isEmpty()) return
        edits.update { it.copy(date = date, saving = true) }
        viewModelScope.launch {
            val checks = current.rules.associate { it.id to (current.kept[it.id] ?: false) }
            repository.saveChecks(date, checks)
            sink.emit(ProgressEvent.LifeRulesCheckedIn(date, kept = checks.count { it.value }, total = checks.size))
            edits.value = Edits(date = date, justSaved = true)
        }
    }
}
