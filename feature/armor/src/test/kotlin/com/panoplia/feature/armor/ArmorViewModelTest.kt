package com.panoplia.feature.armor

import app.cash.turbine.test
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeProgressEventRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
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
    private fun viewModel() = ArmorViewModel(ObserveArmorStatus(events, XpCalculator(), LevelCurve(), FixedTimeProvider(today)))

    @Test
    fun `sin eventos muestra rango E y sin historial`() = runTest {
        viewModel().uiState.test {
            var state = awaitItem()
            if (state is ArmorUiState.Loading) state = awaitItem()
            state as ArmorUiState.Ready
            assertEquals(Rank.E, state.status.rank)
            assertTrue(state.recentHistory.isEmpty())
        }
    }

    @Test
    fun `el historial visible se limita a los premios mas recientes`() = runTest {
        events.events.value = (0L until 40L).map { ProgressEvent.ReadingCompleted(today.minusDays(it), 5, false) }
        viewModel().uiState.test {
            var state = awaitItem()
            if (state is ArmorUiState.Loading) state = awaitItem()
            state as ArmorUiState.Ready
            assertEquals(ArmorUiState.HISTORY_LIMIT, state.recentHistory.size)
            assertEquals(today, state.recentHistory.first().date)
        }
    }
}
