package com.panoplia.feature.memorization

import androidx.lifecycle.SavedStateHandle
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FakeReviewLogRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.srs.Sm2Scheduler
import com.panoplia.domain.srs.recall.LearningConfig
import com.panoplia.domain.srs.recall.LearningStep
import com.panoplia.feature.memorization.editor.EditorEvent
import com.panoplia.feature.memorization.editor.EditorField
import com.panoplia.feature.memorization.editor.VerseEditorViewModel
import com.panoplia.feature.memorization.learn.CompleteLearningUseCase
import com.panoplia.feature.memorization.learn.LearnUiState
import com.panoplia.feature.memorization.learn.LearnViewModel
import com.panoplia.feature.memorization.library.LibraryViewModel
import com.panoplia.feature.memorization.review.GradeReviewUseCase
import com.panoplia.feature.memorization.review.ReviewUiState
import com.panoplia.feature.memorization.review.ReviewViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class MemorizationTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 20)
    private val time = FixedTimeProvider(today)
    private val verses = FakeVerseRepository()
    private val reviewLogs = FakeReviewLogRepository()
    private val sink = FakeProgressEventSink()
    private val scheduler = Sm2Scheduler()
    private val completeLearning = CompleteLearningUseCase(verses, scheduler, sink, time)
    private val gradeReview = GradeReviewUseCase(verses, reviewLogs, scheduler, sink, time)

    private val verseText = "Todo lo puedo en Cristo que me fortalece."

    private suspend fun addVerse(ref: String = "Filipenses 4:13") =
        verses.addVerse(Verse(reference = ref, text = verseText, version = "RVR1960", category = VerseCategory.IDENTITY))

    private fun learnVm(id: Long) = LearnViewModel(SavedStateHandle(mapOf("verseId" to id)), verses, completeLearning, LearningConfig())

    // --- Aprendizaje ---

    @Test
    fun `la sesion de aprendizaje recorre los cinco pasos y programa el primer repaso`() = runTest {
        val id = addVerse()
        val vm = learnVm(id)
        assertEquals(CardStage.LEARNING, verses.all.single().card.stage)

        fun step() = vm.state.value as LearnUiState.Step
        assertEquals(LearningStep.READ_ALOUD, step().step)
        repeat(5) { vm.onReadAloud() }
        assertEquals(3, step().readCount)
        vm.next()

        assertEquals(LearningStep.CLOZE_25, step().step)
        step().cloze!!.blanks.forEach { vm.onClozeAnswer(it.id, it.answer.uppercase()) }
        vm.checkCloze()
        assertTrue(step().cloze!!.allCorrect)
        vm.next()

        assertEquals(LearningStep.CLOZE_50, step().step)
        vm.checkCloze()
        assertTrue(step().cloze!!.results!!.values.none { it })
        vm.next()

        assertEquals(LearningStep.FIRST_LETTERS, step().step)
        assertEquals("T l p e C q m f.", step().firstLetters)
        vm.next()

        assertEquals(LearningStep.WRITE_FROM_MEMORY, step().step)
        vm.onWrittenChange("todo lo puedo en cristo que me fortalece")
        vm.checkWritten()
        assertTrue(step().writePassed)
        vm.next()

        val finished = vm.state.value as LearnUiState.Finished
        assertEquals(today.plusDays(1), finished.nextReview)
        val card = verses.all.single().card
        assertEquals(CardStage.REVIEW, card.stage)
        assertEquals(today, card.learnedAt)
        assertEquals(listOf(ProgressEvent.VerseLearned(today, id)), sink.events)
    }

    @Test
    fun `practicar un versiculo en repaso no cambia su programacion`() = runTest {
        val id = addVerse()
        val reviewing = verses.all.single().card.copy(stage = CardStage.REVIEW, dueDate = today.plusDays(10), intervalDays = 10)
        verses.updateCard(reviewing)
        val vm = learnVm(id)
        repeat(LearningStep.total) { vm.next() }
        val finished = vm.state.value as LearnUiState.Finished
        assertEquals(null, finished.nextReview)
        assertEquals(reviewing, verses.all.single().card)
        assertTrue(sink.events.isEmpty())
    }

    @Test
    fun `versiculo inexistente muestra no encontrado`() = runTest {
        assertEquals(LearnUiState.NotFound, learnVm(99).state.value)
    }

    // --- Repaso ---

    @Test
    fun `calificar reprograma, registra el repaso y emite eventos`() = runTest {
        val id = addVerse()
        verses.updateCard(verses.all.single().card.copy(stage = CardStage.REVIEW, intervalDays = 24, dueDate = today))
        val item = verses.getVerseWithCard(id)!!
        val after = gradeReview(item, Grade.GOOD, RecallMode.REFERENCE_TO_TEXT, durationMillis = 4_000)

        assertEquals(CardStage.MASTERED, after.stage)
        assertEquals(after, verses.all.single().card)
        assertEquals(Grade.GOOD, reviewLogs.logs.single().grade)
        assertEquals(4_000, reviewLogs.logs.single().durationMillis)
        assertEquals(
            listOf(
                ProgressEvent.ReviewGraded(today, id, Grade.GOOD),
                ProgressEvent.VerseMastered(today, id, item.verse.armorPieceId),
            ),
            sink.events,
        )
    }

    @Test
    fun `la sesion de repaso recorre los vencidos y resume`() = runTest {
        val a = addVerse("A")
        val b = addVerse("B")
        addVerse("C") // nuevo, no se repasa
        verses.updateCard(verses.getVerseWithCard(a)!!.card.copy(stage = CardStage.REVIEW, intervalDays = 3, dueDate = today.minusDays(1)))
        verses.updateCard(verses.getVerseWithCard(b)!!.card.copy(stage = CardStage.REVIEW, intervalDays = 3, dueDate = today))

        val vm = ReviewViewModel(verses, gradeReview, time)
        val first = vm.state.value as ReviewUiState.Card
        assertEquals("A", first.item.verse.reference)
        assertEquals(2, first.total)
        assertEquals(1, first.intervals[Grade.AGAIN])

        vm.grade(Grade.GOOD) // ignorado: aún no se mostró la respuesta
        assertEquals(1, (vm.state.value as ReviewUiState.Card).position)

        vm.onAnswerChange("Todo lo puedo")
        vm.reveal()
        assertTrue((vm.state.value as ReviewUiState.Card).comparison != null)
        vm.grade(Grade.GOOD)
        vm.reveal()
        vm.grade(Grade.AGAIN)

        val summary = vm.state.value as ReviewUiState.Summary
        assertEquals(mapOf(Grade.GOOD to 1, Grade.AGAIN to 1), summary.reviewed)
        assertEquals(0, verses.observeDueCount(today).first())
        assertEquals(1, verses.getVerseWithCard(b)!!.card.lapses)
    }

    @Test
    fun `sin vencidos el resumen esta vacio`() = runTest {
        val vm = ReviewViewModel(verses, gradeReview, time)
        assertEquals(0, (vm.state.value as ReviewUiState.Summary).total)
    }

    // --- Editor ---

    @Test
    fun `el editor valida y crea el versiculo con la version de los ajustes`() = runTest {
        val vm = VerseEditorViewModel(SavedStateHandle(mapOf("verseId" to -1L, "learnAfterSave" to true)), verses, FakeSettingsRepository())
        assertEquals("RVR1960", vm.state.value.version)
        vm.save()
        assertEquals(setOf(EditorField.REFERENCE, EditorField.TEXT), vm.state.value.missingFields)

        vm.onReferenceChange(" Josué 1:9 ")
        vm.onTextChange("Mira que te mando\n que te esfuerces")
        vm.onCategoryChange(VerseCategory.PROMISE)
        vm.save()

        val saved = verses.all.single().verse
        assertEquals("Josué 1:9", saved.reference)
        assertEquals("Mira que te mando que te esfuerces", saved.text)
        assertEquals(EditorEvent.Saved(saved.id, learnNow = true), vm.state.value.event)
    }

    @Test
    fun `el editor modifica y elimina un versiculo existente`() = runTest {
        val id = addVerse()
        val vm = VerseEditorViewModel(SavedStateHandle(mapOf("verseId" to id)), verses, FakeSettingsRepository())
        assertEquals("Filipenses 4:13", vm.state.value.reference)
        vm.onReferenceChange("Fil 4:13")
        vm.save()
        assertEquals("Fil 4:13", verses.all.single().verse.reference)
        assertEquals(EditorEvent.Saved(id, learnNow = false), vm.state.value.event)

        vm.onEventHandled()
        vm.requestDelete()
        vm.confirmDelete()
        assertTrue(verses.all.isEmpty())
        assertEquals(EditorEvent.Deleted, vm.state.value.event)
    }

    // --- Biblioteca ---

    @Test
    fun `la biblioteca pone primero lo que pide accion`() = runTest {
        val mastered = addVerse("Dominado")
        val newOne = addVerse("Nuevo")
        val due = addVerse("Vencido")
        verses.updateCard(verses.getVerseWithCard(mastered)!!.card.copy(stage = CardStage.MASTERED, dueDate = today.plusDays(60)))
        verses.updateCard(verses.getVerseWithCard(due)!!.card.copy(stage = CardStage.REVIEW, dueDate = today))
        val sorted = LibraryViewModel.sortForLibrary(verses.all, today)
        assertEquals(listOf("Vencido", "Nuevo", "Dominado"), sorted.map { it.verse.reference })
        assertEquals(newOne, sorted[1].verse.id)
    }

    @Test
    fun `los versiculos elegidos para la semana van antes que los demas nuevos`() = runTest {
        val first = addVerse("Nuevo 1")
        val chosen = addVerse("Elegido")
        val due = addVerse("Vencido")
        verses.updateCard(verses.getVerseWithCard(due)!!.card.copy(stage = CardStage.REVIEW, dueDate = today))
        val sorted = LibraryViewModel.sortForLibrary(verses.all, today, planned = setOf(chosen, due))
        assertEquals(listOf("Vencido", "Elegido", "Nuevo 1"), sorted.map { it.verse.reference })
        assertEquals(first, sorted[2].verse.id)
    }
}
