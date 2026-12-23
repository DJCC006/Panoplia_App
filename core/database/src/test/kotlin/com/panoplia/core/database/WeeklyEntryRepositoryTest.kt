package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomProgressEventRepository
import com.panoplia.core.database.repository.RoomProgressEventSink
import com.panoplia.core.database.repository.RoomWeeklyEntryRepository
import com.panoplia.core.database.repository.RoomWeeklyGoalRepository
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.model.event.ProgressEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class WeeklyEntryRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PanopliaDatabase::class.java)
        .allowMainThreadQueries().build()
    private val weeks = RoomWeeklyEntryRepository(db)
    private val monday = LocalDate.of(2026, 12, 21)

    @After
    fun tearDown() = db.close()

    @Test
    fun servicioYReflexion_seGuardanSinTocarLaMetaSemanal() = runTest {
        assertEquals(WeeklyEntry(monday), weeks.observe(monday).first())

        weeks.saveServiceAction(monday, ServiceKind.SERVE, " Ayudé a un vecino ", monday.plusDays(1))
        weeks.saveServiceAction(monday, ServiceKind.SHARE_VERSE, null, monday.plusDays(3))
        weeks.saveReflection(monday, "Aprendí a confiar", monday.plusDays(6))

        val entry = weeks.observe(monday).first()
        assertEquals(ServiceKind.SHARE_VERSE, entry.serviceKind)
        assertNull(entry.serviceNote)
        // La fecha de hecho es la primera.
        assertEquals(monday.plusDays(1), entry.serviceDoneOn)
        assertEquals("Aprendí a confiar", entry.reflection)
        // Guardar la semana no fija una meta para ella.
        assertNull(RoomWeeklyGoalRepository(db).observeTarget(monday).first())
        assertEquals(WeeklyEntry(monday.plusDays(7)), weeks.observe(monday.plusDays(7)).first())
    }

    @Test
    fun respaldoYEventosSemanales() = runTest {
        val sink = RoomProgressEventSink(db.progressEventDao())
        val events = listOf(ProgressEvent.ServiceActionDone(monday), ProgressEvent.WeeklyReflectionWritten(monday))
        events.forEach { sink.emit(it) }
        weeks.saveReflection(monday, "Texto", monday)
        val backup = RoomBackupRepository(db)

        val json = backup.exportJson()
        weeks.saveReflection(monday, "Otro", monday)
        backup.importJson(json)

        assertEquals(events, RoomProgressEventRepository(db.progressEventDao()).observeAll().first())
        assertEquals("Texto", weeks.observe(monday).first().reflection)
    }
}
