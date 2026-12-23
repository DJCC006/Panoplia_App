package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.repository.RoomLifeRuleRepository
import com.panoplia.core.database.repository.RoomProgressEventRepository
import com.panoplia.core.database.repository.RoomProgressEventSink
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.repository.InvalidBackupException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class LifeRuleRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PanopliaDatabase::class.java)
        .allowMainThreadQueries().build()
    private val rules = RoomLifeRuleRepository(db)
    private val backup = RoomBackupRepository(db)
    private val day = LocalDate.of(2026, 12, 22)

    @After
    fun tearDown() = db.close()

    @Test
    fun reglas_seCreanEnOrdenSeEditanYSeDesactivan() = runTest {
        val a = rules.saveRule(LifeRule(text = "  No mentir  "))
        val b = rules.saveRule(LifeRule(text = "Dormir a las 11"))
        assertEquals(listOf("No mentir", "Dormir a las 11"), rules.observeActiveRules().first().map { it.text })

        rules.saveRule(LifeRule(id = a, text = "No mentir nunca"))
        assertEquals(listOf(a, b), rules.observeActiveRules().first().map { it.id })
        assertEquals("No mentir nunca", rules.observeActiveRules().first().first().text)

        rules.saveChecks(day, mapOf(a to true))
        rules.deactivateRule(a)
        assertEquals(listOf(b), rules.observeActiveRules().first().map { it.id })
        // El historial del check-in se conserva.
        assertEquals(mapOf(a to true), rules.observeChecks(day).first())
    }

    @Test
    fun checkIn_seReemplazaAlRepetirlo() = runTest {
        val a = rules.saveRule(LifeRule(text = "A"))
        val b = rules.saveRule(LifeRule(text = "B"))
        rules.saveChecks(day, mapOf(a to true, b to false))
        rules.saveChecks(day, mapOf(a to false, b to true))
        assertEquals(mapOf(a to false, b to true), rules.observeChecks(day).first())
        assertTrue(rules.observeChecks(day.plusDays(1)).first().isEmpty())
    }

    @Test
    fun eventosNuevos_ySuRespaldo() = runTest {
        val sink = RoomProgressEventSink(db.progressEventDao())
        val events = listOf(ProgressEvent.LifeRulesCheckedIn(day, kept = 2, total = 3), ProgressEvent.DailyMissionsCompleted(day, monkModeOnTime = true))
        events.forEach { sink.emit(it) }
        val a = rules.saveRule(LifeRule(text = "A"))
        rules.saveChecks(day, mapOf(a to true))

        val json = backup.exportJson()
        rules.deactivateRule(a)
        backup.importJson(json)

        assertEquals(events, RoomProgressEventRepository(db.progressEventDao()).observeAll().first())
        assertEquals(listOf("A"), rules.observeActiveRules().first().map { it.text })
        assertEquals(mapOf(a to true), rules.observeChecks(day).first())
    }

    @Test
    fun respaldo_conCheckInSinReglaSeRechaza() = runTest {
        val json = """{"format":"panoplia-backup","version":1,"exportedAtEpochMillis":0,"ruleChecks":[{"epochDay":1,"ruleId":9,"kept":true}]}"""
        try {
            backup.importJson(json)
            fail("Debía rechazarse")
        } catch (_: InvalidBackupException) {
        }
    }
}
