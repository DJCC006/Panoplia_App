package com.panoplia.feature.memorization.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.feature.memorization.MemorizationDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EditorField { REFERENCE, TEXT, VERSION }

/** Resultado de una acción que requiere navegar; la pantalla lo consume una vez. */
sealed interface EditorEvent {
    data class Saved(val verseId: Long, val learnNow: Boolean) : EditorEvent
    data object Deleted : EditorEvent
}

data class VerseEditorUiState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val reference: String = "",
    val text: String = "",
    val version: String = "",
    val category: VerseCategory = VerseCategory.PROMISE,
    val missingFields: Set<EditorField> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
    val event: EditorEvent? = null,
)

@HiltViewModel
class VerseEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val verseRepository: VerseRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val verseId: Long = savedStateHandle[MemorizationDestinations.ARG_VERSE_ID] ?: MemorizationDestinations.NO_VERSE
    private val learnAfterSave: Boolean = savedStateHandle[MemorizationDestinations.ARG_LEARN_AFTER_SAVE] ?: false
    private var original: Verse? = null

    private val _state = MutableStateFlow(VerseEditorUiState())
    val state: StateFlow<VerseEditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = if (verseId != MemorizationDestinations.NO_VERSE) verseRepository.getVerse(verseId) else null
            original = existing
            _state.value = if (existing != null) {
                VerseEditorUiState(
                    loading = false,
                    isNew = false,
                    reference = existing.reference,
                    text = existing.text,
                    version = existing.version,
                    category = existing.category,
                )
            } else {
                VerseEditorUiState(loading = false, version = settingsRepository.observe().first().bibleVersion)
            }
        }
    }

    fun onReferenceChange(value: String) = _state.update { it.copy(reference = value, missingFields = it.missingFields - EditorField.REFERENCE) }
    fun onTextChange(value: String) = _state.update { it.copy(text = value, missingFields = it.missingFields - EditorField.TEXT) }
    fun onVersionChange(value: String) = _state.update { it.copy(version = value, missingFields = it.missingFields - EditorField.VERSION) }
    fun onCategoryChange(value: VerseCategory) = _state.update { it.copy(category = value) }

    fun save() {
        val current = _state.value
        if (current.saving || current.loading) return
        val missing = buildSet {
            if (current.reference.isBlank()) add(EditorField.REFERENCE)
            if (current.text.isBlank()) add(EditorField.TEXT)
            if (current.version.isBlank()) add(EditorField.VERSION)
        }
        if (missing.isNotEmpty()) {
            _state.update { it.copy(missingFields = missing) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val verse = Verse(
                id = original?.id ?: 0,
                reference = current.reference.trim(),
                text = current.text.trim().replace(Regex("\\s+"), " "),
                version = current.version.trim(),
                category = current.category,
            )
            val id = if (original == null) verseRepository.addVerse(verse) else verse.id.also { verseRepository.updateVerse(verse) }
            _state.update { it.copy(saving = false, event = EditorEvent.Saved(id, learnNow = learnAfterSave && original == null)) }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmDelete = true) }
    fun cancelDelete() = _state.update { it.copy(confirmDelete = false) }

    fun confirmDelete() {
        val id = original?.id ?: return
        viewModelScope.launch {
            verseRepository.deleteVerse(id)
            _state.update { it.copy(confirmDelete = false, event = EditorEvent.Deleted) }
        }
    }

    fun onEventHandled() = _state.update { it.copy(event = null) }
}
