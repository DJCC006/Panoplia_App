package com.panoplia.domain.monkmode

import app.cash.turbine.test
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.LockState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class MonkModeTest {

    private val monday = LocalDate.of(2026, 12, 21)
    private val config = MonkModeConfig(enabled = true)
    private val app = "com.instagram.android"

    private fun state(time: String, config: MonkModeConfig = this.config, done: Boolean = false, exit: Boolean = false) =
        BlockPolicy.lockState(config, LocalTime.parse(time), done, exit)

    private fun rule(start: String, end: String, vararg days: DayOfWeek) =
        BlockRule(packageName = app, appName = "Instagram", start = LocalTime.parse(start), end = LocalTime.parse(end), days = days.toSet().ifEmpty { DayOfWeek.entries.toSet() })

    private fun reason(pkg: String, state: LockState, rules: List<BlockRule> = emptyList(), config: MonkModeConfig = this.config, essentials: Set<String> = emptySet()) =
        BlockPolicy.reasonToBlock(pkg, essentials, state, config, rules, monday.atTime(10, 0))

    @Test
    fun `bloquea desde la hora de inicio hasta la hora limite`() {
        assertEquals(LockState.IDLE, state("04:59"))
        assertEquals(LockState.LOCKED, state("05:00"))
        assertEquals(LockState.LOCKED, state("08:59"))
        assertEquals(LockState.IDLE, state("09:00"))
    }

    @Test
    fun `se desbloquea con el circuito o con la salida de emergencia`() {
        assertEquals(LockState.UNLOCKED, state("06:00", done = true))
        assertEquals(LockState.UNLOCKED, state("06:00", exit = true))
    }

    @Test
    fun `apagado o con una franja invertida no bloquea nunca`() {
        val inverted = config.copy(start = LocalTime.of(9, 0), deadline = LocalTime.of(5, 0))
        for (hour in 0..23) {
            val time = "%02d:00".format(hour)
            assertEquals(LockState.IDLE, state(time, config.copy(enabled = false)))
            assertEquals(LockState.IDLE, state(time, inverted))
        }
    }

    @Test
    fun `un horario normal respeta horas y dias`() {
        val rule = rule("09:00", "18:00", DayOfWeek.MONDAY)
        assertFalse(BlockPolicy.isActive(rule, monday.atTime(8, 59)))
        assertTrue(BlockPolicy.isActive(rule, monday.atTime(9, 0)))
        assertFalse(BlockPolicy.isActive(rule, monday.atTime(18, 0)))
        assertFalse(BlockPolicy.isActive(rule, monday.plusDays(1).atTime(10, 0)))
        assertFalse(BlockPolicy.isActive(rule.copy(enabled = false), monday.atTime(10, 0)))
    }

    @Test
    fun `un horario que cruza la medianoche cuenta desde el dia en que empieza`() {
        val rule = rule("22:00", "06:00", DayOfWeek.MONDAY)
        assertFalse(BlockPolicy.isActive(rule, monday.atTime(5, 0)))
        assertTrue(BlockPolicy.isActive(rule, monday.atTime(23, 0)))
        assertTrue(BlockPolicy.isActive(rule, monday.plusDays(1).atTime(5, 59)))
        assertFalse(BlockPolicy.isActive(rule, monday.plusDays(1).atTime(6, 0)))
        assertFalse(BlockPolicy.isActive(rule, monday.plusDays(1).atTime(23, 0)))
    }

    @Test
    fun `con inicio y fin iguales dura todo el dia`() {
        val rule = rule("00:00", "00:00", DayOfWeek.MONDAY)
        assertTrue(BlockPolicy.isActive(rule, monday.atTime(0, 0)))
        assertTrue(BlockPolicy.isActive(rule, monday.atTime(23, 59)))
        assertFalse(BlockPolicy.isActive(rule, monday.plusDays(1).atTime(0, 0)))
    }

    @Test
    fun `durante el bloqueo matutino solo se abren las permitidas y las esenciales`() {
        val withMaps = config.copy(allowedPackages = setOf("maps"))
        assertEquals(BlockReason.MorningLock, reason("juego", LockState.LOCKED, config = withMaps))
        assertNull(reason("maps", LockState.LOCKED, config = withMaps))
        assertNull(reason("telefono", LockState.LOCKED, essentials = setOf("telefono")))
        assertNull(reason("juego", LockState.UNLOCKED))
        assertNull(reason("juego", LockState.IDLE))
    }

    @Test
    fun `el horario se aplica tambien desbloqueado y a las permitidas, pero no a las esenciales`() {
        val rules = listOf(rule("09:00", "18:00"))
        val expected = BlockReason.Schedule(LocalTime.of(18, 0))
        assertEquals(expected, reason(app, LockState.UNLOCKED, rules))
        assertEquals(expected, reason(app, LockState.LOCKED, rules, config.copy(allowedPackages = setOf(app))))
        assertNull(reason(app, LockState.IDLE, rules, essentials = setOf(app)))
        assertNull(reason("otra", LockState.IDLE, rules))
    }

    @Test
    fun `el estado sigue a la hora y al circuito`() = runTest {
        val time = FakeClock(monday.atTime(4, 0))
        val read = FakeStep("leer", 1)
        val pray = FakeStep("orar", 2)
        val observe = ObserveLockStatus(FakeRepository(config), setOf(pray, read), time)
        observe().test {
            assertEquals(LockState.IDLE, awaitItem().state)
            time.now.value = monday.atTime(5, 0)
            assertEquals(LockState.LOCKED, awaitItem().state)
            read.done.value = true
            val partial = awaitItem()
            assertEquals(LockState.LOCKED, partial.state)
            assertEquals(listOf(CircuitStepStatus("leer", true), CircuitStepStatus("orar", false)), partial.steps)
            pray.done.value = true
            assertEquals(LockState.UNLOCKED, awaitItem().state)
        }
    }

    @Test
    fun `la salida de emergencia vale solo para ese dia`() = runTest {
        val time = FakeClock(monday.atTime(6, 0))
        val repository = FakeRepository(config)
        val observe = ObserveLockStatus(repository, setOf(FakeStep("leer", 1)), time)
        repository.registerEmergencyExit(monday, 0)
        assertEquals(LockState.UNLOCKED, observe().first().state)
        time.now.value = monday.plusDays(1).atTime(6, 0)
        assertEquals(LockState.LOCKED, observe().first().state)
    }
}
