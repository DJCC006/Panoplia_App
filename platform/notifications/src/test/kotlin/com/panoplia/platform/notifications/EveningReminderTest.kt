package com.panoplia.platform.notifications

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.EveningReminderConfig
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.testing.FakeLifeRuleRepository
import com.panoplia.core.testing.FakeReadingRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeVerseRepository
import com.panoplia.core.testing.FakeWeeklyGoalRepository
import com.panoplia.core.testing.FixedTimeProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class EveningReminderTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val nine = LocalTime.of(21, 0)
    // Miércoles.
    private val wednesday = LocalDate.of(2026, 12, 23)
    private val sunday = LocalDate.of(2026, 12, 27)
    private val time = FixedTimeProvider(wednesday, nine)
    private val settings = FakeSettingsRepository(AppSettings(eveningReminder = EveningReminderConfig(enabled = true, time = nine)))
    private val rules = FakeLifeRuleRepository()
    private val goals = FakeWeeklyGoalRepository()
    private val notifier = ReminderNotifier(context)
    private val evening = EveningReminder(context, settings, rules, goals, time, notifier)

    private fun alarms() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        .map { Instant.ofEpochMilli(it.triggerAtMs).atZone(time.zone()).toLocalDateTime() }

    private fun shownText(): String? =
        shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
            .singleOrNull()?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    @Test
    fun `avisa del cierre si hay reglas sin check-in y programa manana`() = runTest {
        rules.saveRule(LifeRule(text = "Sin pantallas en la cama"))
        evening.onAlarm()
        assertEquals("Haz el check-in de tus reglas de vida antes de dormir.", shownText())
        assertEquals(listOf<LocalDateTime>(wednesday.plusDays(1).atTime(nine)), alarms())
    }

    @Test
    fun `con el check-in hecho o sin reglas no avisa`() = runTest {
        evening.onAlarm()
        assertNull(shownText())
        val id = rules.saveRule(LifeRule(text = "Regla"))
        rules.saveChecks(wednesday, mapOf(id to false))
        evening.onAlarm()
        assertNull(shownText())
    }

    @Test
    fun `el domingo avisa de la revision si la proxima semana no tiene plan`() = runTest {
        time.date = sunday
        evening.onAlarm()
        assertEquals("Es domingo: dedica 5 minutos a la revisión semanal y planifica la próxima semana.", shownText())
    }

    @Test
    fun `el domingo con plan y cierre pendiente avisa solo del cierre`() = runTest {
        time.date = sunday
        goals.planWeek(sunday.plusDays(1), 2, emptyList())
        rules.saveRule(LifeRule(text = "Regla"))
        evening.onAlarm()
        assertEquals("Haz el check-in de tus reglas de vida antes de dormir.", shownText())
    }

    @Test
    fun `el texto con ambos pendientes los menciona`() {
        assertEquals(
            "Haz el check-in de tus reglas de vida y la revisión semanal (5 minutos) antes de dormir.",
            notifier.eveningText(closingPending = true, reviewPending = true),
        )
    }

    @Test
    fun `su alarma es independiente de la del recordatorio diario`() = runTest {
        settings.update { it.copy(reminder = ReminderConfig(enabled = true, time = LocalTime.of(7, 0))) }
        val daily = DailyReminder(context, settings, FakeReadingRepository(), FakeVerseRepository(), time, notifier)
        daily.reschedule()
        evening.reschedule()
        assertEquals(2, alarms().size)
        settings.update { it.copy(eveningReminder = it.eveningReminder.copy(enabled = false)) }
        evening.reschedule()
        assertEquals(listOf<LocalDateTime>(wednesday.plusDays(1).atTime(7, 0)), alarms())
    }
}
