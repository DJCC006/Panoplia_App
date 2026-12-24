package com.panoplia.feature.today

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.testing.FakePrayerRepository
import com.panoplia.core.testing.FakeReadingRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FakeWeeklyEntryRepository
import com.panoplia.core.testing.FakeWeeklyGoalRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.TestDispatcherProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.core.testing.FakeLifeRuleRepository
import com.panoplia.core.testing.FakeProgressEventRepository
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.StreakCalculator
import com.panoplia.domain.progression.XpCalculator
import com.panoplia.domain.srs.NewVersePolicy
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TodayViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 20)
    private val time = FixedTimeProvider(today)
    private val reading = FakeReadingRepository()
    private val verses = FakeVerseRepository()
    private val prayers = FakePrayerRepository()
    private val goals = FakeWeeklyGoalRepository()
    private val weekly = ObserveWeeklyGoalStatus(verses, goals, FakeSettingsRepository(), NewVersePolicy(), time)

    private val events = FakeProgressEventRepository()
    private val lifeRules = FakeLifeRuleRepository()
    private val weeklyEntries = FakeWeeklyEntryRepository()
    private val armor = ObserveArmorStatus(events, XpCalculator(), LevelCurve(), time, TestDispatcherProvider())

    private fun viewModel() = TodayViewModel(ObserveTodayUseCase(reading, prayers, lifeRules, weeklyEntries, goals, weekly, StreakCalculator(), armor, time))

    private suspend fun addDueVerse() {
        val id = verses.addVerse(Verse(reference = "Juan 3:16", text = "Porque de tal manera", version = "RVR1960", category = VerseCategory.PROMISE))
        verses.updateCard(verses.getVerseWithCard(id)!!.card.copy(stage = CardStage.REVIEW, dueDate = today))
    }

    @Test
    fun `sin datos la siguiente accion es leer`() = runTest {
        viewModel().uiState.test {
            val state = awaitReadyState()
            assertFalse(state.summary.readingDone)
            assertEquals(0, state.summary.dueReviews)
            assertEquals(1, state.completedMissions)
            assertEquals(TodayAction.READ, state.nextAction)
            assertTrue(state.offerNewVerse)
            assertEquals(2, state.summary.weeklyTarget)
        }
    }

    @Test
    fun `registrar la lectura actualiza la mision, la racha y la siguiente accion`() = runTest {
        reading.log(ReadingLog(date = today.minusDays(1), passage = "Juan 1", minutes = 10))
        addDueVerse()
        viewModel().uiState.test {
            var state = awaitReadyState()
            assertEquals(1, state.summary.streakDays)
            assertTrue(state.summary.streakAtRisk)
            assertEquals(1, state.summary.dueReviews)

            reading.log(ReadingLog(date = today, passage = "Juan 2", minutes = 8))
            // combine puede emitir un estado intermedio; se espera al estado final.
            state = awaitReadyState { it.summary.readingDone && it.summary.streakDays == 2 }
            assertEquals("Juan 2", state.summary.readingPassage)
            assertFalse(state.summary.streakAtRisk)
            assertEquals(TodayAction.REVIEW, state.nextAction)
        }
    }

    @Test
    fun `con la meta cumplida y todo hecho no queda accion`() = runTest {
        reading.log(ReadingLog(date = today, passage = "Juan 2", minutes = 8))
        repeat(2) {
            val id = verses.addVerse(Verse(reference = "V$it", text = "t", version = "v", category = VerseCategory.TRUTH))
            verses.updateCard(verses.getVerseWithCard(id)!!.card.copy(stage = CardStage.REVIEW, dueDate = today.plusDays(1), learnedAt = today))
        }
        viewModel().uiState.test {
            val state = awaitReadyState()
            assertEquals(2, state.summary.weeklyLearned)
            assertFalse(state.offerNewVerse)
            assertEquals(TodayAction.PRAY, state.nextAction)
            prayers.log(PrayerLog(date = today, minutes = 5))
            val done = awaitReadyState { it.summary.prayerMinutes == 5 }
            assertEquals(3, done.completedMissions)
            assertNull(done.nextAction)
        }
    }

    @Test
    fun `al pasar la medianoche empieza un dia nuevo`() = runTest {
        reading.log(ReadingLog(date = today, passage = "Juan 2", minutes = 8))
        viewModel().uiState.test {
            assertTrue(awaitReadyState().summary.readingDone)
            time.date = today.plusDays(1)
            val state = awaitReadyState { it.summary.date == today.plusDays(1) }
            assertFalse(state.summary.readingDone)
            assertTrue(state.summary.streakAtRisk)
        }
    }

    private suspend fun ReceiveTurbine<TodayUiState>.awaitReadyState(
        predicate: (TodayUiState.Ready) -> Boolean = { true },
    ): TodayUiState.Ready {
        while (true) {
            val item = awaitItem()
            if (item is TodayUiState.Ready && predicate(item)) return item
        }
    }

    @Test
    fun `el cierre del dia refleja las reglas y el check-in`() = runTest {
        val a = lifeRules.saveRule(com.panoplia.core.model.LifeRule(text = "A"))
        lifeRules.saveRule(com.panoplia.core.model.LifeRule(text = "B"))
        viewModel().uiState.test {
            assertEquals(ClosingStatus(total = 2), awaitReadyState().summary.closing)
            lifeRules.saveChecks(today, mapOf(a to true))
            assertEquals(ClosingStatus(total = 2, checkedIn = true, kept = 1), (expectMostRecentItem() as TodayUiState.Ready).summary.closing)
        }
    }

    @Test
    fun `el domingo muestra la revision semanal hasta planificar la proxima semana`() = runTest {
        // El 20 de diciembre de 2026 es domingo.
        viewModel().uiState.test {
            var state = awaitReadyState()
            assertTrue(state.summary.reviewDay)
            assertFalse(state.summary.nextWeekPlanned)
            goals.planWeek(today.plusDays(1), 2, emptyList())
            state = awaitReadyState { it.summary.nextWeekPlanned }
            assertTrue(state.summary.reviewDay)
        }
    }

    @Test
    fun `entre semana no toca la revision`() = runTest {
        time.date = today.plusDays(3)
        viewModel().uiState.test {
            assertFalse(awaitReadyState().summary.reviewDay)
        }
    }
}
