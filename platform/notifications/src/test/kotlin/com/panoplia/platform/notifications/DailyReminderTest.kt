package com.panoplia.platform.notifications

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.testing.FakeReadingRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FixedTimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DailyReminderTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val today = LocalDate.of(2026, 12, 21)
    private val sevenAm = LocalTime.of(7, 0)
    private val time = FixedTimeProvider(today, LocalTime.of(6, 0))
    private val settings = FakeSettingsRepository(AppSettings(reminder = ReminderConfig(enabled = true, time = sevenAm)))
    private val reading = FakeReadingRepository()
    private val verses = FakeVerseRepository()
    private val notifier = ReminderNotifier(context)
    private val reminder = DailyReminder(context, settings, reading, verses, time, notifier)

    private fun scheduledAt(): ZonedDateTime? =
        shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .also { assert(it.size <= 1) { "Debe haber como mucho una alarma" } }
            .singleOrNull()?.let { java.time.Instant.ofEpochMilli(it.triggerAtMs).atZone(time.zone()) }

    private fun shownText(): String? =
        shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
            .singleOrNull()?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    private suspend fun addDueVerse() {
        val id = verses.addVerse(Verse(reference = "Juan 1:1", text = "t", version = "v", category = VerseCategory.TRUTH))
        verses.updateCard(verses.getVerseWithCard(id)!!.card.copy(stage = CardStage.REVIEW, dueDate = today))
    }

    @Test
    fun `la proxima hora es hoy si no ha pasado y manana si ya paso`() {
        val zone = ZoneId.of("America/New_York")
        val now = today.atTime(6, 59).atZone(zone)
        assertEquals(today.atTime(sevenAm).atZone(zone), nextReminder(now, sevenAm))
        assertEquals(today.plusDays(1).atTime(sevenAm).atZone(zone), nextReminder(now.plusMinutes(1), sevenAm))
    }

    @Test
    fun `la hora local se mantiene al cambiar el horario de verano`() {
        val zone = ZoneId.of("America/New_York")
        val before = LocalDate.of(2027, 3, 13).atTime(8, 0).atZone(zone)
        assertEquals(sevenAm, nextReminder(before, sevenAm).toLocalTime())
        assertEquals(LocalDate.of(2027, 3, 14), nextReminder(before, sevenAm).toLocalDate())
    }

    @Test
    fun `la alarma sigue los cambios de los ajustes`() = runTest {
        backgroundScope.launch { reminder.keepInSync() }
        runCurrent()
        assertEquals(today.atTime(sevenAm), scheduledAt()?.toLocalDateTime())
        settings.update { it.copy(reminder = it.reminder.copy(time = LocalTime.of(5, 30))) }
        runCurrent()
        assertEquals(today.plusDays(1).atTime(5, 30), scheduledAt()?.toLocalDateTime())
        settings.update { it.copy(reminder = it.reminder.copy(enabled = false)) }
        runCurrent()
        assertNull(scheduledAt())
    }

    @Test
    fun `al llegar la hora avisa y programa el dia siguiente`() = runTest {
        time.time = sevenAm
        reminder.onAlarm()
        assertEquals("Te espera la lectura de hoy.", shownText())
        assertEquals(today.plusDays(1).atTime(sevenAm), scheduledAt()?.toLocalDateTime())
    }

    @Test
    fun `con el dia completo no avisa pero programa el siguiente`() = runTest {
        time.time = sevenAm
        reading.log(ReadingLog(date = today, passage = "Juan 1", minutes = 5))
        reminder.onAlarm()
        assertNull(shownText())
        assertEquals(today.plusDays(1).atTime(sevenAm), scheduledAt()?.toLocalDateTime())
    }

    @Test
    fun `con la lectura hecha avisa solo de los repasos`() = runTest {
        reading.log(ReadingLog(date = today, passage = "Juan 1", minutes = 5))
        addDueVerse()
        reminder.onAlarm()
        assertEquals("Tienes 1 repaso pendiente.", shownText())
    }

    @Test
    fun `apagado no avisa ni programa`() = runTest {
        settings.update { it.copy(reminder = it.reminder.copy(enabled = false)) }
        reminder.onAlarm()
        assertNull(shownText())
        assertNull(scheduledAt())
    }

    @Test
    fun `el texto empieza por el habito`() {
        assertEquals("Después del café: te esperan la lectura de hoy y 3 repasos.", notifier.text(" Después del café ", readingDone = false, dueReviews = 3))
    }
}
