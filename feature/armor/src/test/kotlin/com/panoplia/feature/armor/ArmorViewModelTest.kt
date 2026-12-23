package com.panoplia.feature.armor

import app.cash.turbine.test
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeProgressEventRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.TestDispatcherProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.progression.ArmorStatus
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.Rank
import com.panoplia.domain.progression.XpCalculator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ArmorViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val events = FakeProgressEventRepository()
    private fun viewModel() = ArmorViewModel(ObserveArmorStatus(events, XpCalculator(), LevelCurve(), FixedTimeProvider(today), TestDispatcherProvider()))

    @Test
    fun `sin eventos muestra rango E y sin historial`() = runTest {
        viewModel().uiState.test {
            var state = awaitItem()
            if (state is ArmorUiState.Loading) state = awaitItem()
            state as ArmorUiState.Ready
            assertEquals(Rank.E, state.status.rank)
            assertTrue(state.status.history.isEmpty())
        }
    }

    @Test
    fun `el historial solo guarda las ultimas 5 actividades`() = runTest {
        events.events.value = (0L until 40L).map { ProgressEvent.ReadingCompleted(today.minusDays(it), 5, false) }
        viewModel().uiState.test {
            var state = awaitItem()
            if (state is ArmorUiState.Loading) state = awaitItem()
            state as ArmorUiState.Ready
            assertEquals(ArmorStatus.HISTORY_SIZE, state.status.history.size)
            assertEquals(today, state.status.history.first().date)
            // El historial corto no cambia el XP total: 40 lecturas + 5 bonus de racha.
            assertEquals(40 * 20 + 5 * 30, state.status.totalXp)
        }
    }
}
