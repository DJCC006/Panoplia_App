package com.panoplia.domain.srs

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.Card
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ObserveWeeklyGoalStatusTest {

    private val today = LocalDate.of(2026, 12, 17) // jueves
    private val monday = LocalDate.of(2026, 12, 14)
    private val goals = FakeGoals()
    private val settings = FakeSettings()
    private val verses = FakeVerses()

    private val useCase = ObserveWeeklyGoalStatus(verses, goals, settings, NewVersePolicy(), FixedTime(today))

    @Test
    fun `usa la meta por defecto si la semana no tiene una`() = runTest {
        val status = useCase().first()
        assertEquals(2, status.target)
        assertEquals(NewVerseDecision.ALLOWED, status.decision)
    }

    @Test
    fun `la meta de la semana tiene prioridad`() = runTest {
        goals.targets.value = mapOf(monday to 4)
        assertEquals(4, useCase().first().target)
    }

    @Test
    fun `cuenta los aprendidos de esta semana y decide`() = runTest {
        verses.learnedQuery = Pair(monday, monday.plusDays(6))
        verses.learned.value = 2
        assertEquals(NewVerseDecision.WEEKLY_GOAL_REACHED, useCase().first().decision)
        verses.due.value = 25
        assertEquals(NewVerseDecision.TOO_MANY_PENDING_REVIEWS, useCase().first().decision)
    }

    @Test
    fun `una meta fuera de rango se limita`() = runTest {
        settings.state.value = AppSettings(weeklyGoalDefault = 9)
        assertEquals(5, useCase().first().target)
    }

    private class FixedTime(private val date: LocalDate) : TimeProvider {
        override fun now(): Instant = date.atStartOfDay(zone()).toInstant()
        override fun today(): LocalDate = date
        override fun zone(): ZoneId = ZoneId.of("UTC")
        override fun observeToday(): Flow<LocalDate> = MutableStateFlow(date)
        override fun observeMinute(): Flow<java.time.LocalDateTime> = MutableStateFlow(date.atStartOfDay())
    }

    private class FakeGoals : WeeklyGoalRepository {
        val targets = MutableStateFlow<Map<LocalDate, Int>>(emptyMap())
        override fun observeTarget(weekStart: LocalDate): Flow<Int?> = targets.map { it[weekStart] }
        override suspend fun setTarget(weekStart: LocalDate, target: Int) { targets.value = targets.value + (weekStart to target) }
        override fun observePlannedVerses(weekStart: LocalDate): Flow<List<Long>> = MutableStateFlow(emptyList())
        override suspend fun planWeek(weekStart: LocalDate, target: Int, verseIds: List<Long>) = setTarget(weekStart, target)
    }

    private class FakeSettings : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        override fun observe(): Flow<AppSettings> = state
        override suspend fun update(transform: (AppSettings) -> AppSettings) { state.value = transform(state.value) }
    }

    private class FakeVerses : VerseRepository {
        val learned = MutableStateFlow(0)
        val due = MutableStateFlow(0)
        var learnedQuery: Pair<LocalDate, LocalDate>? = null
        override fun observeVerses(): Flow<List<Verse>> = emptyFlow()
        override fun observeVersesWithCards(): Flow<List<VerseWithCard>> = emptyFlow()
        override suspend fun getVerse(id: Long): Verse? = null
        override suspend fun getVerseWithCard(verseId: Long): VerseWithCard? = null
        override suspend fun addVerse(verse: Verse): Long = 0
        override suspend fun updateVerse(verse: Verse) = Unit
        override suspend fun deleteVerse(id: Long) = Unit
        override fun observeCard(verseId: Long): Flow<Card?> = emptyFlow()
        override suspend fun updateCard(card: Card) = Unit
        override fun observeDueCards(today: LocalDate): Flow<List<Card>> = emptyFlow()
        override fun observeDueCount(today: LocalDate): Flow<Int> = due
        override suspend fun getDueVersesWithCards(today: LocalDate): List<VerseWithCard> = emptyList()
        override fun observeLearnedCount(from: LocalDate, to: LocalDate): Flow<Int> {
            learnedQuery?.let { check(it == Pair(from, to)) { "Rango inesperado $from..$to" } }
            return learned
        }
    }
}
