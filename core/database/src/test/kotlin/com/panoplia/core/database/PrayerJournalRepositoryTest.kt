package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomPrayerJournalRepository
import com.panoplia.core.database.repository.RoomPrayerRepository
import com.panoplia.core.database.repository.RoomProgressEventRepository
import com.panoplia.core.database.repository.RoomProgressEventSink
import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.PrayerRequest
import com.panoplia.core.model.event.ProgressEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class PrayerJournalRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PanopliaDatabase::class.java)
        .allowMainThreadQueries().build()
    private val journal = RoomPrayerJournalRepository(db.prayerJournalDao())
    private val day = LocalDate.of(2026, 12, 22)

    @After
    fun tearDown() = db.close()

    @Test
    fun peticiones_pendientesPrimeroYRespondidasUnaVez() = runTest {
        val a = journal.addRequest(PrayerRequest(text = " Por mi familia ", createdOn = day.minusDays(2)))
        val b = journal.addRequest(PrayerRequest(text = "Trabajo", createdOn = day.minusDays(1)))
        val c = journal.addRequest(PrayerRequest(text = "Salud", createdOn = day))
        assertEquals(listOf(c, b, a), journal.observeRequests().first().map { it.id })

        assertTrue(journal.markAnswered(a, day, " Sanó "))
        assertFalse(journal.markAnswered(a, day.plusDays(1), "otra vez"))
        journal.archiveRequest(b)

        val list = journal.observeRequests().first()
        assertEquals(listOf(c, a), list.map { it.id })
        assertEquals("Por mi familia", list.last().text)
        assertEquals(day, list.last().answeredOn)
        assertEquals("Sanó", list.last().answerNote)
    }

    @Test
    fun gratitudYSesionesRecientes() = runTest {
        journal.addGratitude(GratitudeEntry(date = day.minusDays(1), text = "Ayer"))
        val hoy = journal.addGratitude(GratitudeEntry(date = day, text = "Hoy"))
        assertEquals(listOf("Hoy"), journal.observeGratitude(1).first().map { it.text })
        journal.deleteGratitude(hoy)
        assertEquals(listOf("Ayer"), journal.observeGratitude(10).first().map { it.text })

        val prayers = RoomPrayerRepository(db.prayerLogDao())
        prayers.log(PrayerLog(date = day.minusDays(3), minutes = 5))
        prayers.log(PrayerLog(date = day, minutes = 10, note = "Nota"))
        assertEquals(listOf(10, 5), prayers.observeRecentLogs(5).first().map { it.minutes })
    }

    @Test
    fun respaldoYEventosDelDiario() = runTest {
        val sink = RoomProgressEventSink(db.progressEventDao())
        val events = listOf(ProgressEvent.PrayerAnswered(day, 7), ProgressEvent.GratitudeLogged(day))
        events.forEach { sink.emit(it) }
        val id = journal.addRequest(PrayerRequest(text = "A", createdOn = day))
        journal.markAnswered(id, day, null)
        journal.addGratitude(GratitudeEntry(date = day, text = "Gracias"))
        val backup = RoomBackupRepository(db)

        val json = backup.exportJson()
        journal.archiveRequest(id)
        backup.importJson(json)

        assertEquals(events, RoomProgressEventRepository(db.progressEventDao()).observeAll().first())
        assertEquals(listOf("A"), journal.observeRequests().first().map { it.text })
        assertEquals(listOf("Gracias"), journal.observeGratitude(5).first().map { it.text })
    }
}
