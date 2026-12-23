package com.panoplia.domain.monkmode

import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.extension.InstalledApp
import com.panoplia.core.model.extension.LockState
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

class SiteMatcherTest {
    @Test
    fun `normaliza lo que escribe el usuario`() {
        assertEquals("youtube.com", SiteMatcher.normalizeDomain(" https://www.YouTube.com/watch?v=1 "))
        assertEquals("instagram.com", SiteMatcher.normalizeDomain("instagram.com"))
        assertEquals("m.facebook.com", SiteMatcher.normalizeDomain("m.facebook.com:443/home"))
        assertNull(SiteMatcher.normalizeDomain("youtube"))
        assertNull(SiteMatcher.normalizeDomain("como orar mejor"))
        assertNull(SiteMatcher.normalizeDomain(""))
    }

    @Test
    fun `reconoce subdominios pero no dominios parecidos`() {
        assertTrue(SiteMatcher.matches("m.youtube.com", "youtube.com"))
        assertTrue(SiteMatcher.matches("youtube.com", "youtube.com"))
        assertFalse(SiteMatcher.matches("notyoutube.com", "youtube.com"))
        assertEquals("example.com", SiteMatcher.hostFromAddress("https://example.com/hola"))
    }
}

class FocusAndSitesPolicyTest {
    private val monday = LocalDate.of(2026, 12, 21)
    private val app = "com.instagram.android"
    private val config = MonkModeConfig(enabled = true)
    private val rule = BlockRule(packageName = app, appName = "Instagram", start = LocalTime.of(20, 0), end = LocalTime.of(22, 0), enabled = false)

    @Test
    fun `la sesion de enfoque bloquea toda app de la lista a cualquier hora`() {
        val now = monday.atTime(10, 0)
        assertNull(BlockPolicy.reasonToBlock(app, emptySet(), LockState.IDLE, config, listOf(rule), now))
        assertEquals(BlockReason.Focus(LocalTime.of(11, 0)), BlockPolicy.reasonToBlock(app, emptySet(), LockState.IDLE, config, listOf(rule), now, LocalTime.of(11, 0)))
        // Las esenciales y las apps fuera de la lista siguen libres.
        assertNull(BlockPolicy.reasonToBlock(app, setOf(app), LockState.IDLE, config, listOf(rule), now, LocalTime.of(11, 0)))
        assertNull(BlockPolicy.reasonToBlock("otra.app", emptySet(), LockState.IDLE, config, listOf(rule), now, LocalTime.of(11, 0)))
    }

    @Test
    fun `los sitios se bloquean por horario o por sesion de enfoque`() {
        val site = SiteRule(domain = "youtube.com", start = LocalTime.of(9, 0), end = LocalTime.of(18, 0), days = setOf(DayOfWeek.MONDAY))
        assertEquals("youtube.com" to BlockReason.Schedule(LocalTime.of(18, 0)), BlockPolicy.reasonToBlockSite("m.youtube.com", listOf(site), monday.atTime(10, 0)))
        assertNull(BlockPolicy.reasonToBlockSite("m.youtube.com", listOf(site), monday.atTime(19, 0)))
        assertEquals(
            "youtube.com" to BlockReason.Focus(LocalTime.of(20, 0)),
            BlockPolicy.reasonToBlockSite("youtube.com", listOf(site), monday.atTime(19, 0), LocalTime.of(20, 0)),
        )
        assertNull(BlockPolicy.reasonToBlockSite("example.com", listOf(site), monday.atTime(10, 0), LocalTime.of(20, 0)))
    }
}

class ObserveFocusSessionTest {
    private val start = LocalDate.of(2026, 12, 21).atTime(10, 0)

    @Test
    fun `una sesion dura lo elegido y no se puede empezar otra encima`() = runTest {
        val clock = FakeClock(start)
        val repo = FakeRepository(MonkModeConfig())
        val focus = ObserveFocusSession(repo, clock)
        assertNull(focus().first())
        assertTrue(focus.start(25))
        assertFalse(focus.start(50))
        assertEquals(clock.now().plusSeconds(25 * 60L), focus().first()!!.endsAt)
        clock.now.value = start.plusMinutes(25)
        assertNull(focus().first())
        assertTrue(focus.start(50))
    }
}

class RecordBlockFreeDaysTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val yesterday = today.minusDays(1)

    private class Blocker(var enabled: Boolean) : BlockerController {
        override fun isServiceEnabled() = enabled
        override suspend fun installedApps(): List<InstalledApp> = emptyList()
    }

    private class Store : ProgressEventRepository, ProgressEventSink {
        val events = MutableStateFlow<List<ProgressEvent>>(emptyList())
        override fun observeAll(): Flow<List<ProgressEvent>> = events
        override suspend fun emit(event: ProgressEvent) { events.value += event }
    }

    private fun setup(config: MonkModeConfig = MonkModeConfig(), blocker: Blocker = Blocker(true)): Triple<FakeRepository, Store, RecordBlockFreeDays> {
        val repo = FakeRepository(config)
        val store = Store()
        return Triple(repo, store, RecordBlockFreeDays(repo, blocker, store, store, FakeClock(today.atTime(7, 0))))
    }

    @Test
    fun `un dia sin intentos con algo que bloquear da el evento una sola vez`() = runTest {
        val (repo, store, record) = setup()
        repo.sites.value = listOf(SiteRule(domain = "youtube.com"))
        record.evaluate(yesterday)
        record.evaluate(yesterday)
        assertEquals(listOf<ProgressEvent>(ProgressEvent.BlockFreeDay(yesterday)), store.events.value)
    }

    @Test
    fun `no hay evento con intentos, sin nada que bloquear o sin el servicio`() = runTest {
        val (repo, store, record) = setup()
        record.evaluate(yesterday)
        assertTrue(store.events.value.isEmpty())

        repo.rules.value = listOf(BlockRule(packageName = "a", appName = "A"))
        repo.attempts.value = listOf(BlockAttempt(date = yesterday, atEpochMillis = 0, target = "a", kind = BlockTargetKind.APP))
        record.evaluate(yesterday)
        assertTrue(store.events.value.isEmpty())

        val (_, store2, record2) = setup(MonkModeConfig(enabled = true), Blocker(false))
        record2.evaluate(yesterday)
        assertTrue(store2.events.value.isEmpty())
    }
}
