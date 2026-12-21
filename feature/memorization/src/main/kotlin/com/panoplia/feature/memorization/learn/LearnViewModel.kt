package com.panoplia.feature.memorization.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.srs.recall.ClozeGenerator
import com.panoplia.domain.srs.recall.ClozeSegment
import com.panoplia.domain.srs.recall.ComparisonResult
import com.panoplia.domain.srs.recall.FirstLetters
import com.panoplia.domain.srs.recall.LearningConfig
import com.panoplia.domain.srs.recall.LearningStep
import com.panoplia.domain.srs.recall.TextComparator
import com.panoplia.feature.memorization.MemorizationDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ClozeState(
    val segments: List<ClozeSegment>,
    val answers: Map<Int, String> = emptyMap(),
    /** Null mientras no se ha comprobado; después, qué huecos están bien. */
    val results: Map<Int, Boolean>? = null,
) {
    val blanks: List<ClozeSegment.Blank> get() = segments.filterIsInstance<ClozeSegment.Blank>()
    val allCorrect: Boolean get() = results?.values?.all { it } == true
}

sealed interface LearnUiState {
    data object Loading : LearnUiState
    data object NotFound : LearnUiState

    data class Step(
        val item: VerseWithCard,
        val step: LearningStep,
        val readCount: Int = 0,
        val readTarget: Int,
        val cloze: ClozeState? = null,
        val firstLetters: String = "",
        val firstLettersRevealed: Boolean = false,
        val written: String = "",
        val comparison: ComparisonResult? = null,
        val passAccuracy: Double,
        val finishing: Boolean = false,
    ) : LearnUiState {
        val writePassed: Boolean get() = (comparison?.accuracy ?: 0.0) >= passAccuracy
    }

    /** [nextReview] es null si era una práctica de un versículo que ya estaba en repaso. */
    data class Finished(val item: VerseWithCard, val nextReview: LocalDate?) : LearnUiState
}

@HiltViewModel
class LearnViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val verseRepository: VerseRepository,
    private val completeLearning: CompleteLearningUseCase,
    private val config: LearningConfig,
) : ViewModel() {

    private val verseId: Long = checkNotNull(savedStateHandle[MemorizationDestinations.ARG_VERSE_ID])
    private val _state = MutableStateFlow<LearnUiState>(LearnUiState.Loading)
    val state: StateFlow<LearnUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            var item = verseRepository.getVerseWithCard(verseId)
            if (item == null) {
                _state.value = LearnUiState.NotFound
                return@launch
            }
            if (item.card.stage == CardStage.NEW) {
                val learning = item.card.copy(stage = CardStage.LEARNING)
                verseRepository.updateCard(learning)
                item = item.copy(card = learning)
            }
            _state.value = stepState(item, LearningStep.READ_ALOUD)
        }
    }

    private fun stepState(item: VerseWithCard, step: LearningStep): LearnUiState.Step {
        val text = item.verse.text
        return LearnUiState.Step(
            item = item,
            step = step,
            readTarget = config.readAloudRepetitions,
            passAccuracy = config.writePassAccuracy,
            cloze = when (step) {
                LearningStep.CLOZE_25 -> ClozeState(ClozeGenerator.generate(text, everyNth = 4, offset = verseId.toInt()))
                LearningStep.CLOZE_50 -> ClozeState(ClozeGenerator.generate(text, everyNth = 2, offset = verseId.toInt()))
                else -> null
            },
            firstLetters = if (step == LearningStep.FIRST_LETTERS) FirstLetters.transform(text) else "",
        )
    }

    private inline fun updateStep(transform: (LearnUiState.Step) -> LearnUiState.Step) {
        _state.update { if (it is LearnUiState.Step) transform(it) else it }
    }

    fun onReadAloud() = updateStep { it.copy(readCount = (it.readCount + 1).coerceAtMost(it.readTarget)) }

    fun onClozeAnswer(blankId: Int, value: String) = updateStep { s ->
        val cloze = s.cloze ?: return@updateStep s
        s.copy(cloze = cloze.copy(answers = cloze.answers + (blankId to value), results = null))
    }

    fun checkCloze() = updateStep { s ->
        val cloze = s.cloze ?: return@updateStep s
        val results = cloze.blanks.associate { blank ->
            blank.id to ClozeGenerator.isCorrect(blank.answer, cloze.answers[blank.id].orEmpty())
        }
        s.copy(cloze = cloze.copy(results = results))
    }

    fun revealFirstLetters() = updateStep { it.copy(firstLettersRevealed = !it.firstLettersRevealed) }

    fun onWrittenChange(value: String) = updateStep { it.copy(written = value, comparison = null) }

    fun checkWritten() = updateStep { it.copy(comparison = TextComparator.compare(it.item.verse.text, it.written)) }

    fun retryWriting() = updateStep { it.copy(written = "", comparison = null) }

    /** Pasa al siguiente paso o, desde el último, termina la sesión. */
    fun next() {
        val current = _state.value as? LearnUiState.Step ?: return
        val nextStep = current.step.next
        if (nextStep != null) {
            _state.value = stepState(current.item, nextStep)
            return
        }
        if (current.finishing) return
        _state.value = current.copy(finishing = true)
        viewModelScope.launch {
            val card = current.item.card
            val isFirstLearning = card.stage == CardStage.NEW || card.stage == CardStage.LEARNING
            val finished = if (isFirstLearning) {
                val learned = completeLearning(card)
                LearnUiState.Finished(current.item.copy(card = learned), learned.dueDate)
            } else {
                LearnUiState.Finished(current.item, nextReview = null)
            }
            _state.value = finished
        }
    }
}
