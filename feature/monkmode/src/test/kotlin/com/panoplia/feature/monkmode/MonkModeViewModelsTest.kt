package com.panoplia.feature.monkmode

import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.InstalledApp
import com.panoplia.core.model.extension.LockState
import com.panoplia.core.testing.FakeBlockerController
import com.panoplia.core.testing.FakeCircuitStep
import com.panoplia.core.testing.FakeMonkModeRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.monkmode.ObserveFocusSession
import com.panoplia.domain.monkmode.ObserveLockStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class MonkModeViewModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule(StandardTestDispatcher())

    private val today = LocalDate.of(2026, 12, 21)
    private val phrase = "Hoy elijo salir sin terminar mi circuito"
    private val time = FixedTimeProvider(today, LocalTime.of(6, 0)).apply { elapsedMillis = { mainRule.dispatcher.scheduler.currentTime } }
    private val repository = FakeMonkModeRepository(MonkModeConfig(enabled = true))
    private val step = FakeCircuitStep("leer")
    private val observe = ObserveLockStatus(repository, setOf(step), time)
    private val instagram = InstalledApp("com.instagram.android", "Instagram")

    private fun circuit() = CircuitViewModel(repository, observe, time)
    private fun settings() = MonkModeViewModel(repository, observe, FakeBlockerController(apps = listOf(instagram)), ObserveFocusSession(repository, time))

    @Test
    fun `la salida de emergencia exige esperar y escribir la frase`() = runTest(mainRule.dispatcher) {
        val vm = circuit()
        runCurrent()
        vm.startEmergency()
        vm.onPhraseChange(phrase)
        advanceTimeBy(59_000)
        runCurrent()
        assertEquals(1, vm.state.value.emergency?.secondsLeft)
        vm.confirmEmergency(phrase)
        runCurrent()
        assertTrue(repository.emergencyExits.value.isEmpty())

        advanceTimeBy(1_000)
        runCurrent()
        vm.onPhraseChange("otra cosa")
        vm.confirmEmergency(phrase)
        assertTrue(vm.state.value.emergency!!.mismatch)

        vm.onPhraseChange("  hoy elijo salir, sin terminar mi CIRCUITO. ")
        vm.confirmEmergency(phrase)
        runCurrent()
        assertEquals(setOf(today), repository.emergencyExits.value)
        assertEquals(LockState.UNLOCKED, vm.state.value.status?.state)
        assertNull(vm.state.value.emergency)
    }

    @Test
    fun `cancelar la salida reinicia la espera`() = runTest(mainRule.dispatcher) {
        val vm = circuit()
        runCurrent()
        vm.startEmergency()
        advanceTimeBy(40_000)
        runCurrent()
        vm.cancelEmergency()
        vm.startEmergency()
        assertEquals(60, vm.state.value.emergency?.secondsLeft)
        vm.cancelEmergency()
    }

    @Test
    fun `con el telefono bloqueado no se cambian los ajustes`() = runTest(mainRule.dispatcher) {
        val vm = settings()
        runCurrent()
        assertFalse(vm.state.value.editable)
        vm.setEnabled(false)
        vm.newRule(instagram)
        vm.saveDraft()
        runCurrent()
        assertTrue(repository.config.value.enabled)
        assertTrue(repository.rules.value.isEmpty())

        step.done.value = true
        runCurrent()
        assertTrue(vm.state.value.editable)
        vm.setEnabled(false)
        runCurrent()
        assertFalse(repository.config.value.enabled)
    }

    @Test
    fun `no acepta un inicio posterior a la hora limite`() = runTest(mainRule.dispatcher) {
        time.time = LocalTime.of(12, 0)
        val vm = settings()
        runCurrent()
        vm.setStart(LocalTime.of(9, 0))
        runCurrent()
        assertTrue(vm.state.value.invalidWindow)
        assertEquals(LocalTime.of(5, 0), repository.config.value.start)
        vm.setStart(LocalTime.of(4, 30))
        runCurrent()
        assertFalse(vm.state.value.invalidWindow)
        assertEquals(LocalTime.of(4, 30), repository.config.value.start)
    }

    @Test
    fun `crea, edita y borra un horario`() = runTest(mainRule.dispatcher) {
        time.time = LocalTime.of(12, 0)
        val vm = settings()
        runCurrent()
        vm.newRule(instagram)
        vm.setDraftStart(LocalTime.of(22, 0))
        vm.setDraftEnd(LocalTime.of(6, 0))
        vm.toggleDraftDay(DayOfWeek.SUNDAY)
        vm.saveDraft()
        runCurrent()
        val saved = vm.state.value.rules.single()
        assertEquals(LocalTime.of(22, 0), saved.start)
        assertEquals(6, saved.days.size)

        vm.editRule(saved)
        DayOfWeek.entries.filter { it in saved.days }.forEach(vm::toggleDraftDay)
        vm.saveDraft()
        assertEquals("sin días no se guarda", 0, vm.state.value.draft?.days?.size)
        vm.deleteDraft()
        runCurrent()
        assertTrue(vm.state.value.rules.isEmpty())
    }

    @Test
    fun `los sitios se validan y guardan y la sesion de enfoque no se repite`() = runTest(mainRule.dispatcher) {
        val noon = FixedTimeProvider(today, LocalTime.of(12, 0))
        val repo = FakeMonkModeRepository(MonkModeConfig(enabled = true))
        val vm = MonkModeViewModel(repo, ObserveLockStatus(repo, setOf(step), noon), FakeBlockerController(), ObserveFocusSession(repo, noon))
        runCurrent()

        vm.newSite()
        vm.onSiteInputChange("youtube")
        vm.saveSite()
        assertTrue(vm.state.value.invalidSite)
        vm.onSiteInputChange("https://www.YouTube.com/feed")
        vm.saveSite()
        runCurrent()
        assertNull(vm.state.value.siteDraft)
        assertEquals(listOf("youtube.com"), repo.siteRules.value.map { it.domain })

        vm.selectFocusMinutes(50)
        vm.askStartFocus()
        assertTrue(vm.state.value.confirmFocus)
        vm.startFocus()
        runCurrent()
        val session = vm.state.value.focus!!
        assertEquals(noon.now().plusSeconds(50 * 60L), session.endsAt)
        vm.startFocus()
        runCurrent()
        assertEquals(session.endsAt, repo.focusSession.value!!.endsAt)
    }
}
