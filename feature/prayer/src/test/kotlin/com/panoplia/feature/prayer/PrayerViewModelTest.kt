package com.panoplia.feature.prayer

import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeMonkModeRepository
import com.panoplia.core.testing.FakePrayerJournalRepository
import com.panoplia.core.testing.FakePrayerRepository
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.monkmode.ObserveLockStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule(StandardTestDispatcher())

    private val today = LocalDate.of(2026, 12, 21)
    private val time = FixedTimeProvider(today, LocalTime.of(12, 0)).apply { elapsedMillis = { mainRule.dispatcher.scheduler.currentTime } }
    private val prayers = FakePrayerRepository()
    private val monk = FakeMonkModeRepository(MonkModeConfig(enabled = true, minPrayerMinutes = 3))
    private val sink = FakeProgressEventSink()
    private val step = PrayerCircuitStep(prayers, monk, time)

    private val journal = FakePrayerJournalRepository()

    private fun viewModel() = PrayerViewModel(prayers, journal, sink, ObserveLockStatus(monk, setOf(step), time), time)

    @Test
    fun `registra la oracion, emite el evento y limpia el formulario`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.onMinutesChange("10")
        vm.onNoteChange("Por mi familia")
        vm.save()
        runCurrent()
        assertEquals(PrayerLog(1, today, 10, "Por mi familia"), prayers.logs.value.single())
        assertEquals(ProgressEvent.PrayerLogged(today, 10), sink.events.single())
        assertEquals(10, vm.state.value.todayMinutes)
        assertEquals("", vm.state.value.minutes)
    }

    @Test
    fun `sin minutos validos no guarda`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.save()
        assertEquals(PrayerError.MINUTES_INVALID, vm.state.value.error)
        assertTrue(prayers.logs.value.isEmpty())
    }

    @Test
    fun `con el bloqueo activo cuenta lo ya orado y exige el resto con el temporizador`() = runTest(mainRule.dispatcher) {
        time.time = LocalTime.of(6, 0)
        prayers.log(PrayerLog(date = today, minutes = 1))
        val vm = viewModel()
        runCurrent()
        assertEquals(2, vm.state.value.requiredMinutes)
        vm.onMinutesChange("1")
        vm.save()
        assertEquals(PrayerError.TIMER_REQUIRED, vm.state.value.error)
        assertFalse(step.isCompleted().first())

        vm.toggleTimer()
        advanceTimeBy(120_000)
        runCurrent()
        vm.save()
        runCurrent()
        assertTrue(step.isCompleted().first())
        assertEquals(0, vm.state.value.requiredMinutes)
    }
}
