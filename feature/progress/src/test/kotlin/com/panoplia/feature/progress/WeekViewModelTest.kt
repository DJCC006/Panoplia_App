package com.panoplia.feature.progress

import app.cash.turbine.test
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FakeWeeklyEntryRepository
import com.panoplia.core.testing.FakeWeeklyGoalRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.srs.NewVersePolicy
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class WeekViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    // Miércoles; la semana empieza el lunes 21.
    private val today = LocalDate.of(2026, 12, 23)
    private val monday = LocalDate.of(2026, 12, 21)
    private val time = FixedTimeProvider(today)
    private val weeks = FakeWeeklyEntryRepository()
    private val sink = FakeProgressEventSink()
    private val goal = ObserveWeeklyGoalStatus(FakeVerseRepository(), FakeWeeklyGoalRepository(), FakeSettingsRepository(), NewVersePolicy(), time)
    private fun viewModel() = WeekViewModel(weeks, sink, goal, time)

    @Test
    fun `la accion de servicio se guarda y emite el evento solo la primera vez`() = runTest {
        val vm = viewModel()
        vm.state.test {
            var state = awaitItem()
            if (state.loading) state = awaitItem()
            assertEquals(monday, state.weekStart)
            vm.selectServiceKind(ServiceKind.RECONCILE)
            vm.onServiceNoteChange("Llamé a mi hermano")
            assertTrue(expectMostRecentItem().serviceDirty)
            vm.saveService()
            state = expectMostRecentItem()
            assertTrue(state.saved!!.serviceDone)
            assertFalse(state.serviceDirty)

            vm.selectServiceKind(ServiceKind.SERVE)
            vm.saveService()
            cancelAndIgnoreRemainingEvents()
        }
        val saved = weeks.observe(monday).first()
        assertEquals(ServiceKind.SERVE, saved.serviceKind)
        assertEquals(today, saved.serviceDoneOn)
        assertEquals(listOf<ProgressEvent>(ProgressEvent.ServiceActionDone(today)), sink.events)
    }

    @Test
    fun `la reflexion se guarda, se corrige y emite el evento una vez`() = runTest {
        val vm = viewModel()
        vm.state.test {
            var state = awaitItem()
            if (state.loading) state = awaitItem()
            vm.onReflectionChange("  Aprendí a descansar  ")
            vm.saveReflection()
            state = expectMostRecentItem()
            assertTrue(state.saved!!.reflectionDone)
            assertEquals("Aprendí a descansar", state.reflection)
            assertFalse(state.reflectionDirty)
            vm.onReflectionChange("Aprendí a descansar en Él")
            vm.saveReflection()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("Aprendí a descansar en Él", weeks.observe(monday).first().reflection)
        assertEquals(listOf<ProgressEvent>(ProgressEvent.WeeklyReflectionWritten(today)), sink.events)
    }
}
