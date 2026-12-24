package com.panoplia.domain.progression

import app.cash.turbine.test
import com.panoplia.core.common.DispatcherProvider
import com.panoplia.core.common.TimeProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.repository.ProgressEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class XpCalculatorTest {

    private val day = LocalDate.of(2026, 1, 12)
    private val calculator = XpCalculator()

    private fun xp(events: List<ProgressEvent>, piece: ArmorPieceId) = calculator.awards(events).filter { it.piece == piece }.sumOf { it.amount }

    @Test
    fun `la lectura da XP al cinturon una vez por dia y la nota suma extra`() {
        val events = listOf(
            ProgressEvent.ReadingCompleted(day, minutes = 10, hasNote = false),
            ProgressEvent.ReadingCompleted(day, minutes = 5, hasNote = true),
        )
        assertEquals(25, xp(events, ArmorPieceId.BELT_OF_TRUTH))
    }

    @Test
    fun `solo los repasos correctos dan XP a la espada`() {
        val events = Grade.entries.map { ProgressEvent.ReviewGraded(day, verseId = 1, grade = it) }
        assertEquals(15, xp(events, ArmorPieceId.SWORD_OF_THE_SPIRIT))
    }

    @Test
    fun `aprender da XP a la espada`() {
        assertEquals(30, xp(listOf(ProgressEvent.VerseLearned(day, 1)), ArmorPieceId.SWORD_OF_THE_SPIRIT))
    }

    @Test
    fun `dominar da XP a la espada y a la pieza de la categoria`() {
        val events = listOf(ProgressEvent.VerseMastered(day, 1, ArmorPieceId.SHIELD_OF_FAITH))
        assertEquals(100, xp(events, ArmorPieceId.SWORD_OF_THE_SPIRIT))
        assertEquals(100, xp(events, ArmorPieceId.SHIELD_OF_FAITH))
    }

    @Test
    fun `dominar sin pieza o con la espada no duplica el XP`() {
        val events = listOf(ProgressEvent.VerseMastered(day, 1, null), ProgressEvent.VerseMastered(day, 2, ArmorPieceId.SWORD_OF_THE_SPIRIT))
        assertEquals(200, calculator.awards(events).sumOf { it.amount })
    }

    @Test
    fun `la oracion da 2 XP por minuto con tope diario`() {
        assertEquals(20, xp(listOf(ProgressEvent.PrayerLogged(day, 10)), ArmorPieceId.PRAYER))
        val long = listOf(ProgressEvent.PrayerLogged(day, 25), ProgressEvent.PrayerLogged(day, 20))
        assertEquals(60, xp(long, ArmorPieceId.PRAYER))
        val twoDays = listOf(ProgressEvent.PrayerLogged(day, 40), ProgressEvent.PrayerLogged(day.plusDays(1), 40))
        assertEquals(120, xp(twoDays, ArmorPieceId.PRAYER))
    }

    @Test
    fun `cada 7 dias seguidos de lectura hay bonus de racha`() {
        val events = (0L until 15L).filter { it != 7L }.map { ProgressEvent.ReadingCompleted(day.plusDays(it), 5, false) }
        val bonuses = calculator.awards(events).filter { it.source == XpSource.STREAK_MILESTONE }
        // Días 0-6 (7 seguidos) dan bonus; el hueco del día 7 reinicia; 8-14 son otros 7.
        assertEquals(listOf(day.plusDays(6), day.plusDays(14)), bonuses.map { it.date })
    }

    @Test
    fun `las reglas son configurables y el resultado esta en orden cronologico`() {
        val custom = XpCalculator(XpRules(readingXp = 50, readingNoteBonusXp = 0))
        val events = listOf(ProgressEvent.ReadingCompleted(day.plusDays(1), 5, true), ProgressEvent.ReadingCompleted(day, 5, true))
        val awards = custom.awards(events)
        assertEquals(listOf(day, day.plusDays(1)), awards.map { it.date })
        assertEquals(100, awards.sumOf { it.amount })
    }
}

