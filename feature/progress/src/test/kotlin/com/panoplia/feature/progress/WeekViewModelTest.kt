package com.panoplia.feature.progress

import app.cash.turbine.test
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeMonkModeRepository
import com.panoplia.core.testing.FakeProgressEventRepository
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FakeReviewLogRepository
import com.panoplia.core.testing.TestDispatcherProvider
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.XpCalculator
import com.panoplia.domain.srs.Retention
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FakeWeeklyEntryRepository
import com.panoplia.core.testing.FakeWeeklyGoalRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.srs.NewVersePolicy
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
    private val verses = FakeVerseRepository()
    private val goals = FakeWeeklyGoalRepository()
    private val settings = FakeSettingsRepository()
    private val goal = ObserveWeeklyGoalStatus(verses, goals, settings, NewVersePolicy(), time)
    private val monk = FakeMonkModeRepository()
    private val reviewLogs = FakeReviewLogRepository()
    private val events = FakeProgressEventRepository()
    private val armor = ObserveArmorStatus(events, XpCalculator(), LevelCurve(), time, TestDispatcherProvider())
    private fun viewModel() = WeekViewModel(weeks, monk, sink, goal, time, reviewLogs, armor, verses, goals, settings, NewVersePolicy())

    private suspend fun addVerse(ref: String) = verses.addVerse(Verse(reference = ref, text = "t", version = "v", category = VerseCategory.TRUTH))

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

    @Test
    fun `los intentos de la semana se agrupan por objetivo`() = runTest {
        fun attempt(date: LocalDate, target: String, kind: BlockTargetKind) = BlockAttempt(date = date, atEpochMillis = 0, target = target, kind = kind)
        monk.attempts.value = listOf(
            attempt(monday, "youtube.com", BlockTargetKind.SITE),
            attempt(today, "youtube.com", BlockTargetKind.SITE),
            attempt(today, "com.instagram.android", BlockTargetKind.APP),
            attempt(monday.minusDays(1), "youtube.com", BlockTargetKind.SITE),
        )
        viewModel().state.test {
            var state = awaitItem()
            if (state.loading) state = awaitItem()
            assertEquals(listOf(AttemptCount("youtube.com", BlockTargetKind.SITE, 2), AttemptCount("com.instagram.android", BlockTargetKind.APP, 1)), state.attempts)
            assertEquals(3, state.totalAttempts)
        }
    }

    /** Mantiene el estado suscrito: con despachadores sin cola, value está al día tras cada acción. */
    private fun TestScope.started(vm: WeekViewModel): WeekViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        return vm
    }

    @Test
    fun `resumen con retencion de la semana y piezas mas fuerte y mas debil`() = runTest {
        val zone = time.zone()
        fun log(day: LocalDate, grade: Grade) = ReviewLog(cardId = 1, reviewedAtEpochMillis = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), grade = grade, recallMode = RecallMode.REFERENCE_TO_TEXT, durationMillis = 0)
        reviewLogs.state.value = listOf(
            log(monday.minusDays(1), Grade.AGAIN), // semana anterior: no cuenta
            log(monday, Grade.GOOD),
            log(today, Grade.EASY),
            log(today, Grade.HARD),
            log(today, Grade.GOOD),
        )
        events.events.value = listOf(ProgressEvent.ServiceActionDone(monday))
        val state = started(viewModel()).state.value
        assertFalse(state.loading)
        assertEquals(Retention(3, 4), state.retention)
        assertEquals(75, state.retention.percent)
        assertEquals(ArmorPieceId.GOSPEL_OF_PEACE, state.strongest?.id)
        assertEquals(40, state.strongest?.weekXp)
        assertEquals(0, state.weakest?.weekXp)
    }

    @Test
    fun `el plan de la proxima semana limita los versiculos a la meta y se guarda`() = runTest {
        val a = addVerse("Juan 1:1")
        val b = addVerse("Juan 3:16")
        val c = addVerse("Salmo 23:1")
        val learned = addVerse("Romanos 8:28")
        verses.updateCard(verses.getVerseWithCard(learned)!!.card.copy(stage = CardStage.REVIEW, dueDate = today.plusDays(3)))
        val next = monday.plusWeeks(1)
        val vm = started(viewModel())
        fun plan() = vm.state.value.plan

        assertEquals(next, plan().weekStart)
        assertEquals(2, plan().target) // la meta por defecto
        assertEquals(listOf(a, b, c), plan().candidates.map { it.verseId })
        assertFalse(plan().saved)

        vm.togglePlannedVerse(c)
        vm.togglePlannedVerse(a)
        vm.togglePlannedVerse(b) // ya hay 2 de 2: no entra
        assertEquals(listOf(c, a), plan().selected)

        vm.changePlanTarget(-1)
        assertEquals(1, plan().target)
        assertEquals(listOf(c), plan().selected)
        vm.changePlanTarget(-1) // no baja del mínimo
        assertEquals(1, plan().target)

        vm.savePlan()
        assertTrue(plan().saved)
        assertFalse(plan().dirty)
        assertEquals(1, goals.observeTarget(next).first())
        assertEquals(listOf(c), goals.observePlannedVerses(next).first())
        // La meta de esta semana no cambia.
        assertEquals(null, goals.observeTarget(monday).first())
    }
}
