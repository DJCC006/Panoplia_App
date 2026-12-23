package com.panoplia.feature.prayer

import app.cash.turbine.test
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakePrayerJournalRepository
import com.panoplia.core.testing.FakePrayerRepository
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class PrayerJournalViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val journal = FakePrayerJournalRepository()
    private val prayers = FakePrayerRepository()
    private val sink = FakeProgressEventSink()
    private fun viewModel() = PrayerJournalViewModel(journal, prayers, sink, FixedTimeProvider(today))

    @Test
    fun `una peticion respondida pasa a respondidas y emite el evento una vez`() = runTest {
        val vm = viewModel()
        vm.state.test {
            awaitItem()
            vm.onNewRequestChange("Por mi familia")
            vm.addRequest()
            var state = expectMostRecentItem()
            val id = state.pending.single().id
            assertEquals("", state.newRequest)

            vm.startAnswering(id)
            vm.onAnswerNoteChange("Se reconciliaron")
            assertEquals(id, expectMostRecentItem().answering?.id)
            vm.confirmAnswered()
            state = expectMostRecentItem()
            assertTrue(state.pending.isEmpty())
            assertEquals("Se reconciliaron", state.answered.single().answerNote)
            assertNull(state.answering)

            // Repetir no vuelve a emitir.
            vm.startAnswering(id)
            vm.confirmAnswered()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf<ProgressEvent>(ProgressEvent.PrayerAnswered(today, 1)), sink.events)
    }

    @Test
    fun `quitar una peticion no da XP`() = runTest {
        val vm = viewModel()
        vm.state.test {
            awaitItem()
            vm.onNewRequestChange("Algo")
            vm.addRequest()
            vm.archiveRequest(expectMostRecentItem().pending.single().id)
            assertTrue(expectMostRecentItem().pending.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(sink.events.isEmpty())
    }

    @Test
    fun `la gratitud se guarda, emite evento y el historial muestra sesiones`() = runTest {
        prayers.log(PrayerLog(date = today, minutes = 10, note = "Mañana"))
        val vm = viewModel()
        vm.state.test {
            awaitItem()
            vm.selectTab(JournalTab.GRATITUDE)
            vm.onNewGratitudeChange("  Un buen día ")
            vm.addGratitude()
            val state = expectMostRecentItem()
            assertEquals(JournalTab.GRATITUDE, state.tab)
            assertEquals("Un buen día", state.gratitude.single().text)
            assertEquals(10, state.history.single().minutes)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf<ProgressEvent>(ProgressEvent.GratitudeLogged(today)), sink.events)
    }
}