class LevelsTest {
    private val curve = LevelCurve()

    @Test
    fun `nivel 1 con 0 XP y cuesta 100 x n subir`() {
        assertEquals(LevelProgress(1, 0, 100), curve.progressFor(0))
        assertEquals(LevelProgress(1, 99, 100), curve.progressFor(99))
        assertEquals(LevelProgress(2, 0, 200), curve.progressFor(100))
        assertEquals(LevelProgress(3, 50, 300), curve.progressFor(350))
    }

    @Test
    fun `rango sale del nivel promedio redondeado hacia abajo`() {
        assertEquals(Rank.E, Rank.forAverageLevel(1.0))
        assertEquals(Rank.E, Rank.forAverageLevel(4.9))
        assertEquals(Rank.D, Rank.forAverageLevel(5.0))
        assertEquals(Rank.C, Rank.forAverageLevel(14.0))
        assertEquals(Rank.B, Rank.forAverageLevel(19.5))
        assertEquals(Rank.A, Rank.forAverageLevel(29.9))
        assertEquals(Rank.S, Rank.forAverageLevel(42.0))
    }
}

class ObserveArmorStatusTest {

    private object SameThread : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private val today = LocalDate.of(2026, 1, 14)

    private class FixedClock(private val date: LocalDate) : TimeProvider {
        override fun now(): Instant = date.atStartOfDay(zone()).toInstant()
        override fun today(): LocalDate = date
        override fun zone(): ZoneId = ZoneId.of("UTC")
        override fun observeToday(): Flow<LocalDate> = flowOf(date)
        override fun observeMinute(): Flow<LocalDateTime> = flowOf(date.atStartOfDay())
    }

    private class FakeEvents : ProgressEventRepository {
        val events = MutableStateFlow<List<ProgressEvent>>(emptyList())
        override fun observeAll(): Flow<List<ProgressEvent>> = events
    }

    @Test
    fun `sin eventos las siete piezas estan en nivel 1 y rango E`() = runTest {
        val repo = FakeEvents()
        ObserveArmorStatus(repo, XpCalculator(), LevelCurve(), FixedClock(today), SameThread)().test {
            val status = awaitItem()
            assertEquals(ArmorPieces.ALL, status.pieces.map { it.id })
            assertTrue(status.pieces.all { it.progress.level == 1 })
            assertEquals(Rank.E, status.rank)
            assertEquals(0, status.totalXp)
        }
    }

    @Test
    fun `suma XP por pieza, XP de hoy e historial reciente primero`() = runTest {
        val repo = FakeEvents()
        ObserveArmorStatus(repo, XpCalculator(), LevelCurve(), FixedClock(today), SameThread)().test {
            awaitItem()
            repo.events.value = listOf(
                ProgressEvent.ReadingCompleted(today.minusDays(1), 10, false),
                ProgressEvent.VerseMastered(today, 1, ArmorPieceId.HELMET_OF_SALVATION),
                ProgressEvent.PrayerLogged(today, 10),
            )
            val status = awaitItem()
            assertEquals(20, status.piece(ArmorPieceId.BELT_OF_TRUTH).totalXp)
            assertEquals(2, status.piece(ArmorPieceId.SWORD_OF_THE_SPIRIT).progress.level)
            assertEquals(2, status.piece(ArmorPieceId.HELMET_OF_SALVATION).progress.level)
            assertEquals(240, status.totalXp)
            assertEquals(220, status.todayXp)
            assertEquals(today.minusDays(1), status.history.last().date)
            assertEquals(today, status.history.first().date)
        }
    }

