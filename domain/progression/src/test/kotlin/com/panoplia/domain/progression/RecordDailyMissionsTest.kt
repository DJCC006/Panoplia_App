package com.panoplia.domain.progression

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RecordDailyMissionsTest {

    private val day = LocalDate.of(2026, 12, 22)

    private class Clock(start: LocalDateTime) : TimeProvider {
        val now = MutableStateFlow(start)
        override fun now(): Instant = now.value.atZone(zone()).toInstant()
        override fun today(): LocalDate = now.value.toLocalDate()
        override fun zone(): ZoneId = ZoneId.of("UTC")
        override fun observeToday(): Flow<LocalDate> = now.map { it.toLocalDate() }.distinctUntilChanged()
        override fun observeMinute(): Flow<LocalDateTime> = now
    }

    private class Step(override val id: String) : CircuitStep {
        val done = MutableStateFlow(false)
        override val order = 0
        override fun isCompleted(): Flow<Boolean> = done
    }

    /** Registro y sumidero a la vez, como Room. */
    private class Store : ProgressEventRepository, ProgressEventSink {
        val events = MutableStateFlow<List<ProgressEvent>>(emptyList())
        override fun observeAll(): Flow<List<ProgressEvent>> = events
        override suspend fun emit(event: ProgressEvent) { events.value += event }
    }

    private class Monk(private val config: MonkModeConfig) : MonkModeRepository {
        override fun observeConfig(): Flow<MonkModeConfig> = flowOf(config)
        override suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) = Unit
        override fun observeRules(): Flow<List<BlockRule>> = emptyFlow()
        override suspend fun saveRule(rule: BlockRule) = Unit
        override suspend fun deleteRule(id: Long) = Unit
        override fun observeEmergencyExit(date: LocalDate): Flow<Boolean> = flowOf(false)
        override suspend fun registerEmergencyExit(date: LocalDate, atEpochMillis: Long) = Unit
        override fun observeSiteRules(): Flow<List<com.panoplia.core.model.SiteRule>> = flowOf(emptyList())
        override suspend fun saveSiteRule(rule: com.panoplia.core.model.SiteRule) = Unit
        override suspend fun deleteSiteRule(id: Long) = Unit
        override fun observeFocusSession(): Flow<com.panoplia.core.model.FocusSession?> = flowOf(null)
        override suspend fun startFocusSession(session: com.panoplia.core.model.FocusSession) = Unit
        override suspend fun recordAttempt(attempt: com.panoplia.core.model.BlockAttempt) = Unit
        override fun observeAttempts(from: LocalDate, to: LocalDate): Flow<List<com.panoplia.core.model.BlockAttempt>> = flowOf(emptyList())
    }

    private fun completions(store: Store) = store.events.value.filterIsInstance<ProgressEvent.DailyMissionsCompleted>()

    @Test
    fun `registra una sola vez cuando las tres misiones quedan hechas`() = runTest {
        val steps = listOf(Step("reading"), Step("prayer"), Step("review"))
        val store = Store()
        val clock = Clock(day.atTime(20, 0))
        val job = launch { RecordDailyMissions(steps.toSet(), store, store, Monk(MonkModeConfig()), clock).run() }
        runCurrent()
        steps[0].done.value = true; steps[1].done.value = true; runCurrent()
        assertTrue(completions(store).isEmpty())
        steps[2].done.value = true; runCurrent()
        steps[2].done.value = false; runCurrent()
        steps[2].done.value = true; runCurrent()
        assertEquals(listOf(ProgressEvent.DailyMissionsCompleted(day, monkModeOnTime = false)), completions(store))
        job.cancel()
    }

    @Test
    fun `al dia siguiente vuelve a registrar`() = runTest {
        val steps = listOf(Step("reading"))
        val store = Store()
        val clock = Clock(day.atTime(20, 0))
        val job = launch { RecordDailyMissions(steps.toSet(), store, store, Monk(MonkModeConfig()), clock).run() }
        steps[0].done.value = true; runCurrent()
        clock.now.value = day.plusDays(1).atTime(7, 0); runCurrent()
        assertEquals(listOf(day, day.plusDays(1)), completions(store).map { it.date })
        job.cancel()
    }

    @Test
    fun `modo monje a tiempo solo si esta activo y antes de la hora limite`() {
        val config = MonkModeConfig(enabled = true, deadline = LocalTime.of(9, 0))
        assertTrue(RecordDailyMissions.onTime(config, day, day, LocalTime.of(8, 59)))
        assertFalse(RecordDailyMissions.onTime(config, day, day, LocalTime.of(9, 0)))
        assertFalse(RecordDailyMissions.onTime(config.copy(enabled = false), day, day, LocalTime.of(6, 0)))
        assertFalse(RecordDailyMissions.onTime(config, day, day.plusDays(1), LocalTime.of(6, 0)))
    }
}
