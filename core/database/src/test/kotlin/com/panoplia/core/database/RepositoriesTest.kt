package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomProgressEventRepository
import com.panoplia.core.database.repository.RoomProgressEventSink
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.database.repository.RoomReadingRepository
import com.panoplia.core.database.repository.RoomSettingsRepository
import com.panoplia.core.database.repository.RoomVerseRepository
import com.panoplia.core.database.repository.RoomWeeklyGoalRepository
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Grade
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.repository.InvalidBackupException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class RepositoriesTest {

    private lateinit var db: PanopliaDatabase
    private lateinit var verses: RoomVerseRepository
    private lateinit var reading: RoomReadingRepository
    private lateinit var settings: RoomSettingsRepository
    private lateinit var goals: RoomWeeklyGoalRepository
    private lateinit var backup: RoomBackupRepository
    private lateinit var sink: RoomProgressEventSink

    private val monday = LocalDate.of(2026, 12, 14)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PanopliaDatabase::class.java).allowMainThreadQueries().build()
        verses = RoomVerseRepository(db.verseDao())
        reading = RoomReadingRepository(db.readingLogDao())
        settings = RoomSettingsRepository(db)
        goals = RoomWeeklyGoalRepository(db)
        backup = RoomBackupRepository(db)
        sink = RoomProgressEventSink(db.progressEventDao())
    }

    @After
    fun tearDown() = db.close()

    private fun verse(ref: String) = Verse(reference = ref, text = "Texto", version = "RVR1960", category = VerseCategory.TRUTH)

    @Test
    fun ajustes_porDefectoYActualizacion() = runTest {
        assertEquals(AppSettings(), settings.observe().first())
        settings.update { it.copy(weeklyGoalDefault = 3, readingPlan = ReadingPlanConfig(ReadingPlanType.BOOK, 43, monday)) }
        val saved = settings.observe().first()
        assertEquals(3, saved.weeklyGoalDefault)
        assertEquals(ReadingPlanConfig(ReadingPlanType.BOOK, 43, monday), saved.readingPlan)
    }

    @Test
    fun metaSemanal_seGuardaPorSemana() = runTest {
        assertNull(goals.observeTarget(monday).first())
        goals.setTarget(monday, 4)
        goals.setTarget(monday, 3)
        assertEquals(3, goals.observeTarget(monday).first())
        assertNull(goals.observeTarget(monday.plusWeeks(1)).first())
    }

    @Test(expected = IllegalArgumentException::class)
    fun metaSemanal_rechazaDiasQueNoSonLunes() = runTest {
        goals.setTarget(monday.plusDays(1), 2)
    }

    @Test
    fun versiculosAprendidos_seCuentanPorFecha() = runTest {
        val a = verses.addVerse(verse("A"))
        val b = verses.addVerse(verse("B"))
        verses.updateCard(verses.observeCard(a).first()!!.copy(stage = CardStage.REVIEW, learnedAt = monday))
        verses.updateCard(verses.observeCard(b).first()!!.copy(stage = CardStage.REVIEW, learnedAt = monday.minusDays(1)))
        assertEquals(1, verses.observeLearnedCount(monday, monday.plusDays(6)).first())
    }

    @Test
    fun versiculosVencidos_vienenConSuTarjeta() = runTest {
        val a = verses.addVerse(verse("A"))
        verses.addVerse(verse("B"))
        verses.updateCard(verses.observeCard(a).first()!!.copy(stage = CardStage.REVIEW, dueDate = monday))
        val due = verses.getDueVersesWithCards(monday)
        assertEquals(listOf("A"), due.map { it.verse.reference })
        assertEquals(2, verses.observeVersesWithCards().first().size)
    }

    @Test
    fun respaldo_idaYVueltaRestauraTodo() = runTest {
        val reminder = ReminderConfig(enabled = true, time = LocalTime.of(6, 45), habit = "Después del café")
        val id = verses.addVerse(verse("Efesios 6:11"))
        verses.updateCard(verses.observeCard(id).first()!!.copy(stage = CardStage.REVIEW, dueDate = monday, learnedAt = monday))
        reading.log(ReadingLog(date = monday, passage = "Efesios 6", minutes = 7, note = "Firmes"))
        settings.update { it.copy(onboardingCompleted = true, weeklyGoalDefault = 4, reminder = reminder) }
        goals.setTarget(monday, 5)
        sink.emit(ProgressEvent.ReviewGraded(monday, id, Grade.GOOD))

        val json = backup.exportJson()

        // Datos distintos antes de restaurar: deben desaparecer.
        verses.addVerse(verse("Otro"))
        settings.update { it.copy(weeklyGoalDefault = 1, reminder = ReminderConfig()) }

        backup.importJson(json)

        val restored = verses.observeVersesWithCards().first()
        assertEquals(listOf("Efesios 6:11"), restored.map { it.verse.reference })
        assertEquals(monday, restored.single().card.learnedAt)
        assertEquals("Firmes", reading.observeLog(monday).first()!!.note)
        assertEquals(4, settings.observe().first().weeklyGoalDefault)
        assertTrue(settings.observe().first().onboardingCompleted)
        assertEquals(reminder, settings.observe().first().reminder)
        assertEquals(5, goals.observeTarget(monday).first())
        assertEquals(1, db.progressEventDao().getAll().size)
        assertTrue(json.contains("\"format\": \"panoplia-backup\""))
    }

    @Test
    fun respaldo_anteriorAlRecordatorioSeImporta() = runTest {
        backup.importJson(
            """{"format":"panoplia-backup","version":1,"exportedAtEpochMillis":0,
            "settings":{"bibleVersion":"NVI","planType":"FREE","weeklyGoalDefault":3,"onboardingCompleted":true}}""",
        )
        assertEquals("NVI", settings.observe().first().bibleVersion)
        assertEquals(ReminderConfig(), settings.observe().first().reminder)
    }

    @Test
    fun respaldo_invalidoNoCambiaNada() = runTest {
        verses.addVerse(verse("Se queda"))
        for (bad in listOf("no es json", """{"format":"otra-app","version":1,"exportedAtEpochMillis":0}""", """{"format":"panoplia-backup","version":99,"exportedAtEpochMillis":0}""")) {
            try {
                backup.importJson(bad)
                fail("Debió rechazar: $bad")
            } catch (_: InvalidBackupException) {
            }
        }
        assertEquals(1, verses.observeVerses().first().size)
    }

    @Test
    fun respaldo_conTarjetaHuerfanaSeRechaza() = runTest {
        val json = """{"format":"panoplia-backup","version":1,"exportedAtEpochMillis":0,
            "cards":[{"id":1,"verseId":9,"stage":"NEW","intervalDays":0,"easeFactor":2.5,"repetitions":0,"lapses":0}]}"""
        try {
            backup.importJson(json)
            fail("Debió rechazar")
        } catch (_: InvalidBackupException) {
        }
    }

    @Test
    fun eventosDeProgreso_seLeenIgualQueSeEmitieron() = runTest {
        val events = listOf(
            ProgressEvent.ReadingCompleted(monday.plusDays(1), minutes = 7, hasNote = true),
            ProgressEvent.ReviewGraded(monday, verseId = 3, grade = Grade.HARD),
            ProgressEvent.VerseLearned(monday, verseId = 3),
            ProgressEvent.VerseMastered(monday, verseId = 3, armorPieceId = ArmorPieceId.SHIELD_OF_FAITH),
            ProgressEvent.PrayerLogged(monday, minutes = 12),
        )
        events.forEach { sink.emit(it) }
        val read = RoomProgressEventRepository(db.progressEventDao()).observeAll().first()
        // Ordenados por fecha; dentro del día, por orden de llegada.
        assertEquals(events.drop(1) + events.first(), read)
    }
}