    @Test
    fun `XP de la semana por pieza con la mas fuerte y la mas debil`() = runTest {
        // today es miércoles 14; la semana empieza el lunes 12.
        val repo = FakeEvents()
        repo.events.value = listOf(
            ProgressEvent.ServiceActionDone(today.minusDays(9)),
            ProgressEvent.ServiceActionDone(today.minusDays(1)),
            ProgressEvent.GratitudeLogged(today.minusDays(2)),
            ProgressEvent.GratitudeLogged(today),
        )
        ObserveArmorStatus(repo, XpCalculator(), LevelCurve(), FixedClock(today), SameThread)().test {
            val status = awaitItem()
            assertEquals(7, status.weekXp.size)
            assertEquals(40, status.weekXp[ArmorPieceId.GOSPEL_OF_PEACE])
            assertEquals(80, status.piece(ArmorPieceId.GOSPEL_OF_PEACE).totalXp)
            assertEquals(10, status.weekXp[ArmorPieceId.SHIELD_OF_FAITH])
            assertEquals(ArmorPieceId.GOSPEL_OF_PEACE, status.strongestThisWeek?.id)
            assertEquals(0, status.weekXp[status.weakestThisWeek!!.id])
        }
    }

    @Test
    fun `sin XP esta semana no hay pieza mas fuerte`() = runTest {
        val repo = FakeEvents()
        repo.events.value = listOf(ProgressEvent.ServiceActionDone(today.minusDays(9)))
        ObserveArmorStatus(repo, XpCalculator(), LevelCurve(), FixedClock(today), SameThread)().test {
            val status = awaitItem()
            assertEquals(null, status.strongestThisWeek)
            // A igualdad de XP semanal, la más débil es la de menos XP total (no el Calzado).
            assertTrue(status.weakestThisWeek!!.id != ArmorPieceId.GOSPEL_OF_PEACE)
        }
    }
}

class XpBlock2Test {
    private val day = LocalDate.of(2026, 1, 12)
    private val calculator = XpCalculator()
    private fun xp(events: List<ProgressEvent>, piece: ArmorPieceId) = calculator.awards(events).filter { it.piece == piece }.sumOf { it.amount }

    @Test
    fun `el check-in da 10 XP por regla cumplida a la coraza, con tope, y cuenta el ultimo del dia`() {
        assertEquals(20, xp(listOf(ProgressEvent.LifeRulesCheckedIn(day, kept = 2, total = 3)), ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS))
        assertEquals(30, xp(listOf(ProgressEvent.LifeRulesCheckedIn(day, kept = 5, total = 5)), ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS))
        val redone = listOf(ProgressEvent.LifeRulesCheckedIn(day, 3, 3), ProgressEvent.LifeRulesCheckedIn(day, 1, 3))
        assertEquals(10, xp(redone, ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS))
    }

    @Test
    fun `las tres misiones dan bonus a cinturon, espada y oracion una vez por dia`() {
        val events = listOf(ProgressEvent.DailyMissionsCompleted(day, false), ProgressEvent.DailyMissionsCompleted(day, false))
        assertEquals(10, xp(events, ArmorPieceId.BELT_OF_TRUTH))
        assertEquals(10, xp(events, ArmorPieceId.SWORD_OF_THE_SPIRIT))
        assertEquals(10, xp(events, ArmorPieceId.PRAYER))
        assertEquals(30, calculator.awards(events).sumOf { it.amount })
    }

    @Test
    fun `el modo monje a tiempo suma XP al cinturon y a la oracion`() {
        val awards = calculator.awards(listOf(ProgressEvent.DailyMissionsCompleted(day, monkModeOnTime = true)))
        assertEquals(listOf(ArmorPieceId.BELT_OF_TRUTH, ArmorPieceId.PRAYER), awards.filter { it.source == XpSource.MONK_MODE }.map { it.piece })
        assertEquals(60, awards.sumOf { it.amount })
    }
}

class XpBlock3Test {
    private val day = LocalDate.of(2026, 1, 12)
    private val calculator = XpCalculator()
    private fun shield(events: List<ProgressEvent>) =
        calculator.awards(events).filter { it.piece == ArmorPieceId.SHIELD_OF_FAITH }.sumOf { it.amount }

