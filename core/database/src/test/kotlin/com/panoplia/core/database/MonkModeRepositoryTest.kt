package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomMonkModeRepository
import com.panoplia.core.database.repository.RoomPrayerRepository
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.PrayerLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class MonkModeRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PanopliaDatabase::class.java)
        .allowMainThreadQueries().build()
    private val monk = RoomMonkModeRepository(db)
    private val prayer = RoomPrayerRepository(db.prayerLogDao())
    private val backup = RoomBackupRepository(db)
    private val monday = LocalDate.of(2026, 12, 21)
    private val config = MonkModeConfig(true, LocalTime.of(4, 30), LocalTime.of(8, 15), 7, 10, setOf("a.b", "c.d"))
    private val rule = BlockRule(packageName = "x.y", appName = "X", start = LocalTime.of(22, 0), end = LocalTime.of(6, 0), days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY))

    @After
    fun tearDown() = db.close()

    @Test
    fun configuracion_porDefectoYActualizacion() = runTest {
        assertEquals(MonkModeConfig(), monk.observeConfig().first())
        monk.updateConfig { config }
        assertEquals(config, monk.observeConfig().first())
    }

    @Test
    fun reglas_seCreanEditanYBorran() = runTest {
        monk.saveRule(rule)
        val saved = monk.observeRules().first().single()
        assertEquals(rule.copy(id = saved.id), saved)
        monk.saveRule(saved.copy(enabled = false))
        assertFalse(monk.observeRules().first().single().enabled)
        monk.deleteRule(saved.id)
        assertTrue(monk.observeRules().first().isEmpty())
    }

    @Test
    fun salidaDeEmergencia_seGuardaPorDia() = runTest {
        monk.registerEmergencyExit(monday, 1)
        monk.registerEmergencyExit(monday, 2)
        assertTrue(monk.observeEmergencyExit(monday).first())
        assertFalse(monk.observeEmergencyExit(monday.plusDays(1)).first())
    }

    @Test
    fun respaldo_incluyeModoMonjeYOracion() = runTest {
        monk.updateConfig { config }
        monk.saveRule(rule)
        monk.registerEmergencyExit(monday, 1)
        prayer.log(PrayerLog(date = monday, minutes = 5, note = "Gracias"))
        val json = backup.exportJson()

        monk.updateConfig { MonkModeConfig() }
        monk.saveRule(rule.copy(appName = "Otra"))
        prayer.log(PrayerLog(date = monday, minutes = 9))
        backup.importJson(json)

        assertEquals(config, monk.observeConfig().first())
        assertEquals("X", monk.observeRules().first().single().appName)
        assertTrue(monk.observeEmergencyExit(monday).first())
        assertEquals("Gracias", prayer.observeLogs(monday).first().single().note)
    }
}
