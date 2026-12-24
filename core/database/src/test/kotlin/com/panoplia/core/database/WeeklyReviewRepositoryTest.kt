package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomReviewLogRepository
import com.panoplia.core.database.repository.RoomSettingsRepository
import com.panoplia.core.database.repository.RoomVerseRepository
import com.panoplia.core.database.repository.RoomWeeklyGoalRepository
import com.panoplia.core.model.EveningReminderConfig
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

/** Persistencia de la revisión semanal (Fase 3): plan de la semana, repasos por fecha y recordatorio de la noche. */
@RunWith(RobolectricTestRunner::class)
class WeeklyReviewRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PanopliaDatabase::class.java)
        .allowMainThreadQueries().build()
    private val goals = RoomWeeklyGoalRepository(db)
    private val verses = RoomVerseRepository(db.verseDao())
    private val monday = LocalDate.of(2026, 12, 28)

    @After
    fun tearDown() = db.close()

    private suspend fun addVerse(ref: String) =
        verses.addVerse(Verse(reference = ref, text = "t", version = "v", category = VerseCategory.TRUTH))

    @Test
    fun planWeek_fijaMetaYVersiculosEnOrdenYReemplazaLaEleccion() = runTest {
        val a = addVerse("Juan 1:1")
        val b = addVerse("Juan 3:16")
        val c = addVerse("Salmo 23:1")

        goals.planWeek(monday, 3, listOf(c, a, a))
        assertEquals(3, goals.observeTarget(monday).first())
        assertEquals(listOf(c, a), goals.observePlannedVerses(monday).first())

        goals.planWeek(monday, 1, listOf(b))
        assertEquals(1, goals.observeTarget(monday).first())
        assertEquals(listOf(b), goals.observePlannedVerses(monday).first())

        // Borrar el versículo lo quita del plan.
        verses.deleteVerse(b)
        assertEquals(emptyList<Long>(), goals.observePlannedVerses(monday).first())
    }

    @Test
    fun repasosEntreDosInstantes_incluyeElInicioYExcluyeElFin() = runTest {
        val verse = addVerse("Juan 1:1")
        val cardId = verses.getVerseWithCard(verse)!!.card.id
        val logs = RoomReviewLogRepository(db.reviewLogDao())
        listOf(999L, 1_000L, 1_500L, 2_000L).forEach {
            logs.log(ReviewLog(cardId = cardId, reviewedAtEpochMillis = it, grade = Grade.GOOD, recallMode = RecallMode.REFERENCE_TO_TEXT, durationMillis = 1))
        }
        assertEquals(listOf(1_000L, 1_500L), logs.observeBetween(1_000, 2_000).first().map { it.reviewedAtEpochMillis })
    }

    @Test
    fun respaldo_conservaPlanYRecordatorioDeLaNoche() = runTest {
        val a = addVerse("Juan 1:1")
        goals.planWeek(monday, 2, listOf(a))
        val settings = RoomSettingsRepository(db)
        settings.update { it.copy(eveningReminder = EveningReminderConfig(enabled = true, time = LocalTime.of(22, 15))) }
        val backup = RoomBackupRepository(db)

        val json = backup.exportJson()
        goals.planWeek(monday, 1, emptyList())
        settings.update { it.copy(eveningReminder = EveningReminderConfig()) }
        backup.importJson(json)

        assertEquals(listOf(a), goals.observePlannedVerses(monday).first())
        assertEquals(EveningReminderConfig(true, LocalTime.of(22, 15)), settings.observe().first().eveningReminder)
    }
}
