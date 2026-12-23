package com.panoplia.feature.liferules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.repository.LifeRuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LifeRulesUiState(
    val loading: Boolean = true,
    val rules: List<LifeRule> = emptyList(),
    val newText: String = "",
    val editingId: Long? = null,
    val editingText: String = "",
) {
    val canAdd: Boolean get() = rules.size < LifeRule.MAX_ACTIVE
}

private data class Draft(val newText: String = "", val editingId: Long? = null, val editingText: String = "")

/** Crear, editar y quitar reglas de vida (máximo [LifeRule.MAX_ACTIVE] activas). */
@HiltViewModel
class LifeRulesViewModel @Inject constructor(
    private val repository: LifeRuleRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(Draft())

    val state: StateFlow<LifeRulesUiState> = combine(repository.observeActiveRules(), draft) { rules, d ->
        LifeRulesUiState(loading = false, rules = rules, newText = d.newText, editingId = d.editingId, editingText = d.editingText)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LifeRulesUiState())

    fun onNewTextChange(text: String) = draft.update { it.copy(newText = text.take(LifeRule.TEXT_MAX_LENGTH)) }

    fun add() {
        val text = draft.value.newText.trim()
        if (text.isEmpty() || !state.value.canAdd) return
        draft.update { it.copy(newText = "") }
        viewModelScope.launch { repository.saveRule(LifeRule(text = text)) }
    }

    fun startEditing(rule: LifeRule) = draft.update { it.copy(editingId = rule.id, editingText = rule.text) }
    fun onEditingTextChange(text: String) = draft.update { it.copy(editingText = text.take(LifeRule.TEXT_MAX_LENGTH)) }
    fun cancelEditing() = draft.update { it.copy(editingId = null, editingText = "") }

    fun saveEditing() {
        val d = draft.value
        val id = d.editingId ?: return
        val text = d.editingText.trim()
        if (text.isEmpty()) return
        val rule = state.value.rules.firstOrNull { it.id == id } ?: return
        cancelEditing()
        viewModelScope.launch { repository.saveRule(rule.copy(text = text)) }
    }

    fun remove(id: Long) {
        if (draft.value.editingId == id) cancelEditing()
        viewModelScope.launch { repository.deactivateRule(id) }
    }
}
