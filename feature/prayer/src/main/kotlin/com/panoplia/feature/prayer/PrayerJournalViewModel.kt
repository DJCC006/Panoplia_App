package com.panoplia.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.PrayerRequest
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.PrayerJournalRepository
import com.panoplia.core.model.repository.PrayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class JournalTab { REQUESTS, GRATITUDE, HISTORY }

data class PrayerJournalUiState(
    val loading: Boolean = true,
    val tab: JournalTab = JournalTab.REQUESTS,
    val pending: List<PrayerRequest> = emptyList(),
    val answered: List<PrayerRequest> = emptyList(),
    val gratitude: List<GratitudeEntry> = emptyList(),
    val history: List<PrayerLog> = emptyList(),
    val newRequest: String = "",
    val newGratitude: String = "",
    /** Petición que se está marcando como respondida (diálogo abierto). */
    val answering: PrayerRequest? = null,
    val answerNote: String = "",
)

private data class JournalDraft(
    val tab: JournalTab = JournalTab.REQUESTS,
    val newRequest: String = "",
    val newGratitude: String = "",
    val answeringId: Long? = null,
    val answerNote: String = "",
)

/** Diario de oración: peticiones (respondidas → Escudo), gratitud e historial de sesiones. */
@HiltViewModel
class PrayerJournalViewModel @Inject constructor(
    private val journal: PrayerJournalRepository,
    prayerRepository: PrayerRepository,
    private val sink: ProgressEventSink,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val draft = MutableStateFlow(JournalDraft())

    val state: StateFlow<PrayerJournalUiState> = combine(
        journal.observeRequests(),
        journal.observeGratitude(LIST_LIMIT),
        prayerRepository.observeRecentLogs(LIST_LIMIT),
        draft,
    ) { requests, gratitude, history, d ->
        PrayerJournalUiState(
            loading = false,
            tab = d.tab,
            pending = requests.filter { !it.answered },
            answered = requests.filter { it.answered },
            gratitude = gratitude,
            history = history,
            newRequest = d.newRequest,
            newGratitude = d.newGratitude,
            answering = requests.firstOrNull { it.id == d.answeringId && !it.answered },
            answerNote = d.answerNote,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrayerJournalUiState())

    fun selectTab(tab: JournalTab) = draft.update { it.copy(tab = tab) }
    fun onNewRequestChange(text: String) = draft.update { it.copy(newRequest = text.take(PrayerRequest.TEXT_MAX_LENGTH)) }
    fun onNewGratitudeChange(text: String) = draft.update { it.copy(newGratitude = text.take(GratitudeEntry.TEXT_MAX_LENGTH)) }

    fun addRequest() {
        val text = draft.value.newRequest.trim()
        if (text.isEmpty()) return
        draft.update { it.copy(newRequest = "") }
        viewModelScope.launch { journal.addRequest(PrayerRequest(text = text, createdOn = timeProvider.today())) }
    }

    fun startAnswering(id: Long) = draft.update { it.copy(answeringId = id, answerNote = "") }
    fun onAnswerNoteChange(text: String) = draft.update { it.copy(answerNote = text.take(PrayerRequest.TEXT_MAX_LENGTH)) }
    fun cancelAnswering() = draft.update { it.copy(answeringId = null, answerNote = "") }

    fun confirmAnswered() {
        val d = draft.value
        val id = d.answeringId ?: return
        cancelAnswering()
        viewModelScope.launch {
            val today = timeProvider.today()
            if (journal.markAnswered(id, today, d.answerNote)) sink.emit(ProgressEvent.PrayerAnswered(today, id))
        }
    }

    fun archiveRequest(id: Long) {
        viewModelScope.launch { journal.archiveRequest(id) }
    }

    fun addGratitude() {
        val text = draft.value.newGratitude.trim()
        if (text.isEmpty()) return
        draft.update { it.copy(newGratitude = "") }
        viewModelScope.launch {
            val today = timeProvider.today()
            journal.addGratitude(GratitudeEntry(date = today, text = text))
            sink.emit(ProgressEvent.GratitudeLogged(today))
        }
    }

    fun deleteGratitude(id: Long) {
        viewModelScope.launch { journal.deleteGratitude(id) }
    }

    companion object {
        const val LIST_LIMIT = 50
    }
}
