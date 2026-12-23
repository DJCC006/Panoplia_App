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

    @Test
    fun sitiosSesionesEIntentos_ySuRespaldo() = runTest {
        monk.saveSiteRule(com.panoplia.core.model.SiteRule(domain = "youtube.com"))
        val site = monk.observeSiteRules().first().single()
        monk.saveSiteRule(site.copy(enabled = false))
        assertFalse(monk.observeSiteRules().first().single().enabled)

        val start = java.time.Instant.parse("2026-12-21T10:00:00Z")
        monk.startFocusSession(com.panoplia.core.model.FocusSession(startedAt = start, endsAt = start.plusSeconds(1500)))
        monk.startFocusSession(com.panoplia.core.model.FocusSession(startedAt = start.plusSeconds(3600), endsAt = start.plusSeconds(6600)))
        assertEquals(start.plusSeconds(6600), monk.observeFocusSession().first()!!.endsAt)

        val attempt = com.panoplia.core.model.BlockAttempt(date = monday, atEpochMillis = 1, target = "youtube.com", kind = com.panoplia.core.model.BlockTargetKind.SITE)
        monk.recordAttempt(attempt)
        monk.recordAttempt(attempt.copy(date = monday.plusDays(1), atEpochMillis = 2, target = "a.b", kind = com.panoplia.core.model.BlockTargetKind.APP))
        assertEquals(listOf("a.b", "youtube.com"), monk.observeAttempts(monday, monday.plusDays(6)).first().map { it.target })
        assertEquals(listOf("youtube.com"), monk.observeAttempts(monday, monday).first().map { it.target })

        val json = backup.exportJson()
        monk.deleteSiteRule(site.id)
        backup.importJson(json)
        assertEquals("youtube.com", monk.observeSiteRules().first().single().domain)
        assertEquals(2, monk.observeAttempts(monday, monday.plusDays(6)).first().size)
        assertEquals(start.plusSeconds(6600), monk.observeFocusSession().first()!!.endsAt)
    }
}