    @Test
    fun `una peticion respondida da 20 XP al escudo una sola vez`() {
        assertEquals(20, shield(listOf(ProgressEvent.PrayerAnswered(day, 1), ProgressEvent.PrayerAnswered(day.plusDays(1), 1))))
        assertEquals(40, shield(listOf(ProgressEvent.PrayerAnswered(day, 1), ProgressEvent.PrayerAnswered(day, 2))))
    }

    @Test
    fun `la gratitud da 5 XP por entrada hasta 3 al dia`() {
        assertEquals(10, shield(List(2) { ProgressEvent.GratitudeLogged(day) }))
        assertEquals(15, shield(List(5) { ProgressEvent.GratitudeLogged(day) }))
        assertEquals(30, shield(List(5) { ProgressEvent.GratitudeLogged(day) } + List(4) { ProgressEvent.GratitudeLogged(day.plusDays(1)) }))
    }
}

class XpBlock4Test {
    // 2026-01-12 es lunes.
    private val monday = LocalDate.of(2026, 1, 12)
    private val calculator = XpCalculator()
    private fun xp(events: List<ProgressEvent>, piece: ArmorPieceId) = calculator.awards(events).filter { it.piece == piece }.sumOf { it.amount }

    @Test
    fun `la accion de servicio da 40 XP al calzado una vez por semana`() {
        val sameWeek = listOf(ProgressEvent.ServiceActionDone(monday), ProgressEvent.ServiceActionDone(monday.plusDays(6)))
        assertEquals(40, xp(sameWeek, ArmorPieceId.GOSPEL_OF_PEACE))
        val twoWeeks = listOf(ProgressEvent.ServiceActionDone(monday.plusDays(6)), ProgressEvent.ServiceActionDone(monday.plusDays(7)))
        assertEquals(80, xp(twoWeeks, ArmorPieceId.GOSPEL_OF_PEACE))
    }

    @Test
    fun `la reflexion semanal da 40 XP al yelmo una vez por semana`() {
        val events = listOf(
            ProgressEvent.WeeklyReflectionWritten(monday.plusDays(2)),
            ProgressEvent.WeeklyReflectionWritten(monday.plusDays(3)),
            ProgressEvent.WeeklyReflectionWritten(monday.plusDays(8)),
        )
        assertEquals(80, xp(events, ArmorPieceId.HELMET_OF_SALVATION))
    }
}

class XpPhase25Test {
    @Test
    fun `un dia sin intentos da 15 XP a la coraza una vez`() {
        val day = LocalDate.of(2026, 1, 12)
        val awards = XpCalculator().awards(listOf(ProgressEvent.BlockFreeDay(day), ProgressEvent.BlockFreeDay(day)))
        assertEquals(15, awards.filter { it.piece == ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS }.sumOf { it.amount })
    }
}

class RankProgressTest {
    private fun status(level: Int, into: Int, rank: Rank) = ArmorStatus(
        pieces = ArmorPieces.ALL.map { PieceStatus(it, 0, LevelProgress(level, into, 100)) },
        rank = rank,
        averageLevel = level.toDouble(),
        totalXp = 0,
        todayXp = 0,
        history = emptyList(),
    )

    @Test
    fun `cuenta el XP dentro del nivel hacia el siguiente rango`() {
        // Promedio efectivo 1,5; de E (1) a D (5) hay 4 niveles.
        assertEquals(0.125f, status(level = 1, into = 50, rank = Rank.E).rankProgress, 0.0001f)
        assertEquals(0f, status(level = 1, into = 0, rank = Rank.E).rankProgress, 0.0001f)
    }

    @Test
    fun `en el rango S el anillo esta lleno`() {
        assertEquals(1f, status(level = 30, into = 0, rank = Rank.S).rankProgress, 0.0001f)
    }
}
