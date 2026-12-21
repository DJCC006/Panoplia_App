package com.panoplia.feature.memorization.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.srs.recall.ComparisonResult
import com.panoplia.domain.srs.recall.FirstLetters
import com.panoplia.domain.srs.recall.RecallModePicker
import com.panoplia.domain.srs.recall.TextComparator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ReviewUiState {
    data object Loading : ReviewUiState

    data class Card(
        val item: VerseWithCard,
        val mode: RecallMode,
        val position: Int,
        val total: Int,
        val answer: String = "",
        val hint: String? = null,
        val revealed: Boolean = false,
        val comparison: ComparisonResult? = null,
        val intervals: Map<Grade, Int>,
        val grading: Boolean = false,
    ) : ReviewUiState

    /** [reviewed] vacío significa que no había nada que repasar. */
    data class Summary(val reviewed: Map<Grade, Int>, val mastered: Int) : ReviewUiState {
        val total: Int get() = reviewed.values.sum()
    }
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val verseRepository: VerseRepository,
    private val gradeReview: GradeReviewUseCase,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _state = MutableStateFlow<ReviewUiState>(ReviewUiState.Loading)
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    private var queue: List<VerseWithCard> = emptyList()
    private val results = linkedMapOf<Grade, Int>()
    private var mastered = 0
    private var shownAtMillis = 0L

    init {
        viewModelScope.launch {
            // Instantánea al empezar: lo que se califique hoy no vuelve a aparecer en esta sesión.
            queue = verseRepository.getDueVersesWithCards(timeProvider.today())
            show(0)
        }
    }

    private fun show(index: Int) {
        val item = queue.getOrNull(index)
        if (item == null) {
            _state.value = ReviewUiState.Summary(results.toMap(), mastered)
            return
        }
        shownAtMillis = timeProvider.now().toEpochMilli()
        _state.value = ReviewUiState.Card(
            item = item,
            mode = RecallModePicker.pick(item.card),
            position = index + 1,
            total = queue.size,
            intervals = gradeReview.previewIntervals(item.card),
        )
    }

    private inline fun updateCard(transform: (ReviewUiState.Card) -> ReviewUiState.Card) {
        val current = _state.value
        if (current is ReviewUiState.Card) _state.value = transform(current)
    }

    fun onAnswerChange(value: String) = updateCard { it.copy(answer = value) }

    fun showHint() = updateCard { it.copy(hint = FirstLetters.transform(it.item.verse.text)) }

    fun reveal() = updateCard { s ->
        val comparison = if (s.mode == RecallMode.REFERENCE_TO_TEXT && s.answer.isNotBlank()) {
            TextComparator.compare(s.item.verse.text, s.answer)
        } else {
            null
        }
        s.copy(revealed = true, comparison = comparison)
    }

    fun grade(grade: Grade) {
        val current = _state.value as? ReviewUiState.Card ?: return
        if (!current.revealed || current.grading) return
        _state.value = current.copy(grading = true)
        viewModelScope.launch {
            val duration = timeProvider.now().toEpochMilli() - shownAtMillis
            val after = gradeReview(current.item, grade, current.mode, duration)
            results[grade] = (results[grade] ?: 0) + 1
            if (current.item.card.stage != CardStage.MASTERED && after.stage == CardStage.MASTERED) mastered++
            show(current.position)
        }
    }
}
