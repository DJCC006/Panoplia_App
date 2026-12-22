package com.panoplia.feature.reading

import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeMonkModeRepository
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FakeReadingRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.monkmode.ObserveLockStatus
import com.panoplia.domain.reading.PlanSuggestion
import com.panoplia.domain.reading.ReadingPlanner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule(StandardTestDispatcher())

    private val today = LocalDate.of(2026, 12, 20)
    private val reading = FakeReadingRepository()
    private val settings = FakeSettingsRepository()
    private val sink = FakeProgressEventSink()

    private val time = FixedTimeProvider(today, LocalTime.of(12, 0)).apply { elapsedMillis = { mainRule.dispatcher.scheduler.currentTime } }
    private val monk = FakeMonkModeRepository()

    private fun viewModel() = ReadingViewModel(reading, settings, sink, ReadingPlanner(), ObserveLockStatus(monk, setOf(ReadingCircuitStep(reading, time)), time), time)

    @Test
    fun `sugiere el pasaje del plan segun los dias leidos desde el inicio`() = runTest(mainRule.dispatcher) {
        settings.state.value = AppSettings(readingPlan = ReadingPlanConfig(ReadingPlanType.BOOK, bookId = 49, startDate = today.minusDays(5)))
        reading.log(ReadingLog(date = today.minusDays(6), passage = "antes del plan", minutes = 5))
        reading.log(ReadingLog(date = today.minusDays(2), passage = "Efesios 1", minutes = 5))
        reading.log(ReadingLog(date = today.minusDays(1), passage = "Efesios 2", minutes = 5))
        val vm = viewModel()
        runCurrent()
        val suggestion = vm.state.value.suggestion as PlanSuggestion.Read
        assertEquals("Efesios 3", suggestion.passage.label())
        assertEquals("Efesios 3", vm.state.value.passage)
    }

    @Test
    fun `marcar como leido guarda la lectura y emite el evento`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.onPassageChange("Salmo 23")
        vm.onMinutesChange("7")
        vm.onNoteChange("El Señor es mi pastor")
        vm.markAsRead()
        runCurrent()

        assertTrue(vm.state.value.isDone)
        assertEquals("Salmo 23", reading.logs.value.single().passage)
        assertEquals(ProgressEvent.ReadingCompleted(today, minutes = 7, hasNote = true), sink.events.single())
    }

    @Test
    fun `valida pasaje y minutos`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.markAsRead()
        assertEquals(ReadingError.PASSAGE_REQUIRED, vm.state.value.error)
        vm.onPassageChange("Juan 1")
        vm.markAsRead()
        assertEquals(ReadingError.MINUTES_INVALID, vm.state.value.error)
        vm.onMinutesChange("0")
        vm.markAsRead()
        assertEquals(ReadingError.MINUTES_INVALID, vm.state.value.error)
        assertTrue(reading.logs.value.isEmpty())
    }

    @Test
    fun `el temporizador rellena los minutos redondeando hacia arriba`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.toggleTimer()
        advanceTimeBy(61_000)
        runCurrent()
        assertEquals(61, vm.state.value.elapsedSeconds)
        assertEquals("2", vm.state.value.minutes)
        vm.toggleTimer()
        advanceTimeBy(10_000)
        assertEquals(61, vm.state.value.elapsedSeconds)
    }

    @Test
    fun `la nota es de una sola linea`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onNoteChange("uno\ndos")
        assertEquals("uno dos", vm.state.value.note)
    }

    @Test
    fun `sin nota el evento lo indica`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.onPassageChange("Juan 1")
        vm.onMinutesChange("5")
        vm.markAsRead()
        runCurrent()
        assertNull(reading.logs.value.single().note)
        assertEquals(false, (sink.events.single() as ProgressEvent.ReadingCompleted).hasNote)
    }

    @Test
    fun `al pasar la medianoche con la lectura hecha el formulario queda limpio`() = runTest(mainRule.dispatcher) {
        settings.state.value = AppSettings(readingPlan = ReadingPlanConfig(ReadingPlanType.BOOK, bookId = 49, startDate = today))
        val vm = viewModel()
        runCurrent()
        vm.onMinutesChange("5")
        vm.onNoteChange("nota")
        vm.markAsRead()
        runCurrent()
        time.date = today.plusDays(1)
        runCurrent()
        assertEquals(false, vm.state.value.isDone)
        assertEquals("Efesios 2", vm.state.value.passage)
        assertEquals("", vm.state.value.minutes)
        assertEquals("", vm.state.value.note)
    }

    @Test
    fun `al pasar la medianoche a mitad de la lectura se conserva lo escrito y cuenta para hoy`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.onPassageChange("Salmo 23")
        vm.onMinutesChange("9")
        time.date = today.plusDays(1)
        runCurrent()
        vm.markAsRead()
        runCurrent()
        assertEquals("Salmo 23", reading.logs.value.single().passage)
        assertEquals(today.plusDays(1), reading.logs.value.single().date)
    }

    @Test
    fun `durante el bloqueo matutino exige el minimo del temporizador`() = runTest(mainRule.dispatcher) {
        monk.config.value = MonkModeConfig(enabled = true, minReadingMinutes = 2)
        time.time = LocalTime.of(6, 0)
        val vm = viewModel()
        runCurrent()
        assertEquals(2, vm.state.value.requiredMinutes)
        vm.onPassageChange("Juan 1")
        vm.onMinutesChange("30")
        vm.toggleTimer()
        advanceTimeBy(119_000)
        runCurrent()
        vm.markAsRead()
        assertEquals(ReadingError.TIMER_REQUIRED, vm.state.value.error)
        advanceTimeBy(1_000)
        runCurrent()
        vm.markAsRead()
        runCurrent()
        assertTrue(vm.state.value.isDone)
        assertEquals(0, vm.state.value.requiredMinutes)
    }

    @Test
    fun `minutesFor redondea hacia arriba con minimo uno`() {
        assertEquals(1, ReadingViewModel.minutesFor(0))
        assertEquals(1, ReadingViewModel.minutesFor(60))
        assertEquals(2, ReadingViewModel.minutesFor(61))
    }
}
