package com.panoplia.feature.today

import app.cash.turbine.test
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.Card
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.domain.progression.StreakCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val today = LocalDate.of(2026, 12, 20)
    private val reading = FakeReadingRepository()
    private val verses = FakeVerseRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = TodayViewModel(
        ObserveTodayUseCase(reading, verses, StreakCalculator(), FixedTime(today)),
    )

    @Test
    fun `sin datos muestra misiones pendientes salvo repaso al dia`() = runTest {
        viewModel().uiState.test {
            val state = awaitReadyState()
            assertFalse(state.summary.readingDone)
            assertEquals(0, state.summary.dueReviews)
            assertEquals(0, state.summary.streakDays)
            assertEquals(1, state.completedMissions)
        }
    }

    @Test
    fun `registrar la lectura actualiza la mision y la racha`() = runTest {
        reading.add(ReadingLog(date = today.minusDays(1), passage = "Juan 1", minutes = 10))
        verses.dueCount.value = 3
        viewModel().uiState.test {
            var state = awaitReadyState()
            assertFalse(state.summary.readingDone)
            assertEquals(1, state.summary.streakDays)
            assertTrue(state.summary.streakAtRisk)
            assertEquals(3, state.summary.dueReviews)

            reading.add(ReadingLog(date = today, passage = "Juan 2", minutes = 8))
            // combine puede emitir un estado intermedio; se espera al estado final.
            state = awaitReadyState { it.summary.readingDone && it.summary.streakDays == 2 }
            assertTrue(state.summary.readingDone)
            assertEquals("Juan 2", state.summary.readingPassage)
            assertEquals(2, state.summary.streakDays)
            assertFalse(state.summary.streakAtRisk)
            assertEquals(1, state.completedMissions)
        }
    }

    private suspend fun app.cash.turbine.ReceiveTurbine<TodayUiState>.awaitReadyState(
        predicate: (TodayUiState.Ready) -> Boolean = { true },
    ): TodayUiState.Ready {
        while (true) {
            val item = awaitItem()
            if (item is TodayUiState.Ready && predicate(item)) return item
        }
    }
}

private class FixedTime(private val date: LocalDate) : TimeProvider {
    override fun now(): Instant = date.atStartOfDay(zone()).toInstant()
    override fun today(): LocalDate = date
    override fun zone(): ZoneId = ZoneId.of("UTC")
}

private class FakeReadingRepository : ReadingRepository {
    private val logs = MutableStateFlow<List<ReadingLog>>(emptyList())
    fun add(log: ReadingLog) { logs.value = logs.value + log }
    override suspend fun log(entry: ReadingLog): Long { add(entry); return logs.value.size.toLong() }
    override fun observeLog(date: LocalDate): Flow<ReadingLog?> = logs.map { list -> list.lastOrNull { it.date == date } }
    override fun observeReadingDates(): Flow<Set<LocalDate>> = logs.map { list -> list.map { it.date }.toSet() }
}

private class FakeVerseRepository : VerseRepository {
    val dueCount = MutableStateFlow(0)
    override fun observeVerses(): Flow<List<Verse>> = emptyFlow()
    override suspend fun getVerse(id: Long): Verse? = null
    override suspend fun addVerse(verse: Verse): Long = 0
    override suspend fun deleteVerse(id: Long) = Unit
    override fun observeCard(verseId: Long): Flow<Card?> = emptyFlow()
    override suspend fun updateCard(card: Card) = Unit
    override fun observeDueCards(today: LocalDate): Flow<List<Card>> = emptyFlow()
    override fun observeDueCount(today: LocalDate): Flow<Int> = dueCount
}
